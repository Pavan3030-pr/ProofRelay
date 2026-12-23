"""Opt-in release smoke against the deployed ProofRelay demo, using one synthetic tenant.
Never uses customer credentials, prints secrets, or deletes existing records.
It consumes one public workspace quota slot; the accepted synthetic record is retained.
"""
import argparse
import hashlib
import http.cookiejar
import json
import secrets
import time
import urllib.error
import urllib.parse
import urllib.request
from html.parser import HTMLParser

FRONTEND = "https://proofrelay-mauve.vercel.app"
BACKEND = "https://proofrelay.onrender.com"
BASE = FRONTEND

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None

class CsrfParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.token = None

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if tag == "input" and values.get("type") == "hidden" and values.get("name") == "_csrf":
            self.token = values.get("value")

class Client:
    def __init__(self):
        self.opener = urllib.request.build_opener(
            NoRedirect(), urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar())
        )

    def request(self, path, *, body=None, kind=None, headers=None, expected=200):
        supplied = {"Accept": "application/json", **(headers or {})}
        if kind:
            supplied["Content-Type"] = kind
        req = urllib.request.Request(BASE + path, data=body, headers=supplied)
        try:
            with self.opener.open(req, timeout=90) as response:
                status, metadata, data = response.status, response.headers, response.read()
        except urllib.error.HTTPError as response:
            status, metadata, data = response.code, response.headers, response.read()
        if status != expected:
            raise RuntimeError(f"{req.get_method()} {path}: expected HTTP {expected}, received {status}")
        if 300 <= status < 400 and metadata.get("Location"):
            target = urllib.parse.urlsplit(urllib.parse.urljoin(BASE, metadata["Location"]))
            origin = urllib.parse.urlsplit(BASE)
            assert (target.scheme, target.netloc) == (origin.scheme, origin.netloc), "Unexpected cross-origin redirect"
        if path.startswith("/api/") or path.split("?")[0] in {"/signup", "/login", "/join", "/recover", "/logout"}:
            assert "no-store" in metadata.get("Cache-Control", "").lower(), "Sensitive response must not be cached"
        return metadata, data

    def csrf(self, path):
        _, html = self.request(path, headers={"Accept": "text/html"})
        parser = CsrfParser()
        parser.feed(html.decode("utf-8"))
        if not parser.token:
            raise RuntimeError(f"No form token returned by {path}")
        return parser.token

    def form(self, path, values, *, expected=302):
        return self.request(path, body=urllib.parse.urlencode(values).encode(),
                            kind="application/x-www-form-urlencoded", headers={"Accept":"text/html"}, expected=expected)

    def get(self, path):
        return json.loads(self.request(path)[1])

    def post(self, path, data, session, expected=200):
        return json.loads(self.request(path, body=json.dumps(data).encode(),
            kind="application/json", headers={session["csrfHeader"]:session["csrfToken"]}, expected=expected)[1])

    def login(self, email, password):
        metadata, _ = self.form("/login", {"_csrf":self.csrf("/login"),"username":email,"password":password})
        assert urllib.parse.urlparse(metadata["Location"]).path == "/", "Login did not reach workspace"
        session = self.get("/api/session")
        assert session["email"] == email and not session["passwordChangeRequired"]
        return session

    def logout(self, session):
        self.form("/logout", {"_csrf":session["csrfToken"]})
        self.request("/api/session", expected=401)

