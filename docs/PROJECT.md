# Project record

## Objective

Multi-tenant identity with DDD (Tenant, Member, Role) and a Spring Security adapter for several OIDC issuers

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 4300943 / 324656 |
| Hours (human) | pending measurement |
| Cost (USD) | 2.7605 |

## Factory run u1325 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-17 | generation | glm-5.3 | yes | 1199 | 128000 | 0 | 5120 | 0.5662 |
| 2026-12-17 | generation | glm-5.3 | yes | 1199 | 74405 | 0 | 5120 | 0.3304 |
| 2026-12-17 | fix-1 | glm-5.3 | no | 163687 | 14973 | 0 | 411392 | 0.4020 |
| 2026-12-17 | fix-2 | glm-5.3 | no | 196673 | 23730 | 0 | 697024 | 0.5610 |
| 2026-12-17 | fix-3 | glm-5.3 | no | 138474 | 10450 | 0 | 254912 | 0.3061 |
| 2026-12-17 | fix-4 | glm-5.3 | no | 158914 | 10585 | 0 | 206208 | 0.3227 |
| 2026-12-17 | audit | deepseek-v4.1-flash-1017 | no | 301565 | 26324 | 0 | 1019776 | 0.1282 |
| 2026-12-17 | threat-model | deepseek-v4.1-flash-1017 | no | 304039 | 20189 | 0 | 412928 | 0.1179 |
| 2026-12-17 | docs | deepseek-v4.1-flash-1017 | no | 22713 | 16000 | 0 | 0 | 0.0260 |

Total: $2.7605. Prices: huawei line, as measured by its adapter. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).

### Run summary

| Field | Value |
|---|---|
| Configuration | config-1 |
| Generation model | glm-5.3 |
| Generation effort | low |
| Fix rounds | 0 |
| Elapsed (queue to ready) | 894.5 min |

| Round | Gate results |
|---|---|
| 0 | format ok, lint failed, format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit ok, osv ok |
| 1 | format ok, lint ok, semgrep ok, tests failed |
| 2 | format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit failed |
| 3 | format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit failed |
| 4 | format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit failed |
| 5 | run by hand on 2026-12-26, on Linux: every gate ok |
