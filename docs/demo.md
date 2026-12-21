# Two-minute judge walkthrough

Use a fresh non-production organization and synthetic files.

| Time | Show |
|---|---|
| 0:00–0:15 | Why chat messages alone cannot establish accepted operational responsibility. Show landing and its illustrative transfer ledger. |
| 0:15–0:35 | Sign in as sender, create a real handover, choose receiver and required evidence. |
| 0:35–0:55 | Show offer disabled until proof attached; attach a real text/PDF file and open its server-calculated SHA-256. Offer. |
| 0:55–1:15 | Sign in as receiver separately. Inspect evidence, return with specific reason. Show sender still owns the work. |
| 1:15–1:35 | Sender refreshes, sees returned reason, attaches corrected revision and re-offers. Receiver accepts. Owner changes and record locks. |
| 1:35–1:50 | Show activity timeline, prior revision and GitHub test workflow. Explain how checking version inside a database transaction prevents a stale browser from overriding newer decisions. |
| 1:50–2:00 | Explain honest scope (human evidence verification, free host limits), then share repository and live link. |

## Ownership practice

The candidate should be able to implement a live change independently. Practice explaining these files and one simple code change:

- `core/Handover.java`: why the sender remains owner until ACCEPTED.
- `handover/HandoverWorkflowService.java`: participant identity, version check, transaction and event write.
- `V3__handover_workflow.sql`: evidence revision foreign keys and activity history.
- `HandoverDetail.tsx`: conditional actions and status feedback.
- Exercise: lower the per-file limit and update both server and client validation/tests; then rerun verification.

Bug/fix story: a stale draft request could otherwise overwrite a newer evidence or decision. The transactional version check rejects it with HTTP 409 and UI refresh. Show this in the integration test rather than claiming a defect was observed in production.
