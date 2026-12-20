# UC4 evaluation map

Follow the [six-minute jury walkthrough](JURY-WALKTHROUGH.md) and the Phase review page for the attached phase sequence. Phase 0 covers scope and foundations. Phase 4 records sanitized intelligence leads. Phase 6 includes browser-based comparison against independent labels.

The weights below come from the UC4 problem statement. They total 100 available points. They do not predict the judges' scores.

| Phase | Criterion | Points | Demonstration | Remaining work |
|---|---|---:|---|---|
| 1 | External discovery | 15 | Import approved inventory, including infrastructure and certificates. Compare hosts across observations. | Independent discovery, historical provenance and measured coverage |
| 1 | Attribution | 10 | Scope validation, known inventory flag, shadow queue and supplied evidence | Independent ownership verification, multi-source correlation and calibrated confidence |
| 1 | Website and API inventory | 10 | Filter services by API, version, documentation flag and authentication text | Multiple APIs per service and automated inventory extraction |
| 1 | Environment classification | 5 | Local nearest-neighbour classification of host labels with an unclassified fallback | Representative labelled evaluation data and analyst overrides |
| 2 | Technology detection | 10 | Inspect supplied product and version, review version changes | Independent fingerprinting and product normalization |
| 2, 6 | CVE accuracy | 10 | Review pre-associated advisory, exact version check, supplied CVSS, EPSS and KEV | Trusted advisory feed, affected ranges, backport handling and confirmed applicability |
| 3 | Third parties | 10 | Select shared vendor to inspect dependent services and owners | Multi-hop relationships, vendor incidents and independent validation |
| 5 | Risk prioritisation | 10 | Ranked services with component breakdown, confidence, owner and action | Calibrate against business priorities and verify analyst remediation decisions |
| 5 | Continuous monitoring | 5 | Scheduled approved file ingestion, deduplication, history and field changes | Managed scheduler, alert delivery, freshness and latency measurement |
| 3, 5, 6 | Dashboard | 5 | Executive counts, inventories, risk meters, relationship paths, risk history and export | Multi-hop graph and longer-term analytics |
| Across phases | AI/ML | 10 | Character trigram nearest-neighbour model with ten labelled examples | Holdout evaluation, ownership and applicability models, comparison to rules |

## Evaluation plan

Use two authorized snapshots with separate ground truth. Record the start time, scope, source and number of unique hosts. Review a stratified sample of known and shadow records with the inventory owner. Count true positives, false positives and missed assets. Compute precision as TP / (TP + FP) and recall as TP / (TP + FN). Repeat separately for each environment and advisory applicability. Report sample sizes and abstentions. Compare the environment classifier against exact label matching on a held-out set.

Reconcile expected and actual change events. Measure delay from source update to visible change. Have analysts independently rank the highest priority items and record how often the top five have evidence, named owners and useful fixes. No accuracy or coverage estimate follows from the synthetic fixtures.

The additional roadmap capabilities for threat feeds, leaked-data leads, ITSM synchronization, enterprise roles and integrations remain future work. Keep raw credentials and personal information out of records.



