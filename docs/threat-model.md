# Threat model and hardening

[Version française](threat-model.fr.md)

This page says what `mcp-keycloak-guard` protects, what it trusts, what the integration tests prove, and what it does not cover. It describes version 0.1.0 as read from the code and the tests on 2026-12-15. It is not a security audit and not a certification of any kind.

## What is protected

Two demo tools: `getServerStatus` (realm role `mcp-reader`) and `restartDownstreamService` (realm role `mcp-admin`). The point is that a valid token is not enough: each tool call is checked against the caller's roles.

## Who is involved

- **MCP client** (an agent or an application): holds a bearer token and sends it on the SSE connection (`/sse`) and on every message request (`/mcp/message`).
- **Keycloak**: issues the tokens. The server trusts the signing keys published by the realm named in `issuer-uri`.
- **This server**: validates the token, maps roles, and runs `@PreAuthorize` on each tool method.

## What is trusted

| Trusted | Why it matters |
|---|---|
| The realm behind `issuer-uri` | Anyone who can mint a token in that realm with a `mcp-*` role can call the tools. Realm administration is part of the trust boundary. |
| `realm_access.roles` in the token | The only claim used for authorization. Client roles (`resource_access`) are not read, because `jihedailabs.keycloak.resource-id` is not set. |
| TLS between client and server, and between server and Keycloak | The demo uses plain HTTP and a realm with `sslRequired: none`. See the checklist below. |

## What the tests prove

Integration tests run against a real Keycloak (`GuardedToolsIT`). Each row is a test.

| Case | Result |
|---|---|
| No token, or the string `invalid-token` | 401 on `/sse` |
| Admin claims signed with another RSA key, reusing a real key id | 401 |
| Unsigned token (`alg: none`) | 401 |
| HS256 token | 401 |
| Valid token from another realm, user holds `mcp-admin` there | 401 |
| Reader token | status tool allowed, admin tool refused (MCP tool error) |
| Admin token | both tools allowed |
| User with no MCP role, or only an unknown role | both tools refused |
| Admin token, `serviceName` missing, empty, too long or with other characters | refused (MCP tool error) |
| Admin call, then a reader call with the reader token again | reader still refused (no context leak) |
| Reader and admin clients at the same time | each keeps its own roles |

These are checks on a handful of requests, not a load test and not a proof that no bypass exists.

## Known gaps, shown by tests

Two behaviours are pinned by tests that say they describe current behaviour, not endorse it.

1. **The audience is not validated.** The resource server checks signature, issuer and expiry. A token minted for another client of the same realm (`other-client` in the test realm) opens a session and can call the tools its user's roles allow. If several applications share one realm, any of their tokens carries the same `mcp-*` roles through here. To close this: add an audience mapper in Keycloak, then add an audience validator to the `JwtDecoder`. When that exists, the test `tokenIssuedForAnotherClientOfTheSameRealmIsCurrentlyAccepted` has to expect 401. This is not implemented.
2. **Tokens outlive their expiry by the clock skew.** Spring Security's default tolerance is 60 seconds. In the test, a token with a one-second lifetime still works a few seconds after expiry and is refused after 65 seconds. Shortening the tolerance is a decision for the deployer; it is not changed here.

## Not covered

- **Stolen tokens.** A bearer token works for whoever holds it, until it expires. There is no sender binding (DPoP, mutual TLS) and no introspection, so revoking a session in Keycloak does not stop an already issued token before expiry.
- **Delegation.** An agent acting on behalf of a user (OAuth 2.0 Token Exchange, RFC 8693) is not implemented; see the roadmap in the README.
- **Tool arguments.** `serviceName` is limited to 63 characters matching `^[a-z0-9][a-z0-9-]*$`, checked by the server. That is a format check, not an allow-list: it does not say whether the caller may restart that particular service. Spring AI does not enforce the schema, so a tool you add must validate its own arguments.
- **Audit trail.** The server does not write an authorization decision log.
- **Tool listing.** Whether a reader can see the name of the admin tool in the tool list was not tested.
- **Role name mapping.** The converter upper-cases role names, so two roles that differ only by case map to the same authority. This comes from reading the converter code in `spring-keycloak-toolkit` 0.1.1 and was not tested.
- **CSRF protection is disabled.** That is deliberate for a server that only accepts bearer tokens and sets no cookies. It becomes a problem if cookie-based sessions are ever added.
- **Open endpoints.** `/actuator/health` and `/actuator/info` are open without a token, by design, for probes. So is `/.well-known/oauth-protected-resource` (RFC 9728), which only names the resource and the Keycloak realm that issues tokens. The resource name comes from `mcp-guard.public-url`, not from the request, so a forged `Host` header cannot change it; set it to the URL clients really use.

## Hardening checklist before a real deployment

- Put TLS in front of the server (reverse proxy or ingress) and set `sslRequired` to `external` or `all` on the Keycloak realm.
- Replace the demo realm, its users and its passwords. The files under `docker/` and `src/test/resources/` are for local tests.
- Give each client its own audience, validate it, and keep MCP roles on a realm that serves only MCP servers if you cannot validate it.
- Shorten the access token lifetime in Keycloak; decide on the clock skew.
- Do not expose `/actuator` beyond what probes need.
- Pin the Keycloak image to a tag you have tested, and keep Spring Boot, Spring AI and the MCP SDK updated; see [compatibility](compatibility.md).
- Do not log `Authorization` headers.
- Treat tool arguments as untrusted input.
