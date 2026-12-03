# Agent Instructions

## Project and build environment

- This is a Java 17 Maven project using the Maven Wrapper. JavaFX is used for the UI; game logic and tests are primarily headless.
- On Windows PowerShell, use `.\mvnw.cmd`; on macOS/Linux, use `./mvnw`.
- Do not install dependencies or additional tools unless a required dependency or tool is missing.
- Keep changes focused on the request. Preserve existing behavior unless a behavior change is explicitly requested.

## Tests and quality checks

- Add or update focused JUnit 5 regression tests for behavior introduced or fixed.
- Run the relevant test class while developing, then run the full suite before considering a code change complete:
  - Windows: `.\mvnw.cmd -B clean test`
  - macOS/Linux: `./mvnw -B clean test`
- Run SpotBugs and confirm SARIF is generated at `target/spotbugsSarif.json`:
  - Windows: `.\mvnw.cmd -B spotbugs:spotbugs`
  - macOS/Linux: `./mvnw -B spotbugs:spotbugs`
- Run PIT mutation testing for changes affecting production logic:
  - Windows: `.\mvnw.cmd -B test-compile org.pitest:pitest-maven:mutationCoverage`
  - macOS/Linux: `./mvnw -B test-compile org.pitest:pitest-maven:mutationCoverage`
- Run `git diff --check`. Report checks that were not run and why.

## Behavioral and test integrity

- Treat existing tests as behavioral requirements. Do not weaken, remove, skip, or disable tests just to make a build pass.
- When a test exposes a defect, fix the production behavior rather than changing the test’s expected result, unless the requirement itself has changed.
- Preserve deterministic seeded gameplay, save/continue behavior, replay compatibility, inventory and quest semantics, and existing JUnit/PIT configuration unless explicitly asked to change them.
- Follow existing project patterns and keep production changes as small as practical. Update directly related documentation when behavior or workflows change.

## Review and delivery

- Clearly identify every production-code change in the final summary, including its purpose and relevant test coverage, so a human can review it.
- Summarize test and quality-tool results, including failures or limitations.
- Do not push or merge changes automatically. Only do so when explicitly requested.