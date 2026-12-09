/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.intellij.openapi.application.Application;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.WriteAction;
import com.intellij.openapi.progress.ProcessCanceledException;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiFileFactory;
import com.intellij.psi.codeStyle.CodeStyleManager;
import io.mapsmessaging.jsonquery.JsonQueryParser;
import java.util.concurrent.atomic.AtomicReference;

/** Uses the registered IntelliJ formatter on a nonphysical PSI file. */
final class JsonQueryAiFormatter {
  private JsonQueryAiFormatter() {}

  static JsonObject format(String query, Project project) {
    try {
      JsonQueryAiTools.checkQuery(query);
      JsonElement original = JsonQueryParser.parse(query);
      AtomicReference<String> formatted = new AtomicReference<>();
      Runnable action = () -> {
        Project context = project == null ? ProjectManager.getInstance().getDefaultProject() : project;
        formatted.set(WriteAction.compute(() -> {
          PsiFile file = PsiFileFactory.getInstance(context).createFileFromText(
              "query.jqry", JsonQueryFileType.INSTANCE, query);
          return CodeStyleManager.getInstance(context).reformat(file).getText();
        }));
      };
      Application application = ApplicationManager.getApplication();
      if (application.isDispatchThread()) action.run();
      else {
        if (application.isReadAccessAllowed()) return JsonQueryAiTools.failure("format", "Cannot format while holding a read lock");
        application.invokeAndWait(action);
      }
      String resultText = formatted.get();
      if (!original.equals(JsonQueryParser.parse(resultText))) {
        return JsonQueryAiTools.failure("format", "Formatting would change the parsed expression");
      }
      JsonObject result = JsonQueryAiTools.success();
      result.addProperty("query", resultText);
      return result;
    } catch (ProcessCanceledException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      return JsonQueryAiTools.failure("format", exception);
    }
  }
}
