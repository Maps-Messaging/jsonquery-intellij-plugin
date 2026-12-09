/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import com.intellij.codeInsight.hints.InlayInfo;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.util.TextRange;
import com.intellij.psi.PsiElement;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import java.util.List;
import java.util.Set;

public final class JsonQueryPluginFeaturesTest extends BasePlatformTestCase {
  public void testPlaygroundExecution() {
    JsonQueryPlaygroundExecutor.Result result = JsonQueryPlaygroundExecutor.execute(
        "{\"east\":3,\"north\":4}", "{speed: sqrt(.east * .east + .north * .north)}");
    assertEquals(5, com.google.gson.JsonParser.parseString(result.json()).getAsJsonObject().get("speed").getAsInt());
    assertTrue(result.elapsedMillis() >= 0);
    try {
      JsonQueryPlaygroundExecutor.execute("{}", "sqrtt(.x)");
      fail("Expected a compilation error");
    } catch (IllegalArgumentException expected) {
      assertTrue(expected.getMessage().contains("sqrtt"));
    }
  }

  public void testSpelling() {
    assertEquals("sqrt", JsonQuerySpelling.suggest("sqrtt", JsonQueryRuntime.names()));
    assertEquals("atan2", JsonQuerySpelling.suggest("atna2", JsonQueryRuntime.names()));
    assertNull(JsonQuerySpelling.suggest("sqrt", JsonQueryRuntime.names()));
    assertNull(JsonQuerySpelling.suggest("zzz", JsonQueryRuntime.names()));
    assertNull(JsonQuerySpelling.suggest("cot", Set.of("cat", "cut")));
  }

  public void testQuickFixReplacesOnlyOffendingOccurrence() {
    String source = "{sqrtt: 1, result: sqrtt(.x)}";
    myFixture.configureByText(JsonQueryFileType.INSTANCE, source);
    int start = source.lastIndexOf("sqrtt");
    JsonQueryReplaceFunctionFix fix = new JsonQueryReplaceFunctionFix(new TextRange(start, start + 5), "sqrtt", "sqrt");
    assertTrue(fix.isAvailable(getProject(), myFixture.getEditor(), myFixture.getFile()));
    WriteCommandAction.runWriteCommandAction(getProject(), () -> fix.invoke(getProject(), myFixture.getEditor(), myFixture.getFile()));
    assertEquals("{sqrtt: 1, result: sqrt(.x)}", myFixture.getFile().getText());
    assertFalse(fix.isAvailable(getProject(), myFixture.getEditor(), myFixture.getFile()));
  }

  public void testParameterNamesAndAmbiguousOverloads() {
    assertEquals(List.of("y", "x"), JsonQueryInlayHints.parameterNames(List.of(List.of("y: number", "x: number")), 2));
    assertNull(JsonQueryInlayHints.parameterNames(List.of(List.of("a: number"), List.of("b: string")), 1));
    assertEquals(List.of("values", "values"), JsonQueryInlayHints.parameterNames(List.of(List.of("values...: expression")), 2));
  }

  public void testInlaysForNestedCall() {
    myFixture.configureByText(JsonQueryFileType.INSTANCE, "atan2(sqrt(.x), .north)");
    PsiElement group = myFixture.getFile().findElementAt(5).getParent();
    assertEquals(JsonQueryTypes.GROUP, group.getNode().getElementType());
    List<InlayInfo> hints = new JsonQueryInlayHints().getParameterHints(group);
    assertEquals(2, hints.size());
    assertEquals("y", hints.get(0).getText());
    assertEquals("x", hints.get(1).getText());
    assertEquals(6, hints.get(0).getOffset());
    assertEquals(16, hints.get(1).getOffset());
  }

  public void testSampleAndSchemaFields() {
    JsonQueryPropertyContext context = new JsonQueryPropertyContext();
    context.setInput("{\"position\":{\"latitude\":1},\"items\":[{\"id\":1},{\"name\":\"a\"}]}", """
        {"properties":{"position":{"$ref":"#/$defs/position"}},
         "$defs":{"position":{"properties":{"longitude":{"type":"number"}}}}}
        """);
    assertEquals(Set.of("items", "position"), context.fields(List.of()));
    assertEquals(Set.of("latitude", "longitude"), context.fields(List.of("position")));
    assertEquals(Set.of("id", "name"), context.fields(List.of("items")));
    assertEquals(Set.of("name"), context.fields(List.of("items", "1")));
  }

  public void testCompletionUsesRootContext() {
    assertEquals(new JsonQueryPropertyPath.Path(List.of("position"), "lat"),
        JsonQueryPropertyPath.pathAt("sqrt(.position.lat", 18));
    assertNull(JsonQueryPropertyPath.pathAt("\".position.lat", 14));
    assertNull(JsonQueryPropertyPath.pathAt("map(.data) | .foo", 17));
    assertNull(JsonQueryPropertyPath.pathAt("1.23", 4));
    JsonQueryPropertyContext context = getProject().getService(JsonQueryPropertyContext.class);
    context.setInput("{\"position\":{\"latitude\":1,\"longitude\":2}}", "");
    myFixture.configureByText(JsonQueryFileType.INSTANCE, ".position.l<caret>");
    myFixture.completeBasic();
    assertContainsElements(myFixture.getLookupElementStrings(), "latitude", "longitude");
  }
}
