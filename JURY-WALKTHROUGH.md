# EASM · AU Hackathon UC4 jury walkthrough

## Show the evidence in six minutes

Start with [the MySQL demo](http://127.0.0.1:8081/login.html). Use analyst and the demonstration password in PHASE1.md. Keep [the AU inventory](http://127.0.0.1:8080/login.html) private unless the owner permits presentation. The demo uses example.test. The AU workspace is scoped to au.bank.in. Zero imported services means there is no baseline. It says nothing about the bank's safety.

Open **Phase review · 0–6** in a second tab. The phase report button exports only the phase you are viewing. It can contain sensitive inventory details. Share only approved outputs. Return to **Exposure overview** for service details, interactive graph, imports and review decisions.

### Opening · 20 seconds

> A security team has limited time. Which service should an analyst review first, why does it matter, and what evidence would change that decision? I will use a controlled example to show how EASM answers those questions. The application runs locally against MySQL. The services in this demonstration are fictional.

### Phase 0 · Scope and foundations · 35 seconds

- Open **Scope**. Show the workspace label, permitted suffix, source, approval reference, collection time and import count. On the demo these are synthetic or unavailable. The local AU workspace starts empty.
- Explain that Spring Security protects the UI and API. A manual upload or scheduled file read goes through the same Java validator. MySQL records the payload, actor and import time. The dashboard is an Angular 2 page served by Spring Boot. The phase walkthrough uses page-local JavaScript.
- The record key is a lowercase host. The approved import rejects duplicate hosts, suffix mismatches, missing metadata and future collection times. An unchanged current payload is ignored. A changed inventory must have a newer collection time.
- **Outcome** — A traceable baseline. A reference records a human authorization decision. The software cannot verify the issuer independently.
- **Say** “Before I show any score, I can show which workspace the data came from and how old it is.”

### Phase 1 · Discover and inventory · 50 seconds

- On **Assets**, read the four cards, then open **Shadow**. The original fixture contains eight services. Six are marked known. Two are absent from the supplied inventory. The known share is 6 / 8 = 75%. Discovery recall would require an independent list of everything in scope.
- Go to **APIs**, **Undocumented**, **Infrastructure** and **Non-production**. The fixture has six API descriptions, two undocumented APIs and three external services classified as non-production. A record may appear in several tabs. Do not add those counts.
- Select **uat-cards.example.test**. Its known flag is false, the service is external and the owner field names the Payments team. Ask the owner to validate the record before calling it unauthorized.
- The local classifier compares hostname tokens with ten labelled examples using character trigrams and nearest-neighbour similarity. Weak matches remain unclassified. The displayed 91% comes from the supplied fixture. It is not a measured probability of correct environment classification.
- **Outcome** — A review list for ownership and documentation gaps. Automated discovery, independent attribution, historical DNS and certificate collection are unimplemented.
- **Say** “The useful action is a specific question for the service owner. Is this service registered, intentionally external and documented?”

### Phase 2 · Fingerprint and assess · 40 seconds

- Select **Technology** and then **Advisories**. The fixture associates Demo Gateway 1.2 with DEMO-2026-01. This identifier is fictional. The version-match card counts exact matches. The advisory tab also includes entries requiring version review.
- Show the evidence, confidence, affected version and remediation text. Ask for package provenance, OS vendor fixes, prerequisites and backport evidence before confirming applicability.
- **Outcome** — Two review candidates in the original fixture. Products, versions and advisory pairings are imported. The current engine does not independently fingerprint software, evaluate affected ranges, validate configuration or confirm vulnerabilities.
- **Say** “This match opens a review. A vendor backport could change the decision, and the analyst can document that evidence.”

### Phase 3 · Correlate ecosystem · 40 seconds

- Open **Vendors** and select **Cloudline**. Show Cards, Customer portal and Reporting. Switch to **Graph**, click Cloudline, then one of the service nodes. The right panel shows that service's evidence. Clear the search to restore the full list.
- In **Phase review → Ecosystem**, compare the provider's service count, affected functions, owners and peak priority. The peak is the highest linked score. It does not estimate the probability of vendor failure.
- **Outcome** — A list of business owners to contact during a vendor incident. This is a one-hop dependency model with one primary provider per service. Shared infrastructure alone cannot prove a compromise path.
- **Say** “If this provider reports an incident, we can immediately list the business functions that need an owner response.”

### Phase 4 · Threat intelligence · 40 seconds

- Open **Intelligence**. Explain that CVSS, EPSS and KEV are supplied fields. The demo values are illustrative. A KEV flag describes the supplied advisory context and does not show that an event happened at the bank.
- In the demo only, select a service, enter TEST-ONLY-001, an observation time in the past, Vendor incident and a fictional confidence such as 70. **Save as investigating** appends a review to MySQL. This is a persistent action. Use a fresh reference if repeating the demo.
- Return to the dashboard and refresh **Changes → Review log**. The lead contains its source reference, time, category and confidence. Verify it against the approved original before making a final decision. Keep stolen data, credentials, customer details and raw reports out of the form.
- **Outcome** — A traceable unverified lead. Manual leads use the review log and do not automatically change the risk score. No live threat feed, IOC matching engine or dark-web collection is running.
- **Say** “We can triage a notification while keeping the sensitive evidence in its authorized system.”

### Phase 5 · Prioritize and operationalize · 55 seconds

- Open **Priority**. Explain the 65-point threshold. With the original fixtures, compare Cards at 81 and Payments at 69. Both have the same supplied advisory, but the surrounding service context differs.
- Cards receives 15 for external exposure, 16 for business criticality, 25 for contextual gaps, 24 for advisory context and 5 for dependency reach. Multiply 85 by (0.5 + 91/200) and round to 81.
- Payments receives 15 + 20 + 0 + 31 + 4 = 70. Multiply by (0.5 + 96/200) and round to 69. The score is a triage weight. It has no probability interpretation.
- Show **Changes**. The original two imports describe an archive addition, a certificate change and a software version change. A missing host means absent from the next file. It does not prove retirement.
- Use **Review queue** to enter a decision with its supporting reason. A false positive or remediated decision leaves the open queue for that snapshot. It remains in the log. New snapshots begin a new review cycle. The scheduler reads a configured file, with a default interval of one minute. If the monitor reads Idle, do not claim that a feed is connected.
- **Outcome** — A ranked worklist and an append-only application workflow. The weights need calibration. A recorded remediation is not independent proof of a fix. There is no live ITSM integration.
- **Say** “The ranking is explainable enough for an analyst to challenge it and leave a record of why.”

### Phase 6 · Validate and demonstrate · 40 seconds

- Open **Validation**. Discuss known share, classification coverage, evidence presence and collection age. Request time measures one browser API request. It is not a load test. Classification coverage measures assignment, not correctness.
- Click **Run synthetic control**. It uses the eight original hosts and deliberately disagrees with the version rule on two of them. The expected result is TP 1, FP 1, TN 5, FN 1. Precision is 1/2, recall is 1/2 and the false-positive rate is 1/6. This is a check of the calculations. It is not an accuracy benchmark for AU Bank.
- For a real evaluation, use an independently adjudicated set covering every host once. Use a JSON array with entries such as {"host":"sample.example.test","applicable":false}. The browser evaluates it locally. A missing or duplicate host invalidates the run. An undefined denominator displays Unavailable. Export the phase report before switching phases.
- For discovery scoring, obtain an independent authorized register. For environment classification compare against owner labels on a held-out set and report abstentions. For usability measure analyst time to reach a supported decision on the same cases with and without the dashboard.
- **Outcome** — Repeatable measurements of one supplied advisory decision per host. This does not establish full discovery, ML accuracy, analyst efficiency or production scalability.
- **Say** “I can show where the rule disagrees with the reference labels. Those disagreements tell us which evidence to improve.”

### Closing · 20 seconds

> The prototype connects a service, its business owner, its dependencies and an analyst decision in one history. The next proof point is an approved, independently labelled pilot. We would measure missed assets, incorrect matches and time to decision before expanding deployment.

## How the jury's 100 points map to your attached phase sequence

The weights belong to the UC4 rubric. Several phases support the same criteria. These are available marks, not earned marks.

| Criterion | Points | Phase | Show | Evidence still required |
|---|---:|---|---|---|
| External discovery | 15 | 0–1 | In-scope imports and differences | Independent coverage and discovery results |
| Asset attribution | 10 | 1 | Shadow queue, owner and evidence | Validated ownership and correlation |
| Website / API inventory | 10 | 1 | API and documentation filters | Measured completeness, multiple APIs per host |
| Environment classification | 5 | 1, 6 | Local classifier and abstentions | Held-out labels and comparison against rules |
| Technology detection | 10 | 2 | Product changes | Independent identification and version evidence |
| CVE mapping accuracy | 10 | 2, 6 | Exact matches and validation | Product ranges, prerequisites, patch and backport checks |
| Third parties | 10 | 3 | Shared provider and affected owners | Independent dependency discovery and multi-hop validation |
| Risk prioritization | 10 | 4–5 | Component breakdown, review decisions | Business-owner calibration and outcome checks |
| AI/ML innovation | 10 | 1, 6 | Small nearest-neighbour classifier | Representative evaluation and broader models |
| Continuous monitoring | 5 | 4–5 | File ingestion and change history | Connected source, delivery and detection latency |
| Dashboard and visualization | 5 | 3, 5–6 | Interactive paths, history and reports | Usability evidence |

## Questions to expect

**Is this live bank data?** The demonstration uses fictional services. The AU workspace accepts authorized exports. State its exact snapshot count at presentation time. Never reuse synthetic data as a bank finding.

**What is AI-driven?** Only the small environment classifier currently uses labelled examples. Advisory matching, scoring, vendor grouping and snapshot differences are deterministic. No LLM or external AI service receives the records.

**Why is a UAT system above production?** In this fixture the three context factors outweigh the production service's higher criticality and exploited-advisory flag. Show the arithmetic. Ask whether the bank would prefer a different weighting or escalation rule.

**What happens when a lead is wrong?** Preserve the source reference and add a reasoned false-positive review. The original evidence stays visible in history. Never interpret an unverified lead as a confirmed event.

**Can we deploy it today?** It is a local prototype. Before production use, address access roles, identity, legacy client dependencies, retention, data protection, shared sessions, scheduler coordination, testing and approved integrations.

