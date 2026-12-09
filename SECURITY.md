# Security policy

## Supported versions

| Version | Supported |
|---|---|
| 0.2.x | Yes |
| 0.1.x | Security fixes until 0.2.0 is released; upgrade recommended (0.2.0 fixes nested `@SemanticIgnore` leakage) |

## Reporting a vulnerability

Please report privately through GitHub Security Advisories:
<https://github.com/mohamedikbel/semval4j/security/advisories/new>.
Include affected versions, a reproduction without real credentials or personal data, and the impact.
You should receive an acknowledgement within a few working days; please allow time for a fix before
public disclosure.

## Scope

In scope: leakage of excluded data to providers, logs or exceptions; credential exposure; bypass of
limits or deterministic-first ordering; unsafe endpoint handling; response-validation bypass.

Out of scope: a Decision Model giving a wrong or manipulated answer (semantic validation is
probabilistic by design; see the [threat model](docs/security/threat-model.md)), and vulnerabilities of
provider services themselves.
