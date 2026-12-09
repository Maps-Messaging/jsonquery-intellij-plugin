/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryScanner.Kind.*;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryTypes.type;

import com.intellij.codeInsight.completion.*;
import com.intellij.codeInsight.lookup.LookupElementBuilder;
import com.intellij.patterns.PlatformPatterns;
import com.intellij.psi.tree.IElementType;
import com.intellij.util.ProcessingContext;
import io.mapsmessaging.jsonquery.functions.FunctionDocumentation;
import org.jetbrains.annotations.NotNull;

public final class JsonQueryCompletion extends CompletionContributor {
  public JsonQueryCompletion() {
    extend(
        CompletionType.BASIC,
        PlatformPatterns.psiElement().withLanguage(JsonQueryLanguage.INSTANCE),
        new CompletionProvider<CompletionParameters>() {
          @Override
          protected void addCompletions(
              @NotNull CompletionParameters parameters,
              @NotNull ProcessingContext context,
              @NotNull CompletionResultSet result) {
            IElementType token = parameters.getPosition().getNode().getElementType();
            if (token == type(STRING)) return;
            JsonQueryPropertyPath.Path path = JsonQueryPropertyPath.pathAt(
                parameters.getOriginalFile().getText(), parameters.getOffset());
            if (path != null) {
              JsonQueryPropertyContext propertyContext = parameters.getOriginalFile().getProject().getService(JsonQueryPropertyContext.class);
              CompletionResultSet properties = result.withPrefixMatcher(path.prefix());
              for (String property : propertyContext.fields(path.parents())) {
                properties.addElement(LookupElementBuilder.create(property).withTypeText("Input field"));
              }
              return;
            }
            if (token == type(PROPERTY)) return;
            for (String name : JsonQueryRuntime.names()) {
              if (name.matches("[A-Za-z_$][A-Za-z0-9_$]*")) {
                FunctionDocumentation documentation = JsonQueryRuntime.documentation(name);
                LookupElementBuilder item = LookupElementBuilder.create(name);
                if (documentation == null || documentation.signatures().isEmpty()) {
                  item = item.withTypeText("JsonQuery function");
                } else {
                  String signatureParameters = String.join(", ", documentation.signatures().get(0));
                  String overloads =
                      documentation.signatures().size() > 1
                          ? " (+" + (documentation.signatures().size() - 1) + " overloads)"
                          : "";
                  item =
                      item.withTailText("(" + signatureParameters + ")" + overloads, true)
                          .withTypeText(documentation.returnType());
                }
                result.addElement(item);
              }
            }
          }
        });
  }
}
