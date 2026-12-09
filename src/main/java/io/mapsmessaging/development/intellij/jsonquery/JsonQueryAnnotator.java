/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.lang.annotation.AnnotationBuilder;
import com.intellij.lang.annotation.AnnotationHolder;
import com.intellij.lang.annotation.ExternalAnnotator;
import com.intellij.lang.annotation.HighlightSeverity;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiFile;
import io.mapsmessaging.jsonquery.JsonQueryCompileException;
import io.mapsmessaging.jsonquery.parser.JsonQueryParseException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JsonQueryAnnotator extends ExternalAnnotator<String, JsonQueryAnnotator.Diagnostic> {
  private static Diagnostic parseDiagnostic(String source, JsonQueryParseException exception) {
    int position = exception.getPosition();
    if (position < 0) return new Diagnostic(source, exception.getMessage(), -1, -1);
    if (position >= source.length()) {
      return new Diagnostic(source, exception.getMessage(), source.length(), source.length());
    }
    int start = 0;
    while (start < source.length()) {
      JsonQueryScanner.Token token = JsonQueryScanner.scan(source, start, source.length());
      if (position < token.end()) {
        if (token.kind() == JsonQueryScanner.Kind.SPACE) {
          return new Diagnostic(source, exception.getMessage(), position, position + 1);
        }
        return new Diagnostic(source, exception.getMessage(), start, token.end());
      }
      start = token.end();
    }
    return new Diagnostic(source, exception.getMessage(), position, position + 1);
  }

  @Override public @Nullable String collectInformation(@NotNull PsiFile file) { return file.getText(); }
  @Override public @Nullable Diagnostic doAnnotate(String source) {
    if (source == null || source.isBlank()) return null;
    try {
      JsonQueryRuntime.compiler().compileWithDiagnostics(source);
      return null;
    } catch (JsonQueryCompileException exception) {
      return new Diagnostic(source, exception.getMessage(), exception.getStartOffset(), exception.getEndOffset());
    } catch (JsonQueryParseException exception) {
      return parseDiagnostic(source, exception);
    } catch (IllegalArgumentException exception) {
      return new Diagnostic(source, exception.getMessage(), -1, -1);
    }
  }

  @Override public void apply(@NotNull PsiFile file, Diagnostic diagnostic, @NotNull AnnotationHolder holder) {
    if (diagnostic == null || !file.getText().equals(diagnostic.source())) return;
    int length = file.getTextLength();
    if (length == 0) return;
    String message = diagnostic.message() == null ? "Invalid JsonQuery expression" : diagnostic.message();
    if (diagnostic.start() < 0 || diagnostic.end() < diagnostic.start() || diagnostic.end() > length) {
      holder.newAnnotation(HighlightSeverity.ERROR, message).fileLevel().create();
    } else if (diagnostic.start() == length) {
      holder.newAnnotation(HighlightSeverity.ERROR, message).range(new TextRange(length, length)).afterEndOfLine().create();
    } else {
      TextRange range = new TextRange(diagnostic.start(), diagnostic.end());
      AnnotationBuilder annotation = holder.newAnnotation(HighlightSeverity.ERROR, message).range(range);
      String name = diagnostic.source().substring(diagnostic.start(), diagnostic.end());
      if (message.equals("Unknown function \"" + name + "\"")) {
        String replacement = JsonQuerySpelling.suggest(name, JsonQueryRuntime.names());
        if (replacement != null) {
          annotation = annotation.withFix(new JsonQueryReplaceFunctionFix(range, name, replacement));
        }
      }
      annotation.create();
    }
  }

  record Diagnostic(String source, String message, int start, int end) {}
}
