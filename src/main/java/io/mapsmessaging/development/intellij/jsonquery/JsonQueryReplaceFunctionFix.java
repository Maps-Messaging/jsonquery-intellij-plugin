/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.codeInsight.intention.IntentionAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;

final class JsonQueryReplaceFunctionFix implements IntentionAction {
  private final TextRange range;
  private final String original;
  private final String replacement;

  JsonQueryReplaceFunctionFix(TextRange range, String original, String replacement) {
    this.range = range;
    this.original = original;
    this.replacement = replacement;
  }

  @Override
  public @NotNull String getText() {
    return "Replace '" + original + "' with '" + replacement + "'";
  }

  @Override
  public @NotNull String getFamilyName() {
    return "Correct JsonQuery function name";
  }

  @Override
  public boolean isAvailable(@NotNull Project project, Editor editor, PsiFile file) {
    if (editor == null || file == null || !file.isValid() || !file.isWritable()
        || file.getLanguage() != JsonQueryLanguage.INSTANCE || range.getEndOffset() > file.getTextLength()) return false;
    PsiElement name = JsonQueryFunctionCall.nameElement(file.findElementAt(range.getStartOffset()));
    Document document = PsiDocumentManager.getInstance(project).getDocument(file);
    return name != null && range.equals(name.getTextRange()) && original.equals(name.getText())
        && document != null && range.getEndOffset() <= document.getTextLength()
        && original.equals(document.getText(range));
  }

  @Override
  public void invoke(@NotNull Project project, Editor editor, PsiFile file) {
    if (!isAvailable(project, editor, file)) return;
    Document document = PsiDocumentManager.getInstance(project).getDocument(file);
    if (document != null) {
      document.replaceString(range.getStartOffset(), range.getEndOffset(), replacement);
      PsiDocumentManager.getInstance(project).commitDocument(document);
    }
  }

  @Override
  public boolean startInWriteAction() {
    return true;
  }
}
