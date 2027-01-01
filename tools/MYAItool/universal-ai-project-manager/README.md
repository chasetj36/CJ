# Universal AI Project Manager v1.0
A portable Agent Skills package for planning, evidence-based status updates, risk handling, and resumable handoffs. Core operation uses plain Markdown; no network, account, runtime, or vendor API is required.

## Install
Extract the archive. Keep the `universal-ai-project-manager` folder intact, with `SKILL.md` at its root. For a host supporting Agent Skills, copy this folder into that host's configured skills directory or import it using its supported package mechanism. Directory locations and import support depend on the host; this package does not install itself or change settings.
For other agents, provide `SKILL.md` as task guidance and attach the referenced files as needed. A pasted entrypoint alone does not give access to the other files. Follow the applicable adapter under `references/adapters/`.

## Use
Ask: “Use universal-ai-project-manager to turn these notes into a project plan and identify the next action.” Or: “Update this project's progress summary using these artifacts; distinguish completed work from unverified claims.”
Start with the project template and add task, risk, decision, status, and handoff records as needed. Replace template braces with values or explicit `unknown`; retain evidence links. Existing equivalent records can remain authoritative.

## Contents and validation
`references/core/` defines shared semantics; `references/workflows/` contains playbooks; `references/adapters/` maps host capabilities; `assets/templates/` contains reusable records. Optional validation uses Python 3 standard library: `python scripts/validate.py`. It checks metadata, local links, package completeness, and portability. See `VALIDATION.md` for scope and limitations. Native host imports have not been tested.
