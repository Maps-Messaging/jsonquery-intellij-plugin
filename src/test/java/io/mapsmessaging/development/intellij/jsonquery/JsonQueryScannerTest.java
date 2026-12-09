/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.List;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryScanner.Kind.*;

public class JsonQueryScannerTest {
  @Test public void testNumericPropertyAndExponent() {
    assertEquals(List.of(DOT, PROPERTY, DOT, PROPERTY, SPACE, OPERATOR, SPACE, NUMBER), kinds(".0.1 + 1e-3"));
  }
  @Test public void testStringEscapes() {
    assertEquals(List.of(IDENTIFIER, LPAREN, STRING, COMMA, SPACE, STRING, RPAREN), kinds("pick(\"a\\\"b\", \"c\")"));
  }
  @Test public void testIncompleteExpression() {
    assertEquals(List.of(IDENTIFIER, LPAREN, BAD), kinds("sqrt(\"unfinished"));
  }
  @Test public void testKeywordsAsProperties() {
    assertEquals(List.of(DOT, PROPERTY, SPACE, KEYWORD, SPACE, KEYWORD), kinds(".true and false"));
  }
  private static List<JsonQueryScanner.Kind> kinds(String source) {
    List<JsonQueryScanner.Kind> result = new ArrayList<>();
    int offset = 0;
    while (offset < source.length()) {
      JsonQueryScanner.Token token = JsonQueryScanner.scan(source, offset, source.length());
      assertTrue(token.end() > offset);
      result.add(token.kind());
      offset = token.end();
    }
    return result;
  }
}
