/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileTypes.FileType;
import com.intellij.openapi.fileTypes.FileTypeManager;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.EditorTextField;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import org.jetbrains.annotations.NotNull;

public final class JsonQueryPlaygroundFactory implements ToolWindowFactory, DumbAware {
  @Override
  public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
    Playground panel = new Playground(project);
    Content content = ContentFactory.getInstance().createContent(panel, "Playground", false);
    content.setDisposer(panel);
    toolWindow.getContentManager().addContent(content);
  }

  private static final class Playground extends JPanel implements Disposable {
    private final Project project;
    private final EditorTextField input;
    private final EditorTextField schema;
    private final EditorTextField query;
    private final EditorTextField output;
    private final JButton run = new JButton("Run query");
    private final JButton useContext = new JButton("Use input/schema for completion");
    private final JLabel status = new JLabel("Ready");
    private boolean disposed;

    Playground(Project project) {
      super(new BorderLayout(4, 4));
      this.project = project;
      FileType json = FileTypeManager.getInstance().getFileTypeByExtension("json");
      input = editor(project, json, "{\n  \"east\": 3,\n  \"north\": 4\n}", false);
      schema = editor(project, json, "", false);
      query = editor(project, JsonQueryFileType.INSTANCE,
          "{\n  heading: atan2(.east, .north),\n  speed: sqrt(.east * .east + .north * .north)\n}", false);
      output = editor(project, json, "", true);
      JTabbedPane tabs = new JTabbedPane();
      tabs.addTab("Sample JSON", input);
      tabs.addTab("Input JSON Schema (optional)", schema);
      JSplitPane left = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tabs, titled("JsonQuery", query));
      left.setResizeWeight(0.5);
      JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, titled("Result", output));
      split.setResizeWeight(0.5);
      add(split, BorderLayout.CENTER);
      JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
      actions.add(run);
      actions.add(useContext);
      actions.add(status);
      add(actions, BorderLayout.NORTH);
      run.addActionListener(event -> execute(true));
      useContext.addActionListener(event -> execute(false));
    }

    private void execute(boolean evaluate) {
      String inputText = input.getText();
      String schemaText = schema.getText();
      String queryText = query.getText();
      JsonQueryPropertyContext context = project.getService(JsonQueryPropertyContext.class);
      run.setEnabled(false);
      useContext.setEnabled(false);
      status.setText(evaluate ? "Running…" : "Updating completion context…");
      if (evaluate) output.setText("");
      ApplicationManager.getApplication().executeOnPooledThread(() -> {
        String resultText = null;
        String message;
        try {
          context.setInput(inputText, schemaText);
          if (evaluate) {
            JsonQueryPlaygroundExecutor.Result result = JsonQueryPlaygroundExecutor.execute(inputText, queryText);
            resultText = result.json();
            message = String.format(Locale.ROOT, "Completed in %.3f ms (compile + execute)", result.elapsedMillis());
          } else {
            message = "Completion context updated";
          }
        } catch (RuntimeException exception) {
          message = "Error: " + (exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
        }
        String finalResult = resultText;
        String finalMessage = message;
        ApplicationManager.getApplication().invokeLater(() -> {
          if (disposed || project.isDisposed()) return;
          if (evaluate && finalResult != null) output.setText(finalResult);
          status.setText(finalMessage);
          run.setEnabled(true);
          useContext.setEnabled(true);
        });
      });
    }

    @Override
    public void dispose() {
      disposed = true;
    }

    private static EditorTextField editor(Project project, FileType fileType, String text, boolean readOnly) {
      EditorTextField editor = new EditorTextField(text, project, fileType);
      editor.setOneLineMode(false);
      editor.setViewer(readOnly);
      editor.setPreferredSize(new Dimension(300, 150));
      return editor;
    }

    private static JPanel titled(String title, EditorTextField editor) {
      JPanel panel = new JPanel(new BorderLayout());
      panel.add(new JLabel(title), BorderLayout.NORTH);
      panel.add(editor, BorderLayout.CENTER);
      return panel;
    }
  }
}
