# Two-minute judge walkthrough

Use a dedicated demo organization with synthetic files. Public landing: https://proofrelay.onrender.com. Judges can try the complete synthetic, client-only [interactive preview](https://proofrelay.onrender.com/#product-preview) without credentials. The deployed organization is access-controlled; use entrant-provided accounts rather than publishing passwords. The free service may take time to wake; open it before recording.

| Time | Show |
|---|---|
| 0:00–0:15 | Why chat messages alone cannot establish accepted operational responsibility. Show landing and its illustrative transfer ledger. |
| 0:15–0:35 | Sign in as sender, create a real handover, choose receiver, acceptance target and required evidence. Show a deadline state in the real register. |
| 0:35–0:55 | Show offer disabled until proof attached; attach a real text/PDF file and open its server-calculated SHA-256. Offer. |
| 0:55–1:15 | Sign in as receiver separately. Inspect evidence, return with specific reason. Show sender still owns the work. |
| 1:15–1:35 | Sender refreshes, sees returned reason, attaches corrected revision and re-offers. Receiver accepts. Owner changes and record locks. |
| 1:35–1:50 | Show activity timeline, prior revision, acceptance receipt and Export matching CSV. Explain how checking version inside a database transaction prevents a stale browser from overriding newer decisions. |
| 1:50–2:00 | Explain honest scope (human evidence verification, free host limits), then share repository and live link. Point out Member directory recovery and Account security: temporary credentials expire and block access until changed; previous sessions are revoked. |

## Ownership practice

The candidate should be able to implement a live change independently. Practice explaining these files and one simple code change:

- `core/Handover.java`: why the sender remains owner until ACCEPTED.
- `handover/HandoverWorkflowService.java`: participant identity, version check, transaction and event write.
- `V3__handover_workflow.sql`: evidence revision foreign keys and activity history.
- `HandoverDetail.tsx`: conditional actions and status feedback.
- Exercise: lower the per-file limit and update both server and client validation/tests; then rerun verification.

Bug/fix story: a stale draft request could otherwise overwrite a newer evidence or decision. The transactional version check rejects it with HTTP 409 and UI refresh. Show this in the integration test rather than claiming a defect was observed in production.

Actual build issue demonstrated: duplicate status label prevented the TypeScript production build; the correction in commit `3c88985` removed the duplicate, and Foundation CI #119 passed. The same commit corrected a Playwright test context issue; Browser acceptance #59 then passed all 12 scenarios.

## Latest release debugging story

The old register limited every result to 100 records without a way to reach older work. The replacement applies tenant/participant authorization, server-side filters, complete counts and stable pagination in a consistent PostgreSQL snapshot. An integration fixture of 106 records proves the old capacity limitation is gone. The first iteration failed compilation because a parameter named `org` shadowed a fully qualified enum expression; the fix imports the enum explicitly. A later browser test found that the password-change success URL lost its query when the login page was restricted; the final fix explicitly permits the login route while leaving CSRF enforcement intact. These are actual development failures, not fabricated product incidents.

### Additional operational walkthrough

In a dedicated synthetic test organization, filter the handover register (including deadline and queue) and export matching CSV from a later page; the report includes every matching record, not just the current page. For administrator-assisted member recovery, select a synthetic technician in Member directory, confirm the administrator password, generate a temporary password, and share it securely. Sign in separately with that temporary credential, verify the required password-change screen, then choose a new credential. The old session and temporary credential no longer grant access. Do not reset a real member account for a recording.
