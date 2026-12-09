/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.ExternalAnnotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiFile;
import io.mapsmessaging.jsonquery.parser.JsonQueryParseException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JsonQueryAnnotator extends ExternalAnnotator<String, JsonQueryAnnotator.Diagnostic> {
  record Diagnostic(String source, String message, int offset) {}
  @Override public @Nullable String collectInformation(@NotNull PsiFile file) { return file.getText(); }
  @Override public @Nullable Diagnostic doAnnotate(String source) {
    if (source == null || source.isBlank()) return null;
    try {
      JsonQueryRuntime.compiler().compile(source);
      return null;
    } catch (JsonQueryParseException exception) {
      return new Diagnostic(source, exception.getMessage(), exception.getPosition());
    } catch (IllegalArgumentException exception) {
      return new Diagnostic(source, exception.getMessage(), -1);
    }
  }
  @Override public void apply(@NotNull PsiFile file, Diagnostic diagnostic, @NotNull AnnotationHolder holder) {
    if (diagnostic == null || !file.getText().equals(diagnostic.source())) return;
    int length = file.getTextLength();
    if (length == 0) return;
    int start = diagnostic.offset() < 0 ? 0 : Math.min(diagnostic.offset(), length - 1);
    int end = diagnostic.offset() < 0 ? length : start + 1;
    holder.newAnnotation(HighlightSeverity.ERROR, diagnostic.message() == null ? "Invalid JsonQuery expression" : diagnostic.message())
        .range(new TextRange(start, end)).create();
  }
}
