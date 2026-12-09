/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.lang.injection.MultiHostInjector;
import com.intellij.lang.injection.MultiHostRegistrar;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.yaml.psi.YAMLKeyValue;
import org.jetbrains.yaml.psi.YAMLMapping;
import org.jetbrains.yaml.psi.YAMLScalar;

/** Inject only inline JsonQuery projections in digital twin configuration. */
public final class JsonQueryYamlInjector implements MultiHostInjector {
  @Override
  public void getLanguagesToInject(@NotNull MultiHostRegistrar registrar, @NotNull PsiElement context) {
    if (!(context instanceof YAMLScalar scalar) || !scalar.isValidHost() || !isProjectionQuery(scalar)) return;
    TextRange range = scalar.createLiteralTextEscaper().getRelevantTextRange();
    if (range.isEmpty()) return;
    registrar.startInjecting(JsonQueryLanguage.INSTANCE).addPlace(null, null, scalar, range).doneInjecting();
  }

  @Override
  public @NotNull List<? extends Class<? extends PsiElement>> elementsToInjectIn() {
    return List.of(YAMLScalar.class);
  }

  static boolean isProjectionQuery(YAMLScalar scalar) {
    if (!(scalar.getParent() instanceof YAMLKeyValue query) || query.getValue() != scalar
        || !"query".equals(query.getKeyText())) return false;
    YAMLMapping mapping = query.getParentMapping();
    if (mapping == null || !(mapping.getParent() instanceof YAMLKeyValue projection)
        || !"projection".equals(projection.getKeyText())) return false;
    YAMLKeyValue type = mapping.getKeyValueByKey("type");
    if (type == null || !(type.getValue() instanceof YAMLScalar value)
        || !"jsonquery".equals(value.getTextValue())) return false;
    for (PsiElement ancestor = projection.getParent(); ancestor != null; ancestor = ancestor.getParent()) {
      if (ancestor instanceof YAMLKeyValue key && "DigitalTwinManager".equals(key.getKeyText())) return true;
    }
    return false;
  }
}
