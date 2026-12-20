# MySQL inventory on this Windows machine

The current launchers use the existing MySQL80 service at 127.0.0.1 port 3306, schema easm. The separate instance on 13316 from Phase 1 is optional and is no longer used by these launchers.

| Workspace | Launcher | URL | Credentials |
|---|---|---|---|
| Approved inventory | run-mysql.cmd | http://127.0.0.1:8080/login.html | analyst, use show-local-login.cmd privately |
| Synthetic demonstration | run-mysql-demo.cmd | http://127.0.0.1:8081/login.html | analyst / Demo-Analyst-42! |

The inventory uses snapshots. The demonstration uses demo_snapshots. Both append decisions to reviews with distinct workspace keys. Decisions apply to the selected snapshot and are preserved in the review log. New snapshots start with an open review queue. The display uses the latest 30 snapshots and 500 decisions. A duplicate of the current payload is ignored. For an updated inventory use a later collection time. The dashboard refreshes every minute unless hidden or a review is being edited.

Local connection and analyst credentials are encrypted using the current Windows account in %LOCALAPPDATA%\EASM-UC4. Do not share the output of show-local-login.cmd. The app uses TLS and a localhost-only account with SELECT and INSERT permissions. Local and demo share the same database account, so this setup is for a trusted local workstation. The demo password is public. Disable the demo for sensitive deployments.

For a new Windows setup, install Java 21 and Maven, set JAVA_HOME, create the MySQL schema easm and run powershell.exe -NoProfile -File .\setup-mysql.ps1. It prompts for the local administrator password and creates the tables, application account and analyst credential. This machine is already configured. Stop running EASM jars before rebuilding with mvn package. The original run-demo.cmd remains a separate in-memory H2 option.

## Import an approved export

Keep the approved file outside this synced project. Use Import snapshot in the authenticated dashboard. Alternatively set EASM_INBOX to a trusted absolute JSON path before launching. Scheduled reads use the same validation as manual imports. Each accepted file represents one complete inventory. Export JSON preserves provenance.

The file must be a UTF-8 JSON object with four fields.

| Field | Meaning |
|---|---|
| source | Name or reference of the approved inventory source |
| approvalReference | Actual authorization record or ticket reference |
| collectedAt | Source collection timestamp in UTC, e.g. ISO 8601 ending in Z |
| assets | Array conforming to the [asset field example](src/main/resources/static/sample.json) |

The example contains only fictional records for the demo. Supply all fields with their original types. Hostnames must be lowercase, unique and within au.bank.in. Never rename synthetic hosts to appear genuine. Do not invent missing evidence, confidence, owner or exposure values. If the bank format differs, map it before import. Remove secrets, customer information, and unrelated records. The portal validates structure and domain scope. An approval reference is an operator declaration and must be verified independently.

An empty database is expected until an approved export is provided. Existing MySQL databases using legacy array-only payloads need a separate migration with verified provenance before use. The dedicated instance starts with a new schema.

