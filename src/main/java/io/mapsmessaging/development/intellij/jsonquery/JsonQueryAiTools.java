/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.mapsmessaging.jsonquery.JsonQueryCompileException;
import io.mapsmessaging.jsonquery.parser.JsonQueryParseException;
import java.util.concurrent.CancellationException;
import java.util.function.Function;

/** Local, explicit-input operations. Does not access project files or playground state. */
final class JsonQueryAiTools {
  static final int MAX_QUERY_CHARS = 65_536;
  static final int MAX_JSON_CHARS = 1_048_576;
  private static final Gson GSON = new GsonBuilder().serializeNulls().disableHtmlEscaping().create();

  private JsonQueryAiTools() {}

  static JsonObject validate(String query) {
    try {
      checkQuery(query);
      JsonQueryRuntime.compiler().compileWithDiagnostics(query);
      return success();
    } catch (RuntimeException exception) {
      return failure("compile", exception);
    }
  }

  static JsonObject execute(String query, String inputJson) {
    JsonElement input;
    try {
      if (inputJson == null || inputJson.isBlank()) throw new IllegalArgumentException("Input JSON is required");
      if (inputJson.length() > MAX_JSON_CHARS) throw new IllegalArgumentException("Input JSON exceeds " + MAX_JSON_CHARS + " characters");
      input = JsonParser.parseString(inputJson);
    } catch (RuntimeException exception) {
      return failure("input", exception);
    }
    long start = System.nanoTime();
    Function<JsonElement, JsonElement> compiled;
    try {
      checkQuery(query);
      compiled = JsonQueryRuntime.compiler().compileWithDiagnostics(query);
    } catch (RuntimeException exception) {
      return failure("compile", exception);
    }
    try {
      JsonElement value = compiled.apply(input);
      if (value == null) value = JsonNull.INSTANCE;
      if (GSON.toJson(value).length() > MAX_JSON_CHARS) {
        return failure("execute", "Result JSON exceeds " + MAX_JSON_CHARS + " characters");
      }
      JsonObject result = success();
      result.add("result", value);
      result.addProperty("elapsedMillis", (System.nanoTime() - start) / 1_000_000.0);
      return result;
    } catch (RuntimeException exception) {
      return failure("execute", exception);
    }
  }

  static void checkQuery(String query) {
    if (query == null || query.isBlank()) throw new IllegalArgumentException("JsonQuery expression is required");
    if (query.length() > MAX_QUERY_CHARS) throw new IllegalArgumentException("Expression exceeds " + MAX_QUERY_CHARS + " characters");
  }

  static JsonObject success() {
    JsonObject result = new JsonObject();
    result.addProperty("ok", true);
    return result;
  }

  static JsonObject failure(String phase, String message) {
    JsonObject result = new JsonObject();
    result.addProperty("ok", false);
    result.addProperty("phase", phase);
    result.addProperty("message", message);
    return result;
  }

  static JsonObject failure(String phase, RuntimeException exception) {
    if (exception instanceof CancellationException) throw exception;
    String message = exception.getMessage();
    JsonObject result = failure(phase, message == null ? exception.getClass().getSimpleName() : message);
    if (exception instanceof JsonQueryCompileException diagnostic) {
      result.addProperty("startOffset", diagnostic.getStartOffset());
      result.addProperty("endOffset", diagnostic.getEndOffset());
    } else if (exception instanceof JsonQueryParseException diagnostic && diagnostic.getPosition() >= 0) {
      result.addProperty("position", diagnostic.getPosition());
    }
    return result;
  }

  static String json(JsonObject value) {
    return GSON.toJson(value);
  }
}
