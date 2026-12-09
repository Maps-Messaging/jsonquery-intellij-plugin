/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiElement;
import java.util.List;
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

  public void testPreciseUnknownFunctionDiagnostic() {
    String source = "{heading: atan2(.east, .north), speed: sqrtt(.x * .x + .y * .y)}";
    JsonQueryAnnotator.Diagnostic diagnostic = new JsonQueryAnnotator().doAnnotate(source);
    assertNotNull(diagnostic);
    assertEquals(source.indexOf("sqrtt"), diagnostic.start());
    assertEquals("sqrtt", source.substring(diagnostic.start(), diagnostic.end()));
  }

  public void testRepeatedFunctionDiagnosticAndMissingClosingBracket() {
    JsonQueryAnnotator annotator = new JsonQueryAnnotator();
    String source = "{a: sqrt(4), b: sqrt()}";
    JsonQueryAnnotator.Diagnostic diagnostic = annotator.doAnnotate(source);
    assertNotNull(diagnostic);
    assertEquals(source.lastIndexOf("sqrt"), diagnostic.start());
    assertEquals("sqrt", source.substring(diagnostic.start(), diagnostic.end()));
    diagnostic = annotator.doAnnotate("sqrt(4");
    assertNotNull(diagnostic);
    assertEquals(6, diagnostic.start());
    assertEquals(6, diagnostic.end());
  }

  public void testDocumentationTargetsOnlyFunctionName() {
    myFixture.configureByText(JsonQueryFileType.INSTANCE, "{sqrt: 1, speed: sq<caret>rt(.x)}");
    PsiElement name = JsonQueryFunctionCall.atOffset(myFixture.getFile(), myFixture.getCaretOffset());
    assertNotNull(name);
    String html = new JsonQueryDocumentationProvider().generateDoc(name, name);
    assertNotNull(html);
    assertTrue(html.contains("sqrt(value: number)"));
    assertTrue(html.contains("square root"));
    assertNull(JsonQueryFunctionCall.atOffset(myFixture.getFile(), 2));
    assertNull(JsonQueryDocumentationProvider.documentationHtml("sqrtt"));
  }

  public void testParameterInfoNestedExpressions() {
    myFixture.configureByText(JsonQueryFileType.INSTANCE, "atan2(sqrt(.x), <caret>.north)");
    PsiElement group = JsonQueryFunctionCall.argumentGroup(myFixture.getFile(), myFixture.getCaretOffset());
    assertNotNull(group);
    assertEquals("atan2", JsonQueryFunctionCall.nameForGroup(group).getText());
    assertEquals(1, JsonQueryFunctionCall.parameterIndex(group, myFixture.getCaretOffset()));
    JsonQueryParameterInfoHandler.Signature signature = new JsonQueryParameterInfoHandler.Signature(
        "atan2", List.of("y: number", "x: number"), "number");
    int start = signature.parameterStart(1);
    assertEquals("x: number", signature.text().substring(start, start + "x: number".length()));
  }

  public void testParameterInfoInsideNestedFunction() {
    myFixture.configureByText(JsonQueryFileType.INSTANCE, "atan2(sqrt(<caret>.x), .north)");
    PsiElement group = JsonQueryFunctionCall.argumentGroup(myFixture.getFile(), myFixture.getCaretOffset());
    assertNotNull(group);
    assertEquals("sqrt", JsonQueryFunctionCall.nameForGroup(group).getText());
    assertEquals(0, JsonQueryFunctionCall.parameterIndex(group, myFixture.getCaretOffset()));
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
