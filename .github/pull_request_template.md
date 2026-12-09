## What and why

## Checklist

- [ ] `mvn -B verify` passes locally, without provider credentials
- [ ] New behaviour has tests; network behaviour is tested with a local HTTP server or the fake provider
- [ ] No new dependency in `semval4j-core`; any other new dependency is justified below
- [ ] No semantic state, prompt, provider payload or credential is logged or put in exception messages
- [ ] Public API changes are listed in `CHANGELOG.md` with a migration note if behaviour changes
- [ ] Documentation updated (README, `docs/`)

## New dependencies (if any) and justification
