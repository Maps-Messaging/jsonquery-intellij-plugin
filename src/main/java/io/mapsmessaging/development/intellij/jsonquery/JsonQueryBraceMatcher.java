/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryScanner.Kind.*;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryTypes.type;

import com.intellij.lang.BracePair;
import com.intellij.lang.PairedBraceMatcher;
import com.intellij.psi.PsiFile;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JsonQueryBraceMatcher implements PairedBraceMatcher {
  @Override
  public BracePair @NotNull [] getPairs() {
    return new BracePair[] {
      new BracePair(type(LPAREN), type(RPAREN), false),
      new BracePair(type(LBRACKET), type(RBRACKET), false),
      new BracePair(type(LBRACE), type(RBRACE), true)
    };
  }

  @Override
  public boolean isPairedBracesAllowedBeforeType(
      @NotNull IElementType left, @Nullable IElementType context) {
    return true;
  }

  @Override
  public int getCodeConstructStart(PsiFile file, int openingBraceOffset) {
    return openingBraceOffset;
  }
}
