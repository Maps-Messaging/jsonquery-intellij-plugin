/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.intellij.mcpserver.McpTool;
import com.intellij.mcpserver.McpToolCallResult;
import com.intellij.mcpserver.McpToolCallResultContent;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import io.mapsmessaging.jsonquery.JsonQueryParser;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.CoroutineContext;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.serialization.json.Json;
import org.jetbrains.annotations.NotNull;

public final class JsonQueryAiToolsTest extends BasePlatformTestCase {
  public void testReferenceMatchesRegistry() throws Exception {
    assertEquals(JsonQueryRuntime.names().size(), JsonQueryAiReference.functions().getAsJsonArray("functions").size());
    JsonObject function = JsonQueryAiReference.function("atan2");
    assertNotNull(function);
    assertEquals("number", function.get("returnType").getAsString());
    assertEquals("atan2(y: number, x: number) : number",
        function.getAsJsonArray("signatures").get(0).getAsJsonObject().get("text").getAsString());
    assertNull(JsonQueryAiReference.function("ATAN2"));
    String markdown = JsonQueryAiReference.markdown();
    assertTrue(markdown.contains("## Operators"));
    assertTrue(markdown.contains("### `atan2`"));
  }

  public void testValidationAndSourceOffsets() {
    assertTrue(JsonQueryAiTools.validate("sqrt(.x)").get("ok").getAsBoolean());
    JsonObject invalid = JsonQueryAiTools.validate("sqrtt(.x)");
    assertFalse(invalid.get("ok").getAsBoolean());
    assertEquals("compile", invalid.get("phase").getAsString());
    assertEquals(0, invalid.get("startOffset").getAsInt());
    assertEquals(5, invalid.get("endOffset").getAsInt());
    assertFalse(JsonQueryAiTools.validate("sqrt(").get("ok").getAsBoolean());
    assertFalse(JsonQueryAiTools.validate(" ").get("ok").getAsBoolean());
    assertFalse(JsonQueryAiTools.validate(" ".repeat(JsonQueryAiTools.MAX_QUERY_CHARS) + "1").get("ok").getAsBoolean());
  }

  public void testExecutionUsesSuppliedDataAndReportsErrors() {
    String query = "{heading: atan2(.east, .north), speed: sqrt(.east * .east + .north * .north)}";
    JsonObject response = JsonQueryAiTools.execute(query, "{\"east\":3,\"north\":4}");
    assertTrue(response.get("ok").getAsBoolean());
    JsonObject result = response.getAsJsonObject("result");
    assertEquals(5.0, result.get("speed").getAsDouble(), 0.000001);
    assertEquals(Math.atan2(3, 4), result.get("heading").getAsDouble(), 0.000001);
    assertTrue(response.get("elapsedMillis").getAsDouble() >= 0);
    assertEquals("input", JsonQueryAiTools.execute("1", "{").get("phase").getAsString());
    assertEquals("compile", JsonQueryAiTools.execute("sqrtt(1)", "{}").get("phase").getAsString());
    assertEquals("execute", JsonQueryAiTools.execute("sum()", "{}").get("phase").getAsString());
    assertTrue(JsonQueryAiTools.execute("sqrt(-1)", "{}").get("result").isJsonNull());
    assertEquals("input", JsonQueryAiTools.execute("1", "1".repeat(JsonQueryAiTools.MAX_JSON_CHARS + 1)).get("phase").getAsString());
  }

  public void testFormatPreservesAst() {
    String query = "{heading:atan2(.east,.north),speed:sqrt(.x*.x+.y*.y)}";
    JsonObject result = JsonQueryAiFormatter.format(query, getProject());
    assertTrue(result.toString(), result.get("ok").getAsBoolean());
    String formatted = result.get("query").getAsString();
    assertEquals(JsonQueryParser.parse(query), JsonQueryParser.parse(formatted));
    assertTrue(formatted.contains("heading: atan2"));
    assertFalse(JsonQueryAiFormatter.format("sqrt(", getProject()).get("ok").getAsBoolean());
  }

  public void testMcpToolDescriptorsAndInvocation() {
    List<McpTool> tools = new JsonQueryMcpToolsProvider().getTools();
    assertEquals(Set.of("jsonquery_list_functions", "jsonquery_function_info", "jsonquery_validate",
        "jsonquery_execute", "jsonquery_format", "jsonquery_language_reference"),
        tools.stream().map(tool -> tool.getDescriptor().getName()).collect(Collectors.toSet()));
    McpTool execution = find(tools, "jsonquery_execute");
    assertEquals(Set.of("query", "inputJson"), execution.getDescriptor().getInputSchema().getRequiredProperties());
    JsonObject args = new JsonObject();
    args.addProperty("query", "sqrt(.x)");
    args.addProperty("inputJson", "{\"x\":9}");
    McpToolCallResult response = invoke(execution, args);
    assertFalse(response.isError());
    assertEquals(3.0, structured(response).get("result").getAsDouble(), 0.000001);
    assertTrue(invoke(execution, new JsonObject()).isError());

    McpToolCallResult list = invoke(find(tools, "jsonquery_list_functions"), new JsonObject());
    assertEquals(JsonQueryRuntime.names().size(), structured(list).getAsJsonArray("functions").size());
    JsonObject lookup = new JsonObject();
    lookup.addProperty("name", "sqrt");
    assertEquals("sqrt", structured(invoke(find(tools, "jsonquery_function_info"), lookup)).getAsJsonObject("function").get("name").getAsString());
    lookup.addProperty("name", "sqrtt");
    assertTrue(invoke(find(tools, "jsonquery_function_info"), lookup).isError());

    JsonObject validate = new JsonObject();
    validate.addProperty("query", "sqrtt(1)");
    assertTrue(invoke(find(tools, "jsonquery_validate"), validate).isError());
    validate.addProperty("query", "{x:1,y:2}");
    assertFalse(invoke(find(tools, "jsonquery_format"), validate).isError());

    McpToolCallResult reference = invoke(find(tools, "jsonquery_language_reference"), new JsonObject());
    assertFalse(reference.isError());
    assertTrue(((McpToolCallResultContent.Text) reference.getContent()[0]).getText().contains("### `sqrt`"));
  }

  private static McpTool find(List<McpTool> tools, String name) {
    return tools.stream().filter(tool -> tool.getDescriptor().getName().equals(name)).findFirst().orElseThrow();
  }

  private static JsonObject structured(McpToolCallResult response) {
    return JsonParser.parseString(response.getStructuredContent().toString()).getAsJsonObject();
  }

  private static McpToolCallResult invoke(McpTool tool, JsonObject args) {
    kotlinx.serialization.json.JsonObject input =
        (kotlinx.serialization.json.JsonObject) Json.Default.parseToJsonElement(args.toString());
    return (McpToolCallResult) tool.call(input, new Continuation<McpToolCallResult>() {
      @Override
      public @NotNull CoroutineContext getContext() {
        return EmptyCoroutineContext.INSTANCE;
      }

      @Override
      public void resumeWith(@NotNull Object result) {
        throw new AssertionError("Expected a synchronous MCP result");
      }
    });
  }
}
