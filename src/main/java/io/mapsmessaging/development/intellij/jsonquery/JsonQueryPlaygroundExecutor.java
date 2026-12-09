/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.function.Function;

final class JsonQueryPlaygroundExecutor {
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeNulls().create();

  private JsonQueryPlaygroundExecutor() {}

  static Result execute(String input, String query) {
    if (input.isBlank()) throw new IllegalArgumentException("Sample JSON is required to run a query");
    JsonElement data = JsonParser.parseString(input);
    long start = System.nanoTime();
    Function<JsonElement, JsonElement> compiled = JsonQueryRuntime.compiler().compileWithDiagnostics(query);
    JsonElement value = compiled.apply(data);
    double elapsed = (System.nanoTime() - start) / 1_000_000.0;
    return new Result(GSON.toJson(value), elapsed);
  }

  record Result(String json, double elapsedMillis) {}
}
