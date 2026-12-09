/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryScanner.Kind.*;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryTypes.type;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.Nullable;

/** Finds function calls in the existing recoverable delimiter tree. */
final class JsonQueryFunctionCall {
  private JsonQueryFunctionCall() {}

  static @Nullable PsiElement nameElement(@Nullable PsiElement element) {
    if (element == null || element.getLanguage() != JsonQueryLanguage.INSTANCE || element.getNode() == null) return null;
    IElementType token = element.getNode().getElementType();
    if (token != type(IDENTIFIER) && token != type(KEYWORD)) return null;
    PsiElement next = element.getNextSibling();
    while (next instanceof PsiWhiteSpace) next = next.getNextSibling();
    if (next == null || next.getNode().getElementType() != JsonQueryTypes.GROUP) return null;
    return element;
  }

  static @Nullable PsiElement nameForGroup(PsiElement group) {
    PsiElement previous = group.getPrevSibling();
    while (previous instanceof PsiWhiteSpace) previous = previous.getPrevSibling();
    return nameElement(previous);
  }

  static @Nullable PsiElement atOffset(PsiFile file, int offset) {
    if (offset < 0 || offset > file.getTextLength()) return null;
    PsiElement name = nameElement(file.findElementAt(offset));
    if (name == null && offset > 0) {
      PsiElement previous = nameElement(file.findElementAt(offset - 1));
      if (previous != null && previous.getTextRange().getEndOffset() == offset) name = previous;
    }
    return name;
  }

  static @Nullable PsiElement argumentGroup(PsiFile file, int offset) {
    if (offset <= 0 || offset > file.getTextLength()) return null;
    PsiElement element = file.findElementAt(offset - 1);
    while (element != null && element != file) {
      if (element.getNode().getElementType() == JsonQueryTypes.GROUP) {
        PsiElement last = element.getLastChild();
        boolean closed = last != null && last.getNode().getElementType() == type(RPAREN);
        if ((!closed || offset < element.getTextRange().getEndOffset()) && nameForGroup(element) != null) {
          return element;
        }
      }
      element = element.getParent();
    }
    return null;
  }

  static int parameterIndex(PsiElement group, int offset) {
    int index = 0;
    for (PsiElement child = group.getFirstChild(); child != null; child = child.getNextSibling()) {
      if (child.getTextRange().getStartOffset() >= offset) break;
      if (child.getNode().getElementType() == type(COMMA)) index++;
    }
    return index;
  }
}
