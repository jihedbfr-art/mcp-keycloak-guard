# Contributing

[Version française](CONTRIBUTING.fr.md)

Thanks for looking. This is a small reference project with one maintainer, so a short, focused change is easier to review than a large one.

## Run it

You need JDK 17, Maven and a running Docker daemon.

```bash
mvn -B verify
```

The integration tests start a real Keycloak with Testcontainers. Expect two to three minutes: one test waits about 65 seconds for a token and the clock skew to expire.

To try the server by hand, follow [Run the example](README.md#run-the-example).

## What helps most

- A test for a case the suite does not cover. Token and role boundaries are the heart of this project.
- A report that the project builds and passes on a version listed as untested in [compatibility](docs/compatibility.md), with the versions you used.
- A correction to the documentation, in English and French.

Please open an issue first for anything that changes behaviour: a new identity provider, token exchange (RFC 8693), audience validation, or a different default. The [roadmap](README.md#roadmap) says what is planned.

## Rules for a pull request

- One subject per pull request. A change to the CI workflow stays in its own pull request, separate from code or content.
- Add or update tests for any behaviour you touch. Do not weaken, skip or delete a test to make a change pass. Two tests are characterization tests (audience and expiry); if you change that behaviour on purpose, change the test and say why.
- Documentation exists in English and French with the same structure. Update both files, or say in the pull request that the French needs a second pair of eyes.
- No real secrets, tokens or addresses. Demo values keep the `-only-for-local-demo` suffix.
- Commit messages follow the existing style: `fix:`, `feat:`, `test:`, `docs:`, `chore:`.
- By contributing you agree that your change is released under the [MIT licence](LICENSE).

## What to expect

I aim to answer within a week. It may take longer. A pull request that is closed is not a judgement of you; the reason will be in the comment.
