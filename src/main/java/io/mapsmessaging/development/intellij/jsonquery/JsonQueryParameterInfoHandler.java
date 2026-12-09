/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.lang.parameterInfo.CreateParameterInfoContext;
import com.intellij.lang.parameterInfo.ParameterInfoHandler;
import com.intellij.lang.parameterInfo.ParameterInfoUIContext;
import com.intellij.lang.parameterInfo.UpdateParameterInfoContext;
import com.intellij.psi.PsiElement;
import io.mapsmessaging.jsonquery.functions.FunctionDocumentation;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JsonQueryParameterInfoHandler implements ParameterInfoHandler<PsiElement, JsonQueryParameterInfoHandler.Signature> {

  record Signature(String name, List<String> parameters, String returnType) {
    String text() {
      return name + "(" + String.join(", ", parameters) + ") : " + returnType;
    }

    int highlightedIndex(int index) {
      if (index >= 0 && index < parameters.size()) return index;
      if (index >= parameters.size() && !parameters.isEmpty() && parameters.get(parameters.size() - 1).contains("...:")) {
        return parameters.size() - 1;
      }
      return -1;
    }

    int parameterStart(int index) {
      int start = name.length() + 1;
      for (int i = 0; i < index; i++) start += parameters.get(i).length() + 2;
      return start;
    }
  }

  @Override
  public @Nullable PsiElement findElementForParameterInfo(@NotNull CreateParameterInfoContext context) {
    PsiElement group = JsonQueryFunctionCall.argumentGroup(context.getFile(), context.getOffset());
    if (group == null) return null;
    PsiElement name = JsonQueryFunctionCall.nameForGroup(group);
    if (name == null) return null;
    FunctionDocumentation documentation = JsonQueryRuntime.documentation(name.getText());
    if (documentation == null || documentation.signatures().isEmpty()) return null;
    Signature[] signatures = documentation.signatures().stream()
        .map(parameters -> new Signature(name.getText(), parameters, documentation.returnType()))
        .toArray(Signature[]::new);
    context.setItemsToShow(signatures);
    return group;
  }

  @Override
  public void showParameterInfo(@NotNull PsiElement group, @NotNull CreateParameterInfoContext context) {
    context.showHint(group, group.getTextOffset(), this);
  }

  @Override
  public @Nullable PsiElement findElementForUpdatingParameterInfo(@NotNull UpdateParameterInfoContext context) {
    PsiElement group = JsonQueryFunctionCall.argumentGroup(context.getFile(), context.getOffset());
    return group != null && group.getTextOffset() == context.getParameterListStart() ? group : null;
  }

  @Override
  public void updateParameterInfo(@NotNull PsiElement group, @NotNull UpdateParameterInfoContext context) {
    context.setParameterOwner(group);
    context.setCurrentParameter(JsonQueryFunctionCall.parameterIndex(group, context.getOffset()));
  }

  @Override
  public void updateUI(Signature signature, @NotNull ParameterInfoUIContext context) {
    int index = signature.highlightedIndex(context.getCurrentParameterIndex());
    int start = index < 0 ? -1 : signature.parameterStart(index);
    int end = index < 0 ? -1 : start + signature.parameters().get(index).length();
    context.setupUIComponentPresentation(signature.text(), start, end, !context.isUIComponentEnabled(),
        false, false, context.getDefaultParameterColor());
  }

  @Override
  public @NotNull String getParameterCloseChars() {
    return ",)";
  }

  @Override
  public boolean tracksParameterIndex() {
    return true;
  }
}
