/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.codeStyle.CodeStyleManager;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import io.mapsmessaging.jsonquery.JsonQueryParser;

public final class JsonQueryEditorTest extends BasePlatformTestCase {
  public void testFunctionRegistry() {
    assertTrue(JsonQueryRuntime.names().contains("geohash"));
    assertTrue(JsonQueryRuntime.names().contains("sqrt"));
    assertTrue(JsonQueryRuntime.names().contains("filter"));
  }

  public void testCompletion() {
    myFixture.configureByText(JsonQueryFileType.INSTANCE, "geo<caret>");
    myFixture.completeBasic();
    if (myFixture.getLookupElementStrings() == null) {
      assertTrue(myFixture.getFile().getText().startsWith("geohash"));
    } else {
      assertContainsElements(myFixture.getLookupElementStrings(), "geohash");
    }
  }

  public void testValidation() {
    JsonQueryAnnotator annotator = new JsonQueryAnnotator();
    assertNull(annotator.doAnnotate("geohash(.latitude,.longitude,8)"));
    assertNotNull(annotator.doAnnotate("geohash(.latitude)"));
    assertNotNull(annotator.doAnnotate("unknownFunction()"));
    assertNotNull(annotator.doAnnotate("sqrt("));
  }

  public void testFormattingPreservesMeaning() {
    String[] queries = {
        "{heading:atan2(.east,.north),speed:sqrt(.x*.x+.y*.y),hash:geohash(.latitude,.longitude,8)}",
        "filter(.age>=21)|sort(.age,\"desc\")|pick(\"name\",\"age\")",
        "{n:-1,d:1-2,e:1e-3,field:.0.1,s:\"a  b\",b:1+(-2)}",
        "{a:{b:.value},c:[1,2,-3],empty:{}}",
        "(.a and .b) or (.c not in [1,2])"
    };
    for (String query : queries) {
      myFixture.configureByText(JsonQueryFileType.INSTANCE, query);
      String formatted = reformat();
      assertEquals(query, JsonQueryParser.parse(query), JsonQueryParser.parse(formatted));
      assertEquals(formatted, reformat());
    }
  }

  public void testObjectFormattingActuallyChangesLayout() {
    myFixture.configureByText(JsonQueryFileType.INSTANCE, "{a:1,b:2}");
    String formatted = reformat();
    assertTrue(formatted.contains("a: 1"));
    assertTrue(formatted.contains("\n"));
    assertTrue(formatted.contains("b: 2"));
  }

  private String reformat() {
    WriteCommandAction.runWriteCommandAction(getProject(), () -> {
      CodeStyleManager.getInstance(getProject()).reformat(myFixture.getFile());
      PsiDocumentManager.getInstance(getProject()).doPostponedOperationsAndUnblockDocument(myFixture.getEditor().getDocument());
      PsiDocumentManager.getInstance(getProject()).commitAllDocuments();
    });
    return myFixture.getFile().getText();
  }
}
