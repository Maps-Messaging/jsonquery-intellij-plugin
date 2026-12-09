/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import io.mapsmessaging.jsonquery.JsonQueryCompiler;
import io.mapsmessaging.jsonquery.functions.FunctionDocumentation;
import io.mapsmessaging.jsonquery.functions.FunctionRegistry;
import java.util.Set;

final class JsonQueryRuntime {
  private static final FunctionRegistry REGISTRY = loadRegistry();

  private JsonQueryRuntime() {}

  private static FunctionRegistry loadRegistry() {
    Thread thread = Thread.currentThread();
    ClassLoader previous = thread.getContextClassLoader();
    try {
      thread.setContextClassLoader(JsonQueryCompiler.class.getClassLoader());
      return FunctionRegistry.builtIns();
    } finally {
      thread.setContextClassLoader(previous);
    }
  }

  static Set<String> names() {
    return REGISTRY.asMap().keySet();
  }

  static FunctionDocumentation documentation(String name) {
    return REGISTRY.getDocumentation(name);
  }

  static JsonQueryCompiler compiler() {
    return new JsonQueryCompiler(REGISTRY);
  }
}
