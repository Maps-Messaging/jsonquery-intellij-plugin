# JsonQuery IntelliJ Plugin

IntelliJ IDEA language support for [MapsMessaging JsonQuery](https://github.com/Maps-Messaging/JsonQuery), an embeddable JSON query and transformation engine. This standalone community project is intended to make expressions easier to author, particularly in digital twin configurations, without introducing a dependency on the MapsMessaging server.

## Status

Initial development. The following editor features are implemented in source and await IntelliJ SDK build and integration verification:

- `.jqry` files and syntax highlighting for JsonQuery expressions.
- Bracket matching.
- Function name completion with signatures and return types from the JsonQuery function registry.
- Native Quick Documentation (Ctrl+Q), hover documentation and parameter information (Ctrl+P) using core function metadata.
- Parser/compiler-backed syntax and compile-time argument validation with source-ranged function diagnostics.
- Native Reformat Code integration for spacing, object layout and pipelines.
- Registered `JsonQuery` language for manual language injection where the IDE's host language supports injection.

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

Install the generated ZIP from `build/distributions` using Settings > Plugins > Install Plugin from Disk. A Gradle wrapper is not included in this initial source delivery.

Create a `.jqry` file and use Code > Reformat Code (Ctrl+Alt+L on the default Windows/Linux keymap). For embedded Java, JSON or YAML expressions, use IntelliJ's Inject Language or Reference intention and select JsonQuery when available. Automatic injection into digital twin-specific configuration keys is not implemented yet.

## Architecture

The IDE lexer and recoverable delimiter tree are for editing; the existing JsonQuery parser and compiler are authoritative for validation. Functions are discovered from the library, not a separate hardcoded registry. Formatting is conservative: it adjusts whitespace and avoids attempting to format syntactically invalid expressions. IDE integration tests cover AST equivalence, idempotence, completion and validation.

## Planned work

- Verify the build and test the plugin in an actual IDE.
- Automatic language injection for digital twin configuration expressions.
- Query execution against sample JSON and sample-data field completion.
- Plugin verification and distribution packaging.

## License

Apache License 2.0 with the Commons Clause. See [LICENSE](LICENSE).
