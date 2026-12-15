# Security policy

[Version française](SECURITY.fr.md)

## Supported versions

Only the current `main` branch. The `pom.xml` says 0.1.0; no tag or release has been published yet, so there is no older supported line.

## Reporting a vulnerability

Write to `contact@winnemchi.tn` with the subject `mcp-keycloak-guard security`. Please do not open a public issue for something that can be exploited.

Useful in a report: the commit or version, what you did, what you expected and what happened, and a way to reproduce it. Use test tokens and a throwaway realm. Never send a real token, password or key.

This is a one-person project. I aim to acknowledge a report within seven days and to tell you what I plan to do about it. I cannot promise a fix date, and there is no bug bounty. If a fix is warranted, I will agree on a disclosure date with you and credit you if you want that.

## What counts

In scope: the code in this repository, its configuration, and anything in the documentation that would lead someone to a weaker setup than the text claims.

Already documented, and not a vulnerability report on its own: the gaps listed in the [threat model](docs/threat-model.md), such as the audience not being validated and tokens being accepted inside the clock skew. A concrete proposal to close one is welcome as a normal pull request or issue.

Out of scope: the demo realm and its users. Their passwords are labelled `-only-for-local-demo` and exist only for local runs and tests. Problems in Keycloak, Spring or the MCP SDK themselves belong to those projects.
