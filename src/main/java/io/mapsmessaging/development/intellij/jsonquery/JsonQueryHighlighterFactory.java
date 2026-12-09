/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryScanner.Kind.*;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryTypes.type;

import com.intellij.lexer.Lexer;
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors;
import com.intellij.openapi.editor.HighlighterColors;
import com.intellij.openapi.editor.colors.TextAttributesKey;
import com.intellij.openapi.fileTypes.SyntaxHighlighter;
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase;
import com.intellij.openapi.fileTypes.SyntaxHighlighterFactory;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.tree.IElementType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JsonQueryHighlighterFactory extends SyntaxHighlighterFactory {
  @Override
  public @NotNull SyntaxHighlighter getSyntaxHighlighter(
      @Nullable Project project, @Nullable VirtualFile file) {
    return new SyntaxHighlighterBase() {
      @Override
      public @NotNull Lexer getHighlightingLexer() {
        return new JsonQueryLexer();
      }

      @Override
      public TextAttributesKey @NotNull [] getTokenHighlights(IElementType token) {
        if (token == type(IDENTIFIER)) return pack(DefaultLanguageHighlighterColors.FUNCTION_CALL);
        if (token == type(PROPERTY)) return pack(DefaultLanguageHighlighterColors.INSTANCE_FIELD);
        if (token == type(KEYWORD)) return pack(DefaultLanguageHighlighterColors.KEYWORD);
        if (token == type(STRING)) return pack(DefaultLanguageHighlighterColors.STRING);
        if (token == type(NUMBER)) return pack(DefaultLanguageHighlighterColors.NUMBER);
        if (token == type(OPERATOR) || token == type(PIPE))
          return pack(DefaultLanguageHighlighterColors.OPERATION_SIGN);
        if (token == type(LPAREN) || token == type(RPAREN))
          return pack(DefaultLanguageHighlighterColors.PARENTHESES);
        if (token == type(LBRACKET) || token == type(RBRACKET))
          return pack(DefaultLanguageHighlighterColors.BRACKETS);
        if (token == type(LBRACE) || token == type(RBRACE))
          return pack(DefaultLanguageHighlighterColors.BRACES);
        if (token == type(BAD)) return pack(HighlighterColors.BAD_CHARACTER);
        return TextAttributesKey.EMPTY_ARRAY;
      }
    };
  }
}
