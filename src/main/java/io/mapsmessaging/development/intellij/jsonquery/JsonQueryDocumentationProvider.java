/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.lang.documentation.AbstractDocumentationProvider;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import io.mapsmessaging.jsonquery.functions.FunctionDocumentation;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Native Quick Documentation and hover information for JsonQuery function calls. */
public final class JsonQueryDocumentationProvider extends AbstractDocumentationProvider {

  static @Nullable String documentationHtml(String name) {
    FunctionDocumentation documentation = JsonQueryRuntime.documentation(name);
    if (documentation == null) return null;
    StringBuilder html = new StringBuilder("<div class='definition'><pre>");
    for (List<String> parameters : documentation.signatures()) {
      html.append(escape(documentation.signature(name, parameters))).append("\n");
    }
    html.append("</pre></div><div class='content'><p>")
        .append(escape(documentation.category()))
        .append("</p><p>")
        .append(escape(documentation.description()))
        .append("</p>");
    if (!documentation.example().isEmpty()) {
      html.append("<p><b>Example</b></p><pre>")
          .append(escape(documentation.example()))
          .append("</pre>");
    }
    return html.append("</div>").toString();
  }

  private static String escape(String value) {
    return StringUtil.escapeXmlEntities(value);
  }

  @Override
  public @Nullable PsiElement getCustomDocumentationElement(
      @NotNull Editor editor,
      @NotNull PsiFile file,
      @Nullable PsiElement context,
      int targetOffset) {
    return JsonQueryFunctionCall.atOffset(file, targetOffset);
  }

  @Override
  public @Nullable String generateDoc(PsiElement element, @Nullable PsiElement originalElement) {
    PsiElement name = JsonQueryFunctionCall.nameElement(element);
    if (name == null) name = JsonQueryFunctionCall.nameElement(originalElement);
    return name == null ? null : documentationHtml(name.getText());
  }

  @Override
  public @Nullable String generateHoverDoc(
      PsiElement element, @Nullable PsiElement originalElement) {
    return generateDoc(element, originalElement);
  }

  @Override
  public @Nullable String getQuickNavigateInfo(PsiElement element, PsiElement originalElement) {
    return generateDoc(element, originalElement);
  }
}
