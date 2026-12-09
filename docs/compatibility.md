# Compatibility

## Tested versions (SemVal4j 0.2.0)

| Component | Version | How it was verified |
|---|---|---|
| Java | 21 (minimum), 25 | Full build and test suite on Microsoft OpenJDK 21.0.9 and Java 25.0.1 |
| Jakarta Validation API | 3.1.0 | Full test suite |
| Hibernate Validator | 8.0.1.Final | Jakarta integration and deterministic-first tests |
| Spring Boot | 3.3.13 | Starter tests, example application, live end-to-end test |
| Jackson | as managed by Spring Boot 3.3.13 | TypeSafe adapter tests |
| TypeSafe System One API, model `jev-latest` | — | Live end-to-end tests (December 2026) |

Other versions may work but are not tested. The `semval4j-langchain4j` module is a small
decision-model port and does not depend on the LangChain4j library. Spring AI is not supported yet.

## API compatibility with 0.1.1

No binary-incompatible changes in any published module; see the [japicmp report](compatibility/README.md).
Behaviour changes that a binary comparison cannot show are listed in the
[migration guide](migration/0.1.1-to-0.2.0.md).
