# S3xplorer

A JetBrains IDE plugin that provides a Ceph-/S3-style storage browser across the JetBrains product family.

See `ai-context/` for requirements, architecture, decisions, and the task plan. Development rules for AI assistance live in `CLAUDE.md`.

<!-- Plugin description -->
S3xplorer is a Ceph-/S3-compatible storage browser for JetBrains IDEs. Configure one or more endpoints, test connections, list buckets and browse objects — without leaving the IDE.
<!-- Plugin description end -->

## Status

Early scaffolding. Not yet published to the JetBrains Marketplace.

## Build

```
./gradlew build              # compile + test
./gradlew runIde             # launch a sandbox IDE with the plugin installed
./gradlew verifyPlugin       # run Plugin Verifier
./gradlew buildPlugin        # produce distributable zip under build/distributions/
```

## License

MIT — see `LICENSE`.
