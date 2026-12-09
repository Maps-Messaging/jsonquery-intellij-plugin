/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Recognises input field paths at a completion caret without evaluating any query. */
final class JsonQueryPropertyPath {
  private static final Pattern PATH = Pattern.compile("(?:\\.(?:[A-Za-z_$][A-Za-z0-9_$]*|[0-9]+))*\\.([A-Za-z_$][A-Za-z0-9_$]*|[0-9]*)$");
  private JsonQueryPropertyPath() {}

  static Path pathAt(String source, int offset) {
    if (offset < 1 || offset > source.length()) return null;
    String before = source.substring(0, offset);
    Matcher matcher = PATH.matcher(before);
    if (!matcher.find()) return null;
    int start = matcher.start();
    if (start > 0 && (Character.isJavaIdentifierPart(before.charAt(start - 1)) || before.charAt(start - 1) == '.')) return null;
    // Suppress completion in strings and after a pipeline that may have changed the input shape.
    for (int i = 0; i < offset;) {
      JsonQueryScanner.Token token = JsonQueryScanner.scan(source, i, source.length());
      if (token.kind() == JsonQueryScanner.Kind.PIPE) return null;
      if (i <= start && start < token.end() && token.kind() != JsonQueryScanner.Kind.DOT) return null;
      i = token.end();
    }
    String[] segments = before.substring(start + 1).split("\\.", -1);
    List<String> parents = new ArrayList<>();
    for (int i = 0; i < segments.length - 1; i++) parents.add(segments[i]);
    return new Path(List.copyOf(parents), segments[segments.length - 1]);
  }

  record Path(List<String> parents, String prefix) {}
}
