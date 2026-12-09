# API compatibility: 0.1.1 → 0.2.0

Generated with `japicmp-maven-plugin` 0.23.0 (`mvn verify -Pcompat`) against the artifacts published on
Maven Central, on 2026-12-09, Java 21.0.9.

| Module | Binary-incompatible changes | Source-incompatible changes | Report |
|---|---|---|---|
| semval4j-core | 0 | 0 | [report](japicmp-0.1.1-to-0.2.0-core.md) |
| semval4j-jakarta | 0 | 1 (see below) | [report](japicmp-0.1.1-to-0.2.0-jakarta.md) |
| semval4j-langchain4j | 0 | 0 | [report](japicmp-0.1.1-to-0.2.0-langchain4j.md) |
| semval4j-typesafe | 0 | 0 | [report](japicmp-0.1.1-to-0.2.0-typesafe.md) |
| semval4j-spring-boot-starter | 0 | 0 | [report](japicmp-0.1.1-to-0.2.0-spring-boot-starter.md) |
| semval4j-test | 0 | 0 | [report](japicmp-0.1.1-to-0.2.0-test.md) |

The single source-level flag is `@SemanticValid.include()`, a new annotation element. japicmp reports
it as `METHOD_ABSTRACT_ADDED_TO_CLASS` because annotation elements are abstract methods. The element
has a default value (`{}`), so every existing use of `@SemanticValid` compiles unchanged; only code that
*implements* the annotation interface itself (unusual) would need to add the method.

Behavioural changes that japicmp cannot see are listed in the
[migration guide](../migration/0.1.1-to-0.2.0.md).
