/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.intellij.mcpserver.McpCallInfo;
import com.intellij.mcpserver.McpCallInfoKt;
import com.intellij.mcpserver.McpTool;
import com.intellij.mcpserver.McpToolCallResult;
import com.intellij.mcpserver.McpToolCallResultContent;
import com.intellij.mcpserver.McpToolDescriptor;
import com.intellij.mcpserver.McpToolSchema;
import com.intellij.mcpserver.McpToolsProvider;
import com.intellij.openapi.project.Project;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import kotlin.coroutines.Continuation;
import kotlinx.serialization.json.Json;
import kotlinx.serialization.json.JsonPrimitive;
import org.jetbrains.annotations.NotNull;

/** Optional IntelliJ 253 MCP provider; no server or AI client is started by this plugin. */
public final class JsonQueryMcpToolsProvider implements McpToolsProvider {
  private static final String QUERY = "JsonQuery expression, at most 65536 UTF-16 code units";
  private static final String INPUT = "Explicit sample JSON text, at most 1048576 UTF-16 code units";

  @Override
  public @NotNull List<McpTool> getTools() {
    return List.of(
        tool("jsonquery_list_functions", "List registered JsonQuery function names. Read-only; no file or playground access.", Map.of(),
            (args, project) -> {
              JsonObject result = JsonQueryAiTools.success();
              JsonArray names = new JsonArray();
              JsonQueryAiReference.names().forEach(names::add);
              result.add("functions", names);
              return response(result);
            }),
        tool("jsonquery_function_info", "Read signatures, parameter names/types, return type, description and example for a registered function. Names are case-sensitive.",
            Map.of("name", "Exact registered function name"), (args, project) -> {
              String name = requiredString(args, "name");
              JsonObject function = JsonQueryAiReference.function(name);
              if (function == null) return response(JsonQueryAiTools.failure("lookup", "Unknown function: " + name));
              JsonObject result = JsonQueryAiTools.success();
              result.add("function", function);
              return response(result);
            }),
        tool("jsonquery_validate", "Compile an expression without evaluating it. Returns JSON with ok, or phase/message and available zero-based UTF-16 offsets (endOffset exclusive). Runtime data types are not validated.",
            Map.of("query", QUERY), (args, project) -> response(JsonQueryAiTools.validate(requiredString(args, "query")))),
        tool("jsonquery_execute", "Compile and execute against only the supplied sample JSON text. Returns JSON with ok, result and elapsedMillis or phase/message and available compile offsets. Does not read files or the playground; no network operations. Input and serialized result limits apply; there is no execution timeout. Use small trusted examples.",
            Map.of("query", QUERY, "inputJson", INPUT), (args, project) -> response(JsonQueryAiTools.execute(requiredString(args, "query"), requiredString(args, "inputJson")))),
        tool("jsonquery_format", "Format an expression using the IntelliJ JsonQuery formatter on a temporary nonphysical PSI file. Returns JSON with ok and query, or a format diagnostic. Does not edit or save any project file.",
            Map.of("query", QUERY), (args, project) -> response(JsonQueryAiFormatter.format(requiredString(args, "query"), project))),
        tool("jsonquery_language_reference", "Read the complete JsonQuery syntax and current registered function reference in Markdown. Read-only.", Map.of(),
            (args, project) -> new McpToolCallResult(new McpToolCallResultContent[]{new McpToolCallResultContent.Text(JsonQueryAiReference.markdown())}, null, false)));
  }

  private static McpTool tool(String name, String description, Map<String, String> parameters, Operation operation) {
    JsonObject properties = new JsonObject();
    parameters.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
      JsonObject property = new JsonObject();
      property.addProperty("type", "string");
      property.addProperty("description", entry.getValue());
      properties.add(entry.getKey(), property);
    });
    McpToolSchema schema = new McpToolSchema(toMcpJson(properties), parameters.keySet(), Map.of(), "definitions");
    return new Tool(new McpToolDescriptor(name, description, schema, null), operation);
  }

  private static String requiredString(kotlinx.serialization.json.JsonObject args, String name) {
    if (!(args.get(name) instanceof JsonPrimitive value) || !value.isString()) {
      throw new IllegalArgumentException("Required string argument: " + name);
    }
    return value.getContent();
  }

  private static kotlinx.serialization.json.JsonObject toMcpJson(JsonObject object) {
    return (kotlinx.serialization.json.JsonObject) Json.Default.parseToJsonElement(JsonQueryAiTools.json(object));
  }

  private static McpToolCallResult response(JsonObject result) {
    String json = JsonQueryAiTools.json(result);
    return new McpToolCallResult(new McpToolCallResultContent[]{new McpToolCallResultContent.Text(json)},
        toMcpJson(result), !result.get("ok").getAsBoolean());
  }

  @FunctionalInterface
  private interface Operation {
    McpToolCallResult run(kotlinx.serialization.json.JsonObject args, Project project) throws IOException;
  }

  private record Tool(McpToolDescriptor descriptor, Operation operation) implements McpTool {
    @Override
    public @NotNull McpToolDescriptor getDescriptor() {
      return descriptor;
    }

    @Override
    public Object call(@NotNull kotlinx.serialization.json.JsonObject args,
        @NotNull Continuation<? super McpToolCallResult> continuation) {
      try {
        McpCallInfo info = McpCallInfoKt.getMcpCallInfoOrNull(continuation.getContext());
        return operation.run(args, info == null ? null : info.getProject());
      } catch (CancellationException exception) {
        throw exception;
      } catch (IOException exception) {
        return response(JsonQueryAiTools.failure("reference", exception.getMessage()));
      } catch (RuntimeException exception) {
        return response(JsonQueryAiTools.failure("tool", exception));
      }
    }
  }
}
