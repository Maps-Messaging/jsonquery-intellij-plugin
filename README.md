# JsonQuery IntelliJ Plugin

IntelliJ IDEA language support for [MapsMessaging JsonQuery](https://github.com/Maps-Messaging/JsonQuery), an embeddable JSON query and transformation engine. This standalone community project is intended to make expressions easier to author, particularly in digital twin configurations, without introducing a dependency on the MapsMessaging server.

## Status

Initial development. The original editor features have been exercised in an installed IntelliJ plugin. The additional features below still require a full IntelliJ SDK build and integration verification:

- `.jqry` files and syntax highlighting for JsonQuery expressions.
- Bracket matching.
- Function name completion with signatures and return types from the JsonQuery function registry.
- Native Quick Documentation (Ctrl+Q), hover documentation and parameter information (Ctrl+P) using core function metadata.
- Parser/compiler-backed syntax and compile-time argument validation with source-ranged function diagnostics.
- Native Reformat Code integration for spacing, object layout and pipelines.
- Registered `JsonQuery` language for manual language injection where the IDE's host language supports injection.
- Unknown-function spelling quick fixes using the library registry (Alt+Enter).
- Inline parameter name hints, avoiding ambiguous overloads.
- Automatic language injection for inline digital twin JsonQuery projections (optional YAML integration).
- JsonQuery playground for local execution and sample JSON / JSON Schema property completion.

## Example

```text
{
    heading: atan2(.east, .north),
    speed: sqrt(.x * .x + .y * .y),
    hash: geohash(.latitude, .longitude, 8)
}
```

## Build and development

Requirements: JDK 21, Gradle 9+, network access to JetBrains and Maven artifact repositories. The initial target is IntelliJ IDEA 2025.3 (build 253); compatibility with other builds has not been verified. The default JsonQuery dependency is `io.mapsmessaging:JsonQuery:1.2.0-SNAPSHOT` from the MapsMessaging snapshot repository. Override `jsonQueryVersion` in `gradle.properties` or with `-PjsonQueryVersion=...` to select a published compatible version. The snapshot must be accessible from the build machine and include the FunctionDocumentation and compileWithDiagnostics APIs; rebuild or refresh the JsonQuery snapshot before building the plugin.

```shell
gradle test
gradle runIde
gradle buildPlugin
```

Install the generated ZIP from `build/distributions` using Settings > Plugins > Install Plugin from Disk. To generate the Gradle wrapper locally with a compatible Gradle 9.x release, run:

```powershell
gradle wrapper --gradle-version 9.2.1
.\gradlew.bat wrapper --gradle-version 9.2.1
.\gradlew.bat --refresh-dependencies clean test buildPlugin
```

The generated scripts, wrapper JAR and wrapper properties must be retained together.

Create a `.jqry` file and use Code > Reformat Code (Ctrl+Alt+L on the default Windows/Linux keymap). For embedded Java, JSON or YAML expressions, use IntelliJ's Inject Language or Reference intention and select JsonQuery when available.

## Digital twin YAML injection

When the YAML plugin is enabled, inline projection expressions are automatically injected under `DigitalTwinManager` when the sibling `type` is `jsonquery`:

```yaml
DigitalTwinManager:
  configurations:
    - sources:
        - projection:
            type: jsonquery
            query: 'sqrt(.x * .x + .y * .y)'
```

`queryFile` and unrelated YAML values are never injected by this feature.

## Playground and input field completion

Open the JsonQuery tool window. Supply sample JSON, optionally an input JSON Schema, and a JsonQuery expression. **Run query** compiles and executes the expression locally on a background thread and shows formatted JSON and elapsed compilation/execution time. No messaging server is required.

**Use input/schema for completion** sets an explicit, project-local, in-memory input context. Ctrl+Space suggests simple property paths from samples and schema properties, array items, combinations and local JSON Pointer references. This is input-context completion, not JSON Schema validation. External references are not fetched, and completion after pipes is not attempted because pipeline stages may change the input shape.

## AI Assistant and MCP

The optional JetBrains MCP Server integration contributes six tools to the IDE's existing MCP server. It does not require AI Assistant or start a separate server. Enable MCP Server in IntelliJ's settings and configure an MCP-capable AI client to connect to the IDE (for AI Assistant or Junie, enable the client-side MCP integration where supported). Inspect the client's tool list before relying on the tools; availability depends on the client and MCP server configuration.

| Tool | Operation |
| --- | --- |
| `jsonquery_list_functions` | Discover names from the installed registry |
| `jsonquery_function_info` | Read a function's signatures, description and examples |
| `jsonquery_validate` | Compile supplied expression text without evaluating it |
| `jsonquery_execute` | Compile and run an expression against explicit sample JSON |
| `jsonquery_format` | Format supplied text on a temporary nonphysical PSI file |
| `jsonquery_language_reference` | Read the live syntax and function reference |

The tools return JSON text with an `ok` flag for validation, execution and formatting. Compile diagnostics include a zero-based UTF-16 position or start/end offsets when available; the end offset is exclusive. Execution returns JSON and elapsed time. Query size is limited to 65,536 characters and input/serialized result to 1,048,576 characters. These are size limits, not a runtime sandbox or execution timeout. Use small trusted samples. None of the tools reads playground data, project files or live telemetry automatically, edits files, or transmits data on its own. A connected AI client may transmit the arguments and results to its provider.

The Markdown [language reference](docs/language-reference.md) and machine-readable [functions.json](docs/functions.json) are generated from the resolved JsonQuery registry. Regenerate after changing the library snapshot:

```shell
gradle --refresh-dependencies generateJsonQueryReference
```

`docs/syntax.md` is the maintained syntax source. `AGENTS.md` and `.aiassistant/rules/jsonquery.md` provide agent and AI Assistant guidance for this repository. Copy the relevant guidance into a consuming project if you want it applied there; plugin installation alone does not configure AI rules in other projects. The live MCP reference always uses the installed registry rather than the checked-in documentation snapshot. See `docs/examples` for sample expressions.

## Architecture

The IDE lexer and recoverable delimiter tree are for editing; the existing JsonQuery parser and compiler are authoritative for validation. Functions are discovered from the library, not a separate hardcoded registry. Formatting is conservative: it adjusts whitespace and avoids attempting to format syntactically invalid expressions. IDE integration tests cover AST equivalence, idempotence, completion and validation.

## Planned work

- Run the full Gradle test suite and verify the additional features in an actual IDE.
- Generate and retain the Gradle wrapper.
- Run `gradle verifyPlugin` against the configured IntelliJ target.
- Argument-level diagnostics and Marketplace distribution are deferred.

## License

Apache License 2.0 with the Commons Clause. See [LICENSE](LICENSE).
