# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project status

Warlock 2 is a Simutronics game client (GemStone/DragonRealms via the StormFront/SGE protocol), built as an **Eclipse RCP (OSGi) application** with **Maven Tycho**. Per `README.md` the project is abandoned in favor of [warlock3](https://github.com/sproctor/warlock3/); this repo is kept building as a modernized RCP/Tycho codebase.

## Build & run

The build requires **Java 17** (the bundle execution environment), not a newer JDK that may be the shell default. Use the Maven wrapper:

```bash
# Full build: generate parsers, compile, run tests, build the product for all platforms
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./mvnw clean verify

# One module (and the modules it depends on)
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./mvnw -am -pl bundles/cc.warlock.core.stormfront verify

# Resume a failed reactor from a module
./mvnw clean verify -rf :cc.warlock.core.stormfront
```

- The **first build downloads the Eclipse 2024-12 target platform** (hundreds of MB) from download.eclipse.org.
- Product archives are written to `releng/cc.warlock.product/target/products/` (one per OS/arch).
- Run the materialized app (Linux example):
  `releng/cc.warlock.product/target/products/warlock2/linux/gtk/x86_64/warlock2/warlock2`

### Tests

Tests are an `eclipse-test-plugin` run by tycho-surefire during `verify` (test classes match `*Test`):

```bash
# Run only the test module
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./mvnw -am -pl tests/cc.warlock.core.test verify

# A single class / method
./mvnw -am -pl tests/cc.warlock.core.test verify -Dtest=StreamTest
./mvnw -am -pl tests/cc.warlock.core.test verify -Dtest=StreamTest#testClear
```

Note: the only surviving unit test is `StreamTest` (pure model test). The old SGE integration tests were removed because they targeted a removed connection API and required a live Simutronics server.

## Architecture

Bundles are layered; the lower three (`cc.warlock.core*`) are UI-free and the upper two add SWT/JFace.

- **`bundles/cc.warlock.core`** — platform-independent client model. Key abstractions: `IWarlockClient`/`WarlockClient` (a connected session), `IStream`/`Stream` (named text streams the UI renders), `IConnection` (network), and the settings/configuration providers under `settings/`. `WarlockClientRegistry` is the global registry of active clients and broadcasts lifecycle events to listeners.

- **`bundles/cc.warlock.core.script`** — scripting. Engines implement `IScriptEngine`, are contributed through the **`cc.warlock.core.script.scriptEngines`** extension point, and are looked up via `ScriptEngineRegistry`. Two engines: **WSL** (Warlock Scripting Language — ANTLR3 grammar `wsl/internal/WSL.g`) and **JavaScript** (Mozilla Rhino). Scripts manipulate a session through `IScriptCommands`.

- **`bundles/cc.warlock.core.stormfront`** — the StormFront/SGE protocol implementation. The server stream is an XML-like protocol parsed by the JavaCC grammar `internal/stormfront.jj` (`StormFrontProtocolParser`); each element is dispatched to a `*TagHandler` in `tags/` — this is the protocol→model translation layer. `network/SGEConnection` handles login + game selection; `network/StormFrontConnection` carries the game stream.

- **`bundles/cc.warlock.rcp`** — the RCP application and SWT/JFace UI. `application/WarlockApplication` is the `IApplication` entry point; views (`GameView`, `ConnectionView`, `ScriptManager`, …) observe the core model and render it. Defines custom extension points **`macroCommands`**, **`macroVariables`**, **`connectionCommands`** (keybinding/command extensibility), tied together by `ui/macros/MacroRegistry`.

- **`bundles/cc.warlock.rcp.stormfront`** — StormFront-specific UI (login wizard, SF views) bridging the SF core client to the RCP UI.

**Runtime data flow:** connection → protocol parser → tag handlers mutate the core client model → UI views observe via listeners and render. User input / macros / scripts go back out through `IScriptCommands` → client → connection. Bundles communicate via OSGi services and Eclipse extension points (standard `org.eclipse.ui.*` plus the custom `cc.warlock.*` points above).

## Build mechanics worth knowing

- **Generated parsers** land in each bundle's `src-gen/` (gitignored, registered as a Tycho source folder in `build.properties`). `maven-clean-plugin` (configured in `releng/cc.warlock.configuration/pom.xml`) wipes `src-gen/` on `clean`, so parser changes only take effect after a clean. JavaCC must stay `isStatic=false` (the hand-written token manager uses instance state).
- **Third-party libraries** (commons-lang3/codec, Rhino, antlr-runtime, jsap) come from Maven Central via the `<location type="Maven">` block in `releng/cc.warlock.target/cc.warlock.target.target`. antlr-runtime and jsap have no OSGi manifest and are bnd-wrapped there. Because Maven Central bundle symbolic names differ from the old Eclipse Orbit names, bundles depend on these libraries via **`Import-Package`**, not `Require-Bundle`. Exception: `cc.warlock.rcp` uses **`Require-Bundle: com.martiansoftware.jsap`** because JSAP reflectively loads its string-parser classes (e.g. `JSAP.STRING_PARSER`) through the thread context classloader at runtime, so the consuming bundle needs visibility to *all* of JSAP's packages, not just `com.martiansoftware.jsap`. A plain `Import-Package` compiles but throws `NoClassDefFoundError: .../stringparsers/StringStringParser` at startup.
- **Shared build config** (Tycho version, Java release, target platform, environments) lives in the parent pom `releng/cc.warlock.configuration/pom.xml`. The reactor: root `pom.xml` → `bundles`, `features`, `tests`, `releng`.
- The **product** (`releng/cc.warlock.product/warlock2.product`) is **feature-based** (`useFeatures="true"`): `org.eclipse.platform` + the two warlock features; p2 resolves the full bundle closure.
- `cc.warlock.rcp/warlock-updates.properties` is generated at build time from `warlock-updates.properties-source` (copy-rename + replacer), substituting the auto-update channel — override with `-Dchannel=...`.

## Conventions

- This is a PDE/Tycho project: each bundle's identity, dependencies, and exports live in `META-INF/MANIFEST.MF`, and what gets compiled/packaged is driven by `build.properties` (`source..`, `bin.includes`) — **not** by the pom. Edit those, not Maven `<dependencies>`, to change a bundle's classpath.
- Source layout is the flat PDE convention (`src/` per bundle), not Maven's `src/main/java`.
