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

### Test selection and design

- Prioritize high-impact, under-tested behavior, especially shared commands or workflows whose defects can affect multiple gameplay systems. Use known defects and current coverage or mutation reports as evidence; treat baseline metrics as dated snapshots.
- Write focused Arrange–Act–Assert tests for success and rejection paths. Cover meaningful boundaries and assert observable state, including that rejected actions preserve relevant items, health, position, resources, and turns.
- Use `@CsvSource` for simple cases with the same setup and assertions; use `@MethodSource` for derived boundaries or richer fixtures. Keep tests for semantically different behaviors separate.
- Use `GameSession.submit` when verifying command integration, such as turn costs or scheduler behavior; call `execute` directly when isolating command behavior from end-of-turn effects.
- Prefer fixed maps and seeded or scripted randomness. Fuzz only bounded, repeatable inputs, asserting general invariants rather than specific random outcomes.

### SpotBugs triage and remediation

- Treat SpotBugs findings as leads to investigate, not automatic proof of defects. Check the rule, source, callers, and relevant domain invariants before changing code.
- Classify each finding as a confirmed issue, false positive, or intentional accepted risk. Record the evidence and rationale; do not suppress or dismiss findings without review.
- For mutable-reference findings, trace who can mutate the object and which invariants are affected. Prefer detached immutable snapshots or dedicated read-only wrappers that do not expose the mutable implementation; route updates through narrow methods on the owning class.
- Add focused tests for encapsulation changes, including snapshot isolation and collection immutability, while preserving gameplay, scoring, and replay behavior.
- For broad warnings such as constructor exceptions, consider the application’s actual threat model. Avoid widespread refactoring solely to silence a theoretical warning; if retained, document it as accepted risk rather than calling it a false positive unless the rule truly does not apply.
- Run SpotBugs against freshly compiled classes and verify the current `target/spotbugsSarif.json`. A local scan does not close GitHub Code Scanning alerts; confirm closure only after a fresh SARIF upload or an explicit dismissal with a documented reason.

## Behavioral and test integrity

- Treat existing tests as behavioral requirements. Do not weaken, remove, skip, or disable tests just to make a build pass.
- When a test exposes a defect, fix the production behavior rather than changing the test’s expected result, unless the requirement itself has changed.
- Preserve deterministic seeded gameplay, save/continue behavior, replay compatibility, inventory and quest semantics, and existing JUnit/PIT configuration unless explicitly asked to change them.
- Follow existing project patterns and keep production changes as small as practical. Update directly related documentation when behavior or workflows change.

## Review and delivery

- Clearly identify every production-code change in the final summary, including its purpose and relevant test coverage, so a human can review it.
- Summarize test and quality-tool results, including failures or limitations.
- Do not push or merge changes automatically. Only do so when explicitly requested.