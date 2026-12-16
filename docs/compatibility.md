# Compatibility

[Version française](compatibility.fr.md)

What `mcp-keycloak-guard` 0.1.0 is built and tested with, read from `pom.xml`, the resolved dependency tree and the tests on 2026-12-15. Anything not listed as tested was not tested.

## Tested

| Component | Version | Where it comes from |
|---|---|---|
| Java | 17 (Temurin in CI, 17.0.11 locally) | `java.version` in `pom.xml`, `ci.yml` |
| Spring Boot | 3.5.16 | parent of `pom.xml` |
| Spring Security | 6.5.11 (resource server, JOSE) | resolved by Spring Boot 3.5.16 |
| Nimbus JOSE + JWT | 9.37.4 | resolved by Spring Security |
| Spring AI | 1.1.8, starter `spring-ai-starter-mcp-server-webmvc` | `spring-ai-bom` in `pom.xml` |
| MCP Java SDK | 0.18.3 (`io.modelcontextprotocol.sdk:mcp`, with `mcp-core` and `mcp-spring-webmvc`) | resolved by Spring AI 1.1.8 |
| MCP protocol revision | `2025-11-25` is the latest revision string in the SDK's schema class; the SSE transport classes still refer to `2024-11-05` | read from the jar; not checked against clients of any revision |
| Transport | SSE by default: `/sse` and `/mcp/message`; streamable HTTP on `/mcp` with `spring.ai.mcp.server.protocol=STREAMABLE`; server type `SYNC` | `application.yml`, README |
| Keycloak (integration tests) | `quay.io/keycloak/keycloak:26.7.1` | default in `GuardedToolsIT`, read from the system property `keycloak.container.image` |
| Keycloak (local demo) | `quay.io/keycloak/keycloak:26.0` | `docker/docker-compose.yml` |
| `spring-keycloak-toolkit` | v0.1.1, through JitPack | `pom.xml` |
| Testcontainers Keycloak | 4.4.1 | `pom.xml` |

The integration tests need a running Docker daemon. `mvn -B verify` takes about 65 seconds longer than the other tests because one test waits for a token to expire and for the clock skew to pass.

## Not tested

- Other Keycloak versions than the two above.
- Spring Boot, Spring Security or Spring AI other than the versions above, including Spring Boot 4 and Spring AI 2.x. The Dependabot bump to Spring AI 2.1.0 failed all 12 integration tests on Spring Boot 3.3.5 (`NoClassDefFoundError` on a Jackson annotation); I read it as a Boot 4 requirement and have not read the release notes.
- Stdio transport, and MCP clients other than the SDK's own client and the one tool run by hand (`mcp-attest` 1.3.1, streamable mode, tool-role decisions only; it did not exercise audience, expiry or issuer).
- Other identity providers. Only Keycloak realm roles are mapped.
- Windows, macOS or Java 21 as the runtime. CI runs Ubuntu with Java 17.

## Changing a version

Upgrade one component at a time and run `mvn -B verify`. A failing boundary test is the signal to read the release notes before shipping: the tests in `GuardedToolsIT` cover rejected tokens, role checks and the two behaviours described in the [threat model](threat-model.md).
