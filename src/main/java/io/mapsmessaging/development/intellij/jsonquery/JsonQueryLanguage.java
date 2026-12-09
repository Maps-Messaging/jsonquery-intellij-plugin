/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.lang.Language;

public final class JsonQueryLanguage extends Language {
  public static final JsonQueryLanguage INSTANCE = new JsonQueryLanguage();

  private JsonQueryLanguage() {
    super("JsonQuery");
  }
}
