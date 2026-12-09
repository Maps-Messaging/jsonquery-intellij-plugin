/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.IFileElementType;
import java.util.EnumMap;
import java.util.Map;

final class JsonQueryTypes {
  static final IFileElementType FILE = new IFileElementType(JsonQueryLanguage.INSTANCE);
  static final IElementType GROUP = new IElementType("GROUP", JsonQueryLanguage.INSTANCE);
  static final IElementType OBJECT = new IElementType("OBJECT", JsonQueryLanguage.INSTANCE);
  static final IElementType ARRAY = new IElementType("ARRAY", JsonQueryLanguage.INSTANCE);
  private static final Map<JsonQueryScanner.Kind, IElementType> TYPES =
      new EnumMap<>(JsonQueryScanner.Kind.class);

  static {
    for (JsonQueryScanner.Kind kind : JsonQueryScanner.Kind.values()) {
      TYPES.put(
          kind,
          switch (kind) {
            case SPACE -> TokenType.WHITE_SPACE;
            case BAD -> TokenType.BAD_CHARACTER;
            default -> new IElementType(kind.name(), JsonQueryLanguage.INSTANCE);
          });
    }
  }

  static IElementType type(JsonQueryScanner.Kind kind) {
    return TYPES.get(kind);
  }

  private JsonQueryTypes() {}
}
