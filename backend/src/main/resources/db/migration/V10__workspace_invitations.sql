CREATE TABLE workspace_invitation (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organization(id),
    email varchar(254) NOT NULL,
    role varchar(20) NOT NULL CHECK(role IN ('TECHNICIAN','SUPERVISOR')),
    code_hash varchar(64) NOT NULL UNIQUE,
    created_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL,
    UNIQUE(organization_id,email)
);
CREATE INDEX workspace_invitation_org_expiry_idx ON workspace_invitation(organization_id,expires_at);
