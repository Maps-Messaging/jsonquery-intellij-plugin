/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.openapi.fileTypes.LanguageFileType;
import javax.swing.Icon;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JsonQueryFileType extends LanguageFileType {
  public static final JsonQueryFileType INSTANCE = new JsonQueryFileType();

  private JsonQueryFileType() {
    super(JsonQueryLanguage.INSTANCE);
  }

  @Override
  public @NotNull String getName() {
    return "JsonQuery";
  }

  @Override
  public @NotNull String getDescription() {
    return "JsonQuery expression";
  }

  @Override
  public @NotNull String getDefaultExtension() {
    return "jqry";
  }

  @Override
  public @Nullable Icon getIcon() {
    return null;
  }
}
