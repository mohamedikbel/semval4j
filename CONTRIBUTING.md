# Contributing to SemVal4j

Thank you for considering a contribution.

## Ground rules

- Keep the simplest use case simple; prefer fewer, clearer features.
- `semval4j-core` depends on the JDK only.
- Network calls must be explicit and observable; never add a remote call to object construction or
  serialization.
- Technical failures are never reported as semantic outcomes.
- Never log or put in exception messages: semantic state, prompts, provider payloads, credentials.
- Do not claim accuracy, calibration, compliance or compatibility without published evidence.

## Development

```bash
mvn -B verify                                      # offline, no credentials needed
mvn -B -Pbenchmarks -pl semval4j-benchmarks -am verify
```

Tests must not require provider credentials or paid calls. Use `FakeSemanticDecisionProvider` or a
local `com.sun.net.httpserver.HttpServer` for network behaviour. Real-provider tests must be opt-in.

## Pull requests

- One concern per pull request; describe behaviour changes and their migration impact.
- Add or update tests and documentation; explain design decisions in the pull request description.
- Justify every new dependency in the PR description.
- Update `CHANGELOG.md`.

## Reporting security issues

See [SECURITY.md](SECURITY.md). Do not open public issues for vulnerabilities.
