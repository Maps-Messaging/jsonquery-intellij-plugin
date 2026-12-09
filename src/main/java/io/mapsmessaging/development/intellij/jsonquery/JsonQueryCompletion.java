/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.codeInsight.completion.*;
import com.intellij.codeInsight.lookup.LookupElementBuilder;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.psi.tree.IElementType;
import com.intellij.util.ProcessingContext;
import org.jetbrains.annotations.NotNull;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryScanner.Kind.*;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryTypes.type;

public final class JsonQueryCompletion extends CompletionContributor {
  public JsonQueryCompletion() {
    extend(CompletionType.BASIC, PlatformPatterns.psiElement().withLanguage(JsonQueryLanguage.INSTANCE),
        new CompletionProvider<CompletionParameters>() {
          @Override protected void addCompletions(@NotNull CompletionParameters parameters,
              @NotNull ProcessingContext context, @NotNull CompletionResultSet result) {
            IElementType token = parameters.getPosition().getNode().getElementType();
            if (token == type(PROPERTY) || token == type(STRING)) return;
            for (String name : JsonQueryRuntime.names()) {
              if (name.matches("[A-Za-z_$][A-Za-z0-9_$]*")) {
                result.addElement(LookupElementBuilder.create(name).withTypeText("JsonQuery function"));
              }
            }
          }
        });
  }
}
