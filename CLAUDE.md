# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Repository status

This repository is **pre-implementation**. It currently contains only planning documents under `ai-context/` (German). There is no source code, no `build.gradle.kts`, no `plugin.xml`, no Gradle wrapper yet. The first implementation work will scaffold the project according to the documents listed below.

## Authoritative context

Before starting any non-trivial task, read the relevant doc(s). They are the source of truth and supersede anything you might infer from partial code:

- `ai-context/requirements.md` — functional/non-functional requirements, acceptance criteria (R/N/Q/T/A/U/O/C-numbered)
- `ai-context/architecture.md` — hexagonal layout, target package structure, runtime flows, threading rules
- `ai-context/decisions.md` — ADR-0001..ADR-0010 (Kotlin, IntelliJ Platform Gradle Plugin 2.x, single-module start, hexagonal+DDD-light, Coroutines over Reactor, cross-IDE-first, secrets separation, thin UI, Split Mode, verifier/publishing early)
- `ai-context/tasks.md` — phased task plan (Phase 0–9) with a per-task Definition of Done
- `ai-context/claude.md` — the German-language working rules; the rules below are the English distillation

## Product

JetBrains Marketplace plugin: a Ceph-/S3-style storage browser intended to run across multiple JetBrains IDEs (IntelliJ IDEA, WebStorm, PhpStorm, PyCharm, GoLand). Bounded context: `storage-browser`. Core entities: `StorageConnection`, `Bucket`, `ObjectEntry`, `PluginSettings`.

## Target stack

- **Language:** Kotlin
- **Build:** Gradle Kotlin DSL + **IntelliJ Platform Gradle Plugin 2.x** (1.x is deprecated — do not use)
- **Concurrency:** Kotlin Coroutines + Flow/StateFlow (**not** Reactor — explicitly rejected in ADR-0005)
- **Tests:** JUnit 5 + JetBrains Test Framework; Plugin Verifier in CI
- **Single Gradle module** at the start (ADR-0003) with disciplined package boundaries

## Target package layout

Inside `src/main/kotlin/<group>/<plugin>/`:

```
domain/        { model, service, event, port }
application/   { command, query, usecase, dto }
infrastructure/
  intellij/    { action, toolwindow, settings, startup, mapping }
  storage/     { ceph, settings }
  telemetry/
bootstrap/
```

Ports expected: `StorageBrowserPort`, `ConnectionTestPort`, `PluginSettingsPort`, `CredentialStorePort`.

## Non-negotiable rules

1. **Hexagonal boundary is load-bearing.** `domain/` and `application/` must not import any IntelliJ Platform, Swing, or SDK classes. IntelliJ, AWS/S3 SDK, and persistence code live only in `infrastructure/` adapters. Application depends on ports (interfaces in `domain/port`), never on concrete adapters.
2. **No blocking I/O on the EDT.** Every network/SDK call goes through a coroutine on an appropriate dispatcher. UI consumes prepared view models / DTOs, never raw SDK responses. Propagate cancellation; use structured concurrency (no free-floating `GlobalScope`).
3. **Cross-IDE first.** Target IntelliJ Platform APIs only. Do **not** add dependencies on `com.intellij.java`, PSI/language plugins, or IDEA-Ultimate-only features unless a requirement genuinely demands it — and then justify it in the PR. Any product-specific extension must be optional and encapsulated.
4. **Split Mode / Remote Development ready.** Keep UI-near logic separate from resource/backend logic. Do not assume files, processes, or sockets are local to the frontend.
5. **Secrets separation.** Access keys, secret keys, and tokens go to IntelliJ Password Safe / secret storage via `CredentialStorePort`. Never persist them in ordinary `PersistentStateComponent` settings. Never log them; mask endpoints in error messages when relevant.
6. **Thin UI.** No domain logic inside `AnAction`, `ToolWindowFactory`, `Configurable`, dialogs, or Swing components. These call application use cases and render state only.
7. **Marketplace-fit from day one.** `plugin.xml`, plugin ID, name, vendor, icon, description, change notes, signing, and Plugin Verifier matrix are first-class concerns, not cleanup work.
8. **Errors are modeled, not leaked.** Raw SDK exceptions do not cross into application/UI. Translate to domain error types (validation / auth / authz / endpoint unreachable / timeout / infra) and map to UI messages in application.
9. **UI states are explicit:** `Loading`, `Loaded`, `Empty`, `Error` — no implicit spinners hiding missing state modeling.

## Commit rules (explicit user rule)

- **Never commit autonomously.** Only commit when the user explicitly asks.
- Commit messages in **English**, following conventional best practice. The rest of the codebase context is in German, but commits stay English.
- Small, well-scoped commits with visible intent. No hidden side-changes.

## Pre-merge architecture checks

Before finishing a change, verify:

- No domain logic landed in `AnAction`, `ToolWindowFactory`, or `Configurable`.
- No new product-specific plugin dependency was added (or it is documented why).
- No blocking I/O is reachable from the EDT path.
- No secrets are logged or persisted to ordinary state.
- The change is Split-Mode-plausible and plausible in all target IDE types.

## Working mode for new features

Follow the order from `ai-context/claude.md`:

1. Name the use case and domain model first.
2. Define ports.
3. Then add adapters and UI.
4. Explicitly consider threading and error paths.
5. Prioritize tests for domain and application.
6. Last: update `plugin.xml`, resources, and marketplace-facing metadata.

## Build/test commands

Once the Gradle project is scaffolded (Phase 1 in `tasks.md`), the standard IntelliJ Platform Gradle Plugin 2.x tasks apply: `./gradlew build`, `./gradlew test`, `./gradlew runIde` (launches sandbox IDE with the plugin), `./gradlew verifyPlugin` (Plugin Verifier), `./gradlew signPlugin`, `./gradlew publishPlugin`. Until the scaffold exists, these commands will not work — do not run them expecting output.
