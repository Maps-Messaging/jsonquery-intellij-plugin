# JsonQuery language reference

JsonQuery is the MapsMessaging expression language for selecting and transforming JSON. It compiles an expression once and evaluates it against JSON data. It is not jq, JavaScript, JSONPath or a general scripting language. The installed JsonQuery compiler and function registry are authoritative; use validation and representative input before relying on a transformation.

## Expressions and paths

- Double-quoted strings, numbers, `true`, `false` and `null` are literals. Signed numeric literals and decimal/exponent notation are supported. Use `\n`, `\r`, `\t`, `\"` and `\\` for supported string escapes. Do not assume every JSON or JavaScript escape is supported in textual expressions.
- Property paths start with a dot: `.position.latitude`. Use `.items.0.name` for a zero-based array index and `."key with spaces"` for a quoted property name. Do not use a bare dot or jq-style `.items[0]` indexing.
- Functions are case-sensitive and called as `name(argument, ...)`; arguments may be expressions. Some functions consume the current input with no explicit argument, such as `size()` or `sum()`. Registry entries also include functions used internally by operators or literal syntax; use the examples as guidance.
- Parentheses group expressions. Array expressions use `[.x, .y]`; object expressions use `{x: .x, y: .y}`. Object keys can be identifiers or quoted strings. Do not add trailing commas.
- Pipe stages use `|`: `filter(.active == true) | map(.name)`. Each stage receives the previous result, not necessarily the original input. `filter(predicate)` evaluates an expression against each element; `selector("age >= 21")` uses a literal JMS selector instead.

## Operators

Highest to lowest precedence: property access/grouping, `^`, `* / %`, `+ -`, `< <= > >=`, `== !=`, `in` and `not in`, `and`, `or`, `|`. Use parentheses to make grouping explicit. Chained power, comparison and equality operators are not supported. `not(value)` is a function, not a unary `!` operator. Numeric negation in a literal is supported; do not assume unary minus on arbitrary expressions. `+` can also concatenate when either operand is a string.

## Types, null and precision

Functions operate on Gson JSON values. Return type annotations in the function catalogue describe intended results; many functions also return JSON null or raise errors for missing or invalid values. Behaviour is function-specific. `exists(.field)` can distinguish an existing null-valued property from a missing one. Compile-time success does not prove the query is valid for every input. The textual parser uses binary64 numeric literals; use quoted decimal strings or exact numeric fields for large integers with the integer/bitwise functions. Do not silently convert units, invent field names or assume integer precision beyond that supported by the engine.

## Examples

```text
{heading: atan2(.east, .north), speed: sqrt(.east * .east + .north * .north)}
```

With `{"east":3,"north":4}`, speed is 5 and heading is approximately 0.643501 radians. `atan2(y, x)` returns radians, not degrees.

```text
filter(.age >= 21) | map(.name)
```

With `[{"age":20,"name":"A"},{"age":24,"name":"B"}]`, the result is `["B"]`.

```text
{latitude: .lat / 10000000, longitude: .lon / 10000000}
```

Use this conversion only when the input specification states that coordinates are scaled by 10^7.

## AI-assisted authoring

Discover functions from the installed registry, use `jsonquery_function_info` to check signatures, validate the query, execute against user-provided representative JSON, inspect the output and format the final expression. Never report an expression as tested unless the actual validation or execution succeeded. The MCP tools are optional and do not automatically read any project file or playground content. Only pass sample data the user has authorised for the AI client.
