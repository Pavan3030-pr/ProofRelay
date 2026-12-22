# ProofRelay product design

## Product and audience
Maintenance technicians, site operations receivers, and organizational administrators need a trustworthy, quick transfer of responsibility. The design must articulate ownership, not sell fictitious adoption or imply automatic completion.

## Design direction
The public surface uses original editorial hierarchy, warm ivory, operational imagery represented by an illustrative product record, and a restrained burnt-coral brand. The workspace uses the same identity with flatter, denser surfaces, clear task hierarchy and explicit actions. The two surfaces share DM Sans, with licensed Fraunces italic reserved for editorial brand messaging. Fonts are self-hosted; licenses accompany the assets. The hero is explicitly illustrative; the independent sample workflow is interactive and non-persistent.

| Token | Value | Purpose |
| --- | --- | --- |
| Ink | #222927 | Primary text |
| Canvas | #f7f5ef | Work surface |
| Paper | #fffdf8 | Forms, records, public content |
| Accent | #a23a28 | Main action, focus and navigational emphasis |
| Muted | #646961 | Secondary text |
| Success | #205c45 | Evidence and accepted ownership |

## End-to-end design acceptance
- Public landing: distinctive value proposition, actual next actions, accessible navigation, honest product illustration.
- Interactive preview: real sample state transitions, evidence inspection, corrections and a clearly labeled sample receipt, no production persistence.
- Sign-in: consistent brand, usable labels, error feedback, password managers, responsive layout.
- Register: prioritization, filter controls, explicitly labeled status and evidence count, table reflow, CSV export and empty/error states.
- Draft: work context, eligible receiver, target date, reusable standards, evidence requirements and review before save.
- Detail: current versus proposed owner at the top, evidence and history, confirmation and correction actions, accessible receipt download.
- Standards and members: reusable versioned checklists, role-specific tools, focused forms and recovery dialogs.
- Account: clear password-change and mandatory recovery flows.

## Evaluation
The preceding implementation was a subjective 6/10 for visual hierarchy and coherence, despite meaningful real workflows. A high-quality release requires a coherent identity, intuitive actions, realistic states, responsive behavior, keyboard-visible focus, automated accessibility checks, persisted end-to-end workflow checks, and visual inspection of actual screens. Passing tests is necessary but not sufficient for a perfect usability rating; direct user research remains an independent validation step.

## Final polish pass
The application preserves in-progress handover and standard edits when navigating, sign-out or refreshing. A skip-to-content link and targeted focus on screen transitions improve keyboard navigation. Small-screen checking extends to a 320px viewport. These are specific usability acceptance criteria, not a claim of completed independent human research.
