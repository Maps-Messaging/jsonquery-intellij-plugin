/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.lexer.LexerBase;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JsonQueryLexer extends LexerBase {
  private CharSequence buffer;
  private int offset;
  private int end;
  private JsonQueryScanner.Token token;

  @Override
  public void start(
      @NotNull CharSequence buffer, int startOffset, int endOffset, int initialState) {
    this.buffer = buffer;
    offset = startOffset;
    end = endOffset;
    read();
  }

  private void read() {
    token = offset < end ? JsonQueryScanner.scan(buffer, offset, end) : null;
  }

  @Override
  public int getState() {
    return 0;
  }

  @Override
  public @Nullable IElementType getTokenType() {
    return token == null ? null : JsonQueryTypes.type(token.kind());
  }

  @Override
  public int getTokenStart() {
    return offset;
  }

  @Override
  public int getTokenEnd() {
    return token == null ? end : token.end();
  }

  @Override
  public void advance() {
    if (token != null) {
      offset = token.end();
      read();
    }
  }

  @Override
  public @NotNull CharSequence getBufferSequence() {
    return buffer;
  }

  @Override
  public int getBufferEnd() {
    return end;
  }
}
