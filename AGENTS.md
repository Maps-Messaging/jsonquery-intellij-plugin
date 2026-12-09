# JsonQuery IntelliJ plugin

When working with JsonQuery expressions:

- Read `docs/language-reference.md` and `docs/functions.json`; regenerate them with `gradle generateJsonQueryReference` if the core snapshot changes. `docs/syntax.md` is the maintained syntax source.
- Prefer the live `jsonquery_list_functions` and `jsonquery_function_info` MCP tools when available. Do not invent functions or substitute jq, JSONPath or JavaScript syntax.
- Use `jsonquery_validate` before describing an expression as compilable, and `jsonquery_execute` with authorised representative JSON before describing its output as verified. Formatting is available via `jsonquery_format`.
- Compilation alone does not validate runtime data types. Preserve units, exact field names and expected output schema. Do not silently infer unknown units or fields.
- Do not pass secrets, operational telemetry or unrelated project files to AI tools without permission.

For plugin changes, retain Java 21 and the configured IntelliJ SDK target. Keep the core library authoritative and MCP integration optional. Do not edit generated reference files manually; regenerate from the resolved registry. Run `gradle test buildPlugin` and report any tests not run.
