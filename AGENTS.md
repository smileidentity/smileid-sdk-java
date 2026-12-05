# AGENTS.md

This repository holds Smile ID's V3 server-side SDK for Java.

## Source of truth

The API surface (endpoints, request and response shapes) comes from `specs/v3/openapi.yaml` in [smileidentity/api-reference](https://github.com/smileidentity/api-reference). Read it at a release tag such as `v3.1115.0`, not at `main`. When a task or pull request names a tag, use that one. When the SDK and the spec disagree, the spec wins.

- Ignore anything marked `x-smile-sdk-exclude: true` or `x-internal: true`. These are server-to-server details, such as the HMAC signature headers, that the SDKs leave out on purpose. The SDK doesn't sign requests. It authenticates every call with the spec's `SmileIDToken` scheme: it gets a token from `POST /v3/token` and sends it in the `SmileID-Token` header, in `src/main/java/com/smileidentity/client/Transport.java`. Keep that code when you ignore the excluded headers.
- Don't add endpoints or fields that aren't in the spec. Internal endpoints are kept out of it on purpose.

### Spec coverage

`spec-coverage.json` accounts for every public operation in the spec at its `spec_tag`. It maps each operation, by operationId, to the client method that calls it, and each response header the operation returns to the result or error getter a caller reads it from. Anything the SDK doesn't do is marked `unsupported` with a reason. The `spec-coverage` job in the `Test` workflow checks the file against the spec, and `SpecCoverageTest` checks it against the code: every `method` must exist on the client, and the supported paths must be exactly the request paths in `generated/operations/` and the token request in `Transport`.

A change that adds, removes or stops supporting an operation, or starts or stops exposing a response header, must update `spec-coverage.json` in the same pull request. The file isn't part of the published jar.

## Layout

- `src/main/java/com/smileidentity/generated/` — wire models and thin per-operation functions. This tree is hand-written for now, because there is no generator yet. Edit it by hand, but keep it shaped like generator output: wire models and one thin function per operation, with no business logic. A generator will replace it later.
- `src/main/java/com/smileidentity/client/` — hand-written client code: `SmileID` (builder plus config), the transport (headers, auth, retries, multipart serialization) and the resource namespaces.
- `src/main/java/com/smileidentity/errors/` — hand-written error types and the error-body parser.
- `src/main/java/com/smileidentity/helpers/` — hand-written helpers: `BinaryInput`, validators, and the `waitUntilComplete` polling helper.

Public method and parameter names are camelCase; wire field names are always verbatim snake_case, mapped with Jackson `@JsonProperty` at the serialization boundary. Never rename a wire field.

## Keeping the SDKs in step

This SDK is one of the `smileid-sdk-*` repositories, which share one design. A change to the public API here should be made the same way in the others: the same operations, option names and defaults, adjusted only for each language's naming conventions.

Automated pull requests use these labels and branches:

| Label | Branch | Meaning |
|---|---|---|
| `spec-sync` | `spec-sync/rolling` | Brings the SDK up to a new spec tag. There is one rolling pull request at a time, and the automation finds it by this branch name, so don't open another. |
| `spec-sync` | `spec-sync/<scope>` | A manual run limited to one part of the spec, such as AML operations. |
| `spec-sync` and `breaking` | `spec-sync/breaking-<tag>` | A change that needs a major release. Breaking changes always get their own pull request. |
| `release` | `release/vX.Y.Z` | A version bump and changelog entry. Made by hand for now. An automated release train is planned. |

Porting changes between SDKs automatically, with the `parity-port` label, is planned but not built yet.

The `breaking` label is not only for automation. CI fails any pull request that breaks the public API unless it has the `breaking` label, including pull requests made by hand.

Add `parity:skip` to a pull request that should not be ported to the other SDKs.

Tests:

- Every new operation needs a golden fixture test, which checks the exact request body and headers, and tests that parse its responses. Golden fixture tests live in `src/test/java/com/smileidentity/client/GoldenFixturesTest.java`; follow the existing cases there. Shared persona cases for integration tests live in the private `smileid-sdk-fixtures` repository.
- Changed lines must be fully covered by tests. Don't add coverage exclusion comments.

## Running tests

```bash
./gradlew build   # compiles, runs tests, checks formatting (Spotless) and generated/ coverage
./gradlew test    # tests only
```

`./gradlew build` fails unless `generated/` has 100% line and branch coverage (JaCoCo). The HTML report is in `build/reports/jacoco/test/html/`. Add tests to close a gap; do not exclude code from coverage.

The `Quality gates` workflow also compares the public API with the newest stable `vX.Y.Z` tag that is an ancestor of the base branch (job `api-compat`). It fails on a break the base branch doesn't already have, unless the pull request is labelled `breaking`. On bot pull requests it also requires 100% coverage of changed lines (`diff-cover`) and no new coverage exclusions (`scripts/check-coverage-exclusions.sh`).

To run the API comparison locally, use `scripts/check-api-compat.sh`. It finds the last release tag (run `git fetch --tags` first), downloads that release's jar from Maven Central and runs `./gradlew japicmp` against it. A bare `./gradlew japicmp` fails, because it has nothing to compare with. Report the comparison as done only if the script printed which tag it compared with.

`scripts/bump-version.sh <major|minor|patch>` bumps the version and dates the changelog for a release. On a pull request labelled `release`, or on a `release/vX.Y.Z` branch, the `release-guards` job runs `scripts/check-release.sh`: the same checks `release.yml` runs on the tag. Fix any failure before merging, because a pushed tag can't be moved.

Tests are offline and use OkHttp MockWebServer. The end-to-end sandbox test (`EndToEndTest`) skips unless `SMILE_PARTNER_ID` and `SMILE_API_KEY` are set in the environment.

Compilation needs a working JDK 11: the root and `example/` toolchains are both `JavaLanguageVersion.of(11)`. No toolchain download repository is configured, so Gradle will not fetch one, and the build fails with "Cannot find a Java installation ... languageVersion=11". Run `./gradlew javaToolchains` to see which JDKs Gradle found and why it rejected any. For example, on Apple Silicon an x86_64 JDK 11 without Rosetta shows as invalid. Install an arm64 JDK 11, such as Temurin 11, rather than changing the toolchain line. If you do change it locally, do not commit it, and say in the pull request that you did not compile on Java 11.

`-PtestJavaVersion=<n>` only chooses the JVM the tests run on (the default is 11). It does not remove the need for JDK 11. CI runs `./gradlew build -PtestJavaVersion=11`, and `./gradlew test -PtestJavaVersion=21` followed by `./gradlew -p example build`.

## Org-wide agent conventions

For agent conventions that apply across Smile ID repositories, see [smileidentity/agents](https://github.com/smileidentity/agents) (private repository, internal contributors only).
