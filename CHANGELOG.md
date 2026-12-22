# Changelog

[Version française](CHANGELOG.fr.md)

The `pom.xml` says 0.1.0. No tag or release has been published, so everything below is on `main` and unreleased.

## Unreleased

- 2026-12-22: `serviceName` of `restartDownstreamService` is bounded: at most 63 characters, `^[a-z0-9][a-z0-9-]*$`. The bounds are in the advertised tool schema and are checked by the server. Upper case, underscores, dots, an empty value and a missing value are now refused. Two new integration cases on each transport (30 tests).
- 2026-12-18: protected resource metadata (RFC 9728). A refused request answers `WWW-Authenticate: Bearer realm="mcp-keycloak-guard", resource_metadata="..."` and `/.well-known/oauth-protected-resource` is public. New property `mcp-guard.public-url`. Run by hand, `mcp-attest` 1.3.1 no longer reports its protected-resource-metadata finding; it still reports the unbounded `serviceName` argument. One new integration case on each transport (26 tests).
- 2026-12-17: Spring Boot 3.3.5 to 3.5.16, which brings Spring Security 6.3.4 to 6.5.11 and Nimbus JOSE + JWT 9.37.3 to 9.37.4. The integration tests pass on both transports; the audience and clock-skew behaviour pinned by the tests is unchanged.
- 2026-12-16: streamable HTTP transport on `/mcp`, enabled with `spring.ai.mcp.server.protocol=STREAMABLE`. SSE stays the default. The 12 integration cases now run against both transports (24 tests).
- 2026-12-16: dependency updates: Spring AI 1.0.0 to 1.1.8 (which brings MCP Java SDK 0.10.0 to 0.18.3), Testcontainers Keycloak 4.3.1 to 4.4.1, Testcontainers 1.21.3 to 1.21.4, and the CI actions. All 12 integration tests pass. Major Spring AI bumps are ignored until a Spring Boot 4 migration.
- 2026-12-15: documentation: [threat model and hardening checklist](docs/threat-model.md) and [compatibility](docs/compatibility.md), in English and French.
- 2026-12-15: seven new integration cases (forged signature, `alg: none`, HS256, another realm, unknown role, another client of the same realm, expiry). The suite goes from 5 to 12 tests. Two of them record current behaviour on purpose: audience is not validated, and tokens are accepted inside the 60 second clock skew.
- 2026-12-15: demo passwords now end in `-only-for-local-demo` (demo realm, test realm, Keycloak bootstrap admin). User names are unchanged. If you log in to the demo by hand, use the new values.
- 2026-12-15: `SECURITY`, `CONTRIBUTING` and `CHANGELOG` files and GitHub issue and pull request templates.
- 2026-10-15: the Docker Compose health check now probes Keycloak readiness on the management port 9000 and `--wait` can be used before starting the application.
- 2026-10-15: tool roles are enforced across SSE calls, with the security context carried to the Reactor worker that runs the tool.
- 2026-09-08: first version: a Spring AI MCP server whose tools are guarded by Keycloak realm roles.
