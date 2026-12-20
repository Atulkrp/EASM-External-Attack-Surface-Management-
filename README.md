# EASM | AU Hackathon UC4

One Maven project. Java 21, Spring Boot MVC, Security, JDBC and Angular 2.4.10 with page-local JavaScript. No Node build or CDN required. This is an evidence review prototype. It makes no network calls to bank systems or intelligence providers.

## Start with MySQL on this Windows machine

Use [run-mysql.cmd](run-mysql.cmd) on port 8080 or [run-mysql-demo.cmd](run-mysql-demo.cmd) on port 8081. See the [MySQL guide](PHASE1.md) for login details. Local and live imports require the provenance envelope defined there. The array-only format is for demo mode.

## Start the optional demo on Windows

Run `./run-demo.cmd` in PowerShell. It builds if the jar is missing. After source edits run `mvn clean package` first. Open http://127.0.0.1:8080/login.html and use **analyst** / **Demo-Analyst-42!**. Set $env:PORT before starting to change ports. Ctrl+C stops the server. Demo history resets on restart.

## Presenting the solution

Open **Phase review · 0–6** in the header. See the [jury script and evaluation guide](JURY-WALKTHROUGH.md) for the full sequence and what is still missing.

## Demo in three minutes

1. Compare the eight fictitious services. Select Shadow to review two records missing from the known inventory. Read the evidence and owner in the side panel.
2. Open Advisories. Compare exposure, business importance and the supplied severity and exploitation indicators. Review the version and verify vendor patch status before treating a candidate as affected.
3. In Graph select Cloudline to filter linked services. Select a host to inspect its dependency. Clear search to reset.
4. Changes shows a software upgrade, certificate change and new asset. Export the current snapshot. Download Example JSON and import it in demo mode. Review missing hosts, then restore the export.
5. For automated ingestion set EASM_INBOX to an absolute path to a trusted UTF-8 JSON file before startup. Replace the file atomically. The default interval is 60000 ms, adjustable with EASM_INTERVAL_MS. Refresh to see results. An unchanged snapshot creates no additional record.

## Alternative manually provisioned MySQL

Create the easm database in MySQL 8 with utf8mb4 and provision a dedicated account with SELECT, INSERT and CREATE on that schema. Run src/main/resources/schema.sql first. The local profile skips automatic DDL. Use an isolated database, never the demo schema. In PowerShell run

```powershell
$env:SPRING_PROFILES_ACTIVE='local'
$env:DB_USER='easm'
$env:DB_PASSWORD=Read-Host 'Database password' -MaskInput
$env:EASM_PASSWORD=Read-Host 'Analyst password (12 or more characters)' -MaskInput
& "$env:JAVA_HOME/bin/java.exe" -jar target/EASM.jar
```

Use PowerShell 7 for MaskInput. The manual JDBC default is jdbc:mysql://localhost:3306/easm?serverTimezone=UTC. The Windows launcher requires TLS. Set DB_URL to override. Local and live start empty and accept au.bank.in or its subdomains only. Use the analyst account and your own password. The public demo password is for demo mode only.

## Container

Build with `docker build -t easm .`. Docker selects live, listens on PORT and expects HTTPS at the proxy. Supply DB_URL for a reachable MySQL host, DB_USER, DB_PASSWORD and EASM_PASSWORD through deployment configuration and secrets. Use a private database route and verified TLS. No Cloud SQL socket connector is bundled. Sessions and scheduled jobs are instance-local. Use one instance for a private demo. Production needs shared sessions, single-writer scheduling, managed identity, audit and retention controls, dependency upgrades including legacy Angular, and a security review. Do not expose this prototype publicly or use real banking credentials.

## Input contract

See [sample.json](src/main/resources/static/sample.json). Each import is a complete snapshot of 1–500 unique lowercase hosts, up to 500,000 serialized characters. Supply every field. Use empty strings for unavailable optional text. Use one primary service, API, vendor, product and advisory per host. Put source, collection time and a sanitized reference in evidence. Never import secrets, customer data or raw breach content. Use only approved inventory or advisory exports. Scope filtering is a data check, not proof of ownership.

Confidence is supplied by the analyst (0–100). Criticality is 1–5. CVSS is 0–10 and EPSS is 0–1. Set advisory to an empty string when unavailable. The upstream source must pair the advisory with the product. Only exact version equality adds threat points. The score combines external exposure (15), criticality (20), shadow status (8), undocumented API (7), external non-production (10), advisory context (35) and shared vendor (5), multiplied by 0.5 + confidence/200. These are prototype weights. Review low-confidence evidence independently.

Authenticated endpoints include GET /api/overview and POST /api/snapshot with session CSRF token from GET /token. History shows the last 30 import events and the latest comparison. Database rows retain prior snapshots.




