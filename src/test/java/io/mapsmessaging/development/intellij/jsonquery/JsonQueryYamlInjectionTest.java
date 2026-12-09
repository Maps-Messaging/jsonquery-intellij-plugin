/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.lang.injection.InjectedLanguageManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

public final class JsonQueryYamlInjectionTest extends BasePlatformTestCase {
  public void testInlineProjectionInjection() {
    PsiFile file = myFixture.configureByText("twin.yaml", """
        DigitalTwinManager:
          configurations:
            - sources:
                - projection:
                    type: jsonquery
                    query: 'sqrt(.x)'
                    queryFile: 'other.jsonquery'
                    unrelated: 'sqrt(.x)'
        """);
    InjectedLanguageManager manager = InjectedLanguageManager.getInstance(getProject());
    int offset = file.getText().indexOf("sqrt(.x)") + 1;
    PsiElement injected = manager.findInjectedElementAt(file, offset);
    assertNotNull(injected);
    assertEquals(JsonQueryLanguage.INSTANCE, injected.getLanguage());
    assertNull(manager.findInjectedElementAt(file, file.getText().lastIndexOf("sqrt(.x)") + 1));
    assertNull(manager.findInjectedElementAt(file, file.getText().indexOf("other.jsonquery") + 1));
  }

  public void testUnrelatedQueryNotInjected() {
    PsiFile file = myFixture.configureByText("other.yaml", "projection:\n  type: jsonquery\n  query: 'sqrt(.x)'\n");
    assertNull(InjectedLanguageManager.getInstance(getProject()).findInjectedElementAt(file, file.getText().indexOf("sqrt") + 1));
  }
}
