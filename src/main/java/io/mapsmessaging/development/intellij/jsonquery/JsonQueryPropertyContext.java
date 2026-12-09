/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.intellij.openapi.components.Service;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** Explicit, per-project input context. Does not evaluate a query or resolve external schema references. */
@Service(Service.Level.PROJECT)
public final class JsonQueryPropertyContext {
  private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*");
  private volatile Snapshot snapshot = new Snapshot(null, null);

  void setInput(String sampleText, String schemaText) {
    JsonElement sample = sampleText.isBlank() ? null : JsonParser.parseString(sampleText);
    JsonElement schema = schemaText.isBlank() ? null : JsonParser.parseString(schemaText);
    if (schema != null && !schema.isJsonObject() && !schema.isJsonPrimitive()) {
      throw new IllegalArgumentException("JSON Schema must be an object or a boolean");
    }
    if (schema != null && schema.isJsonPrimitive() && !schema.getAsJsonPrimitive().isBoolean()) {
      throw new IllegalArgumentException("JSON Schema must be an object or a boolean");
    }
    snapshot = new Snapshot(sample, schema);
  }

  Set<String> fields(List<String> parents) {
    Snapshot current = snapshot;
    Set<String> result = new TreeSet<>();
    collectSample(current.sample(), parents, 0, result);
    collectSchema(current.schema(), current.schema(), parents, 0, result, new HashSet<>(), 0);
    return result;
  }

  private static void collectSample(JsonElement node, List<String> path, int index, Set<String> result) {
    if (node == null || node.isJsonNull()) return;
    if (node.isJsonArray()) {
      if (index < path.size() && path.get(index).matches("[0-9]+")) {
        try {
          int item = Integer.parseInt(path.get(index));
          if (item < node.getAsJsonArray().size()) collectSample(node.getAsJsonArray().get(item), path, index + 1, result);
        } catch (NumberFormatException ignored) {
          // Index cannot address this sample array.
        }
      } else {
        for (JsonElement item : node.getAsJsonArray()) collectSample(item, path, index, result);
      }
    } else if (node.isJsonObject()) {
      JsonObject object = node.getAsJsonObject();
      if (index == path.size()) {
        object.keySet().stream().filter(JsonQueryPropertyContext::validField).forEach(result::add);
      } else {
        collectSample(object.get(path.get(index)), path, index + 1, result);
      }
    }
  }

  private static void collectSchema(JsonElement node, JsonElement root, List<String> path, int index,
      Set<String> result, Set<String> resolving, int depth) {
    if (node == null || !node.isJsonObject() || depth > 64) return;
    JsonObject object = node.getAsJsonObject();
    JsonElement ref = object.get("$ref");
    if (ref != null && ref.isJsonPrimitive() && ref.getAsJsonPrimitive().isString()) {
      String value = ref.getAsString();
      String key = index + ":" + value;
      if (value.startsWith("#/") && resolving.add(key)) {
        collectSchema(resolve(root, value), root, path, index, result, resolving, depth + 1);
        resolving.remove(key);
      }
    }
    for (String combination : List.of("allOf", "anyOf", "oneOf")) {
      JsonElement alternatives = object.get(combination);
      if (alternatives != null && alternatives.isJsonArray()) {
        for (JsonElement alternative : alternatives.getAsJsonArray()) {
          collectSchema(alternative, root, path, index, result, resolving, depth + 1);
        }
      }
    }
    JsonElement properties = object.get("properties");
    if (properties != null && properties.isJsonObject()) {
      if (index == path.size()) {
        properties.getAsJsonObject().keySet().stream().filter(JsonQueryPropertyContext::validField).forEach(result::add);
      } else {
        collectSchema(properties.getAsJsonObject().get(path.get(index)), root, path, index + 1, result, resolving, depth + 1);
      }
    }
    JsonElement items = object.get("items");
    if (items != null) {
      int nextIndex = index < path.size() && path.get(index).matches("[0-9]+") ? index + 1 : index;
      collectSchema(items, root, path, nextIndex, result, resolving, depth + 1);
    }
    JsonElement prefixItems = object.get("prefixItems");
    if (prefixItems != null && prefixItems.isJsonArray() && index < path.size() && path.get(index).matches("[0-9]+")) {
      try {
        int item = Integer.parseInt(path.get(index));
        if (item < prefixItems.getAsJsonArray().size()) {
          collectSchema(prefixItems.getAsJsonArray().get(item), root, path, index + 1, result, resolving, depth + 1);
        }
      } catch (NumberFormatException ignored) {
        // Index cannot address the schema tuple.
      }
    }
  }

  private static JsonElement resolve(JsonElement root, String ref) {
    JsonElement node = root;
    for (String segment : ref.substring(2).split("/", -1)) {
      if (node == null || !node.isJsonObject()) return null;
      node = node.getAsJsonObject().get(segment.replace("~1", "/").replace("~0", "~"));
    }
    return node;
  }

  private static boolean validField(String name) {
    return IDENTIFIER.matcher(name).matches();
  }

  private record Snapshot(JsonElement sample, JsonElement schema) {}
}
