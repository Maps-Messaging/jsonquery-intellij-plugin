/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

/** Token scanning independent of the IDE. Never evaluates the expression. */
final class JsonQueryScanner {
  private JsonQueryScanner() {}

  static Token scan(CharSequence text, int start, int end) {
    char c = text.charAt(start);
    int i = start + 1;
    boolean property = start > 0 && text.charAt(start - 1) == '.';
    if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
      while (i < end && " \t\r\n".indexOf(text.charAt(i)) >= 0) i++;
      return new Token(Kind.SPACE, i);
    }
    if (c == '"') {
      while (i < end) {
        char next = text.charAt(i++);
        if (next == '"') return new Token(Kind.STRING, i);
        if (next == '\\' && i < end) i++;
      }
      return new Token(Kind.BAD, i);
    }
    if (identifierStart(c)) {
      while (i < end && (identifierStart(text.charAt(i)) || digit(text.charAt(i)))) i++;
      String value = text.subSequence(start, i).toString();
      Kind kind = property ? Kind.PROPERTY : switch (value) {
        case "true", "false", "null", "and", "or", "in", "not" -> Kind.KEYWORD;
        default -> Kind.IDENTIFIER;
      };
      return new Token(kind, i);
    }
    if (digit(c)) {
      while (i < end && digit(text.charAt(i))) i++;
      if (property) return new Token(Kind.PROPERTY, i);
      if (i + 1 < end && text.charAt(i) == '.' && digit(text.charAt(i + 1))) {
        i++;
        while (i < end && digit(text.charAt(i))) i++;
      }
      if (i < end && (text.charAt(i) == 'e' || text.charAt(i) == 'E')) {
        int exponent = i++;
        if (i < end && (text.charAt(i) == '+' || text.charAt(i) == '-')) i++;
        int first = i;
        while (i < end && digit(text.charAt(i))) i++;
        if (first == i) i = exponent;
      }
      return new Token(Kind.NUMBER, i);
    }
    if (i < end && text.charAt(i) == '=' && "<>=!".indexOf(c) >= 0) return new Token(Kind.OPERATOR, i + 1);
    Kind kind = switch (c) {
      case '(' -> Kind.LPAREN; case ')' -> Kind.RPAREN;
      case '[' -> Kind.LBRACKET; case ']' -> Kind.RBRACKET;
      case '{' -> Kind.LBRACE; case '}' -> Kind.RBRACE;
      case '.' -> Kind.DOT; case ',' -> Kind.COMMA; case ':' -> Kind.COLON;
      case '|' -> Kind.PIPE;
      case '+', '-', '*', '/', '%', '^', '<', '>' -> Kind.OPERATOR;
      default -> Kind.BAD;
    };
    return new Token(kind, i);
  }

  private static boolean identifierStart(char c) {
    return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c == '_' || c == '$';
  }

  private static boolean digit(char c) { return c >= '0' && c <= '9'; }

  enum Kind { SPACE, IDENTIFIER, KEYWORD, PROPERTY, STRING, NUMBER, DOT, OPERATOR,
    LPAREN, RPAREN, LBRACKET, RBRACKET, LBRACE, RBRACE, COMMA, COLON, PIPE, BAD }

  record Token(Kind kind, int end) {}
}
