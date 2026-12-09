/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryScanner.Kind.*;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryTypes.type;

import com.intellij.extapi.psi.ASTWrapperPsiElement;
import com.intellij.extapi.psi.PsiFileBase;
import com.intellij.lang.ASTNode;
import com.intellij.lang.ParserDefinition;
import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiParser;
import com.intellij.lexer.Lexer;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.project.Project;
import com.intellij.psi.FileViewProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.TokenType;
import com.intellij.psi.tree.IElementType;
import com.intellij.psi.tree.IFileElementType;
import com.intellij.psi.tree.TokenSet;
import org.jetbrains.annotations.NotNull;

public final class JsonQueryParserDefinition implements ParserDefinition {
  // A recoverable delimiter tree, not a second authoritative query grammar.
  private static void consume(PsiBuilder builder, int depth) {
    IElementType token = builder.getTokenType();
    IElementType close;
    IElementType group;
    if (token == type(LBRACE)) {
      close = type(RBRACE);
      group = JsonQueryTypes.OBJECT;
    } else if (token == type(LBRACKET)) {
      close = type(RBRACKET);
      group = JsonQueryTypes.ARRAY;
    } else if (token == type(LPAREN)) {
      close = type(RPAREN);
      group = JsonQueryTypes.GROUP;
    } else {
      builder.advanceLexer();
      return;
    }
    if (depth >= 128) {
      builder.advanceLexer();
      return;
    }
    PsiBuilder.Marker marker = builder.mark();
    builder.advanceLexer();
    while (!builder.eof() && builder.getTokenType() != close) consume(builder, depth + 1);
    if (builder.getTokenType() == close) builder.advanceLexer();
    marker.done(group);
  }

  @Override
  public @NotNull Lexer createLexer(Project project) {
    return new JsonQueryLexer();
  }

  @Override
  public @NotNull PsiParser createParser(Project project) {
    return (root, builder) -> {
      PsiBuilder.Marker file = builder.mark();
      while (!builder.eof()) consume(builder, 0);
      file.done(root);
      return builder.getTreeBuilt();
    };
  }

  @Override
  public @NotNull IFileElementType getFileNodeType() {
    return JsonQueryTypes.FILE;
  }

  @Override
  public @NotNull TokenSet getWhitespaceTokens() {
    return TokenSet.create(TokenType.WHITE_SPACE);
  }

  @Override
  public @NotNull TokenSet getCommentTokens() {
    return TokenSet.EMPTY;
  }

  @Override
  public @NotNull TokenSet getStringLiteralElements() {
    return TokenSet.create(type(STRING));
  }

  @Override
  public @NotNull PsiElement createElement(ASTNode node) {
    return new ASTWrapperPsiElement(node);
  }

  @Override
  public @NotNull PsiFile createFile(@NotNull FileViewProvider provider) {
    return new PsiFileBase(provider, JsonQueryLanguage.INSTANCE) {
      @Override
      public @NotNull FileType getFileType() {
        return JsonQueryFileType.INSTANCE;
      }
    };
  }
}
