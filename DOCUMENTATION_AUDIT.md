# Documentation Audit & Consolidation Strategy

This document details the audit of existing markdown files and provides a clean, deliberate strategy for moving from audit artifacts into a consolidated, production-ready, technical interview-ready repository structure.

---

## 1. Audit Table

| Source File | Decision | Target / Consolidated In | Reason |
| :--- | :--- | :--- | :--- |
| `needToKnow.md` | **MERGE & DELETE** | `docs/ARCHITECTURE.md`, `docs/USER_GUIDE.md` | Contains critical architectural deep-dives, module interactions, and configuration details. Keeping it in the root is redundant clutter. |
| `WORKING_FEATURES.md` | **MERGE & DELETE** | `docs/ARCHITECTURE.md`, `README.md` | Lists operational capabilities. Merged into core overview files. |
| `MISSING_FEATURES.md` | **MERGE & DELETE** | `docs/INTERVIEW_NOTES.md` | Notes gaps, future enhancements, and limitations. Ideal for high-level interview discussion points. |
| `RISKS.md` | **MERGE & DELETE** | `docs/INTERVIEW_NOTES.md` | Covers security hazards and technical debt. Preserved under interview tradeoffs/security. |
| `REMEDIATION_PLAN.md` | **MERGE & DELETE** | `docs/INTERVIEW_NOTES.md` | Describes the engineering migration journey. Belongs in interview/tradeoff discussions. |
| `DEMO_READY_ASSESSMENT.md` | **DELETE** | *N/A* | Temporary model verification report, no longer needed post-remediation. |
| `TESTING_GUIDE.md` | **MERGE & DELETE** | `docs/TESTING_GUIDE.md` | Replaced by the clean, finalized version under the consolidated `docs/` folder. |
| `README.md` | **REWRITE** | `README.md` | Rewritten to become the high-quality main entry point for the repository. |

---

## 2. Consolidating the Target Directory (`docs/`)

The resulting target folder will represent an intentional, highly organized developer portal:
- **`docs/ARCHITECTURE.md`**: Deep-dive on modular layered design, sequence flows, and technical stack details.
- **`docs/USER_GUIDE.md`**: Environment configurations, local runs, docker compose parameters, and UI simulation overview.
- **`docs/SYSTEM_WALKTHROUGH.md`**: Step-by-step source file tracing of the request execution flow.
- **`docs/TESTING_GUIDE.md`**: Structure, coverage highlights, execution commands, and edge cases.
- **`docs/INTERVIEW_NOTES.md`**: Design decisions, tradeoffs, security fixes, scalable caching patterns, and high-frequency QA answers.