def evidence(client, path, requirement, version, content, session):
    boundary = "ProofRelaySmoke" + secrets.token_hex(12)
    body = (
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"version\"\r\n\r\n{version}\r\n"
        f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"synthetic-report.txt\"\r\n"
        "Content-Type: text/plain\r\n\r\n"
    ).encode() + content + f"\r\n--{boundary}--\r\n".encode()
    return json.loads(client.request(f"{path}/requirements/{requirement}/evidence", body=body,
        kind=f"multipart/form-data; boundary={boundary}",
        headers={session["csrfHeader"]:session["csrfToken"]})[1])

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--create-test-workspace", action="store_true", required=True)
    parser.add_argument("--base-url", choices=[FRONTEND, BACKEND], default=FRONTEND)
    args = parser.parse_args()
    global BASE
    BASE = args.base_url
    print(f"Testing {BASE}")
    # Warm only the read-only readiness endpoint; never blindly retry a mutation.
    admin = Client()
    for attempt in range(3):
        try:
            assert admin.get("/api/ready")["status"] == "UP"
            break
        except (OSError, RuntimeError, AssertionError):
            if attempt == 2:
                raise
            time.sleep(10)
    home_headers, home = admin.request("/", headers={"Accept":"text/html"})
    assert b'id="root"' in home and b"/assets/" in home, "Vite application entry was not served"
    if BASE == FRONTEND:
        assert home_headers.get("x-vercel-id"), "Expected Vercel frontend response"
    admin.request("/api/session", expected=401)
    marker = secrets.token_hex(6)
    email = f"live-qa-{marker}@example.test"
    receiver = f"live-qa-receiver-{marker}@example.test"
    password, receiver_password = secrets.token_urlsafe(32), secrets.token_urlsafe(32)
    org_name = f"ProofRelay synthetic release QA {marker}"
    meta, _ = admin.form("/signup", {"_csrf":admin.csrf("/signup"),"organization":org_name,"email":email,
                                         "password":password,"confirmation":password}, expected=303)
    assert urllib.parse.urlparse(meta["Location"]).path == "/login"
    admin.request("/api/session", expected=401)
    session = admin.login(email, password)
    orgs = admin.get("/api/organizations")
    assert len(orgs) == 1 and orgs[0]["name"] == org_name and orgs[0]["role"] == "ADMIN"
    org = orgs[0]["organizationId"]
    base = f"/api/organizations/{org}"
    assert admin.get(base+"/handovers/register")["totalMatches"] == 0
    print("PASS: public signup, anonymous protection, sign-in and isolated empty ADMIN workspace")
    invitation = admin.post(base+"/invitations", {"email":receiver,"role":"SUPERVISOR"}, session, 201)
    assert admin.get(base+"/invitations")[0]["email"] == receiver
    other = Client()
    meta, _ = other.form("/join", {"_csrf":other.csrf("/join"),"email":receiver,
        "code":invitation["code"],"password":receiver_password,"confirmation":receiver_password},expected=303)
    assert "joined=1" in meta["Location"]
    assert admin.get(base+"/invitations") == []
    receiver_session = other.login(receiver,receiver_password)
    assert other.get("/api/organizations")[0]["role"] == "SUPERVISOR"
    print("PASS: one-time invitation, private teammate password, tenant and role assignment")
    created = admin.post(base+"/handovers", {"title":"Synthetic release smoke pump inspection","receiver":receiver,
                         "site":"TEST DATA ONLY","requirements":["Report"]},session,201)
    path = base+"/handovers/"+created["id"]
    draft = admin.get(path)
    assert draft["status"] == "DRAFT" and draft["owner"] == email
    first_bytes = b"Synthetic QA report v1; no real operational data."
    current = evidence(admin,path,draft["requirements"][0]["id"],draft["version"],first_bytes,session)
    assert current["requirements"][0]["evidence"]["digest"] == hashlib.sha256(first_bytes).hexdigest()
    offered = admin.post(path+"/actions", {"version":current["version"],"action":"offer"},session)
    assert offered["status"] == "OFFERED" and offered["owner"] == email
    received = other.get(path)
    corrected = other.post(path+"/actions", {"version":received["version"],"action":"return","reason":"Synthetic QA correction"},receiver_session)
    assert corrected["status"] == "RETURNED" and corrected["owner"] == email and corrected["requirements"][0]["evidence"] is None
    final_bytes = b"Synthetic QA report v2; correction applied; no customer data."
    revised = evidence(admin,path,corrected["requirements"][0]["id"],corrected["version"],final_bytes,session)
    offered = admin.post(path+"/actions", {"version":revised["version"],"action":"offer"},session)
    accepted = other.post(path+"/actions",{"version":offered["version"],"action":"accept"},receiver_session)
    assert accepted["status"] == "ACCEPTED" and accepted["owner"] == receiver
    file_id = accepted["requirements"][0]["evidence"]["id"]
    _, downloaded = other.request(path+"/evidence/"+file_id)
    assert downloaded == final_bytes
    _, receipt = other.request(path+"/receipt")
    assert receiver.encode() in receipt and hashlib.sha256(final_bytes).hexdigest().encode() in receipt
    print("PASS: teammate, draft, upload, offer, correction, new revision, acceptance, exact download and receipt")
    admin.logout(session)
    signed_again = Client()
    new_session = signed_again.login(email,password)
    persisted = signed_again.get(path)
    assert persisted["status"] == "ACCEPTED" and persisted["owner"] == receiver
    register = signed_again.get(base+"/handovers/register")
    assert register["totalMatches"] == 1 and register["records"][0]["id"] == created["id"]
    print(f"PASS: sign-out, fresh sign-in, persisted accepted handover and register; {len(persisted['events'])} events")
    recovery = signed_again.post("/api/account/recovery-code", {"currentPassword":password},new_session)
    assert recovery["status"]["configured"] and len(recovery["code"]) == 43
    assert "code" not in signed_again.get("/api/account/recovery-code")
    forgotten = Client()
    replacement_password = secrets.token_urlsafe(32)
    metadata, _ = forgotten.form("/recover", {"_csrf":forgotten.csrf("/recover"),"email":email,
        "code":recovery["code"],"password":replacement_password,"confirmation":replacement_password},expected=303)
    assert "passwordChanged=1" in metadata["Location"]
    signed_again.request("/api/session",expected=401)
    forgotten.login(email,replacement_password)
    assert not forgotten.get("/api/account/recovery-code")["configured"]
    assert forgotten.get(path)["status"] == "ACCEPTED"
    print("PASS: administrator recovery, old-session revocation, consumed code and retained accepted record")
    print("Synthetic test workspace retained. No test credentials or tokens emitted.")

if __name__ == "__main__":
    main()
