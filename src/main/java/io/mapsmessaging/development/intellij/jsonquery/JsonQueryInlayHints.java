/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.codeInsight.hints.HintInfo;
import com.intellij.codeInsight.hints.InlayInfo;
import com.intellij.codeInsight.hints.InlayParameterHintsProvider;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.tree.IElementType;
import io.mapsmessaging.jsonquery.functions.FunctionDocumentation;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryScanner.Kind.*;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryTypes.type;

public final class JsonQueryInlayHints implements InlayParameterHintsProvider {
  @Override
  public @NotNull List<InlayInfo> getParameterHints(@NotNull PsiElement element) {
    Call call = call(element);
    if (call == null) return List.of();
    List<InlayInfo> hints = new ArrayList<>();
    for (int i = 0; i < call.arguments().size(); i++) {
      String name = call.names().get(i);
      hints.add(new InlayInfo(name, call.arguments().get(i).getTextOffset()));
    }
    return hints;
  }

  @Override
  public @Nullable HintInfo getHintInfo(@NotNull PsiElement element) {
    Call call = call(element);
    return call == null ? null : new HintInfo.MethodInfo("jsonquery." + call.name(), call.names());
  }

  @Override
  public @NotNull Set<String> getDefaultBlackList() {
    return Set.of();
  }

  private static Call call(PsiElement group) {
    if (group.getNode() == null || group.getNode().getElementType() != JsonQueryTypes.GROUP) return null;
    PsiElement name = JsonQueryFunctionCall.nameForGroup(group);
    if (name == null) return null;
    FunctionDocumentation documentation = JsonQueryRuntime.documentation(name.getText());
    if (documentation == null) return null;
    List<PsiElement> arguments = argumentStarts(group);
    if (arguments == null || arguments.isEmpty()) return null;
    List<String> names = parameterNames(documentation.signatures(), arguments.size());
    return names == null ? null : new Call(name.getText(), arguments, names);
  }

  // Only direct commas separate arguments; nested groups are already PSI children.
  private static List<PsiElement> argumentStarts(PsiElement group) {
    List<PsiElement> arguments = new ArrayList<>();
    boolean expecting = true;
    boolean closed = false;
    for (PsiElement child = group.getFirstChild(); child != null; child = child.getNextSibling()) {
      IElementType token = child.getNode().getElementType();
      if (child instanceof PsiWhiteSpace || token == type(LPAREN)) continue;
      if (token == type(RPAREN)) {
        closed = true;
        break;
      }
      if (token == type(COMMA)) {
        if (expecting) return null;
        expecting = true;
      } else if (expecting) {
        arguments.add(child);
        expecting = false;
      }
    }
    return !closed || expecting && !arguments.isEmpty() ? null : arguments;
  }

  static List<String> parameterNames(List<List<String>> signatures, int count) {
    List<String> selected = null;
    for (List<String> signature : signatures) {
      boolean varargs = !signature.isEmpty() && signature.getLast().contains("...:");
      if (varargs ? count < signature.size() - 1 : count != signature.size()) continue;
      List<String> names = new ArrayList<>();
      for (int i = 0; i < count; i++) {
        String parameter = signature.get(Math.min(i, signature.size() - 1));
        String name = parameter.split(":", 2)[0].replace("...", "").trim();
        if (name.isEmpty()) return null;
        names.add(name);
      }
      if (selected != null && !selected.equals(names)) return null;
      selected = List.copyOf(names);
    }
    return selected;
  }

  private record Call(String name, List<PsiElement> arguments, List<String> names) {}
}
