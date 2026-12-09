/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryScanner.Kind.*;
import static io.mapsmessaging.development.intellij.jsonquery.JsonQueryTypes.type;

import com.intellij.formatting.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.TokenType;
import com.intellij.psi.formatter.common.AbstractBlock;
import com.intellij.psi.tree.IElementType;
import io.mapsmessaging.jsonquery.JsonQueryParser;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JsonQueryFormattingModelBuilder implements FormattingModelBuilder {
  private static boolean isValid(String text) {
    try {
      JsonQueryParser.parse(text);
      return true;
    } catch (RuntimeException exception) {
      return false;
    }
  }

  @Override public @NotNull FormattingModel createModel(@NotNull FormattingContext context) {
    ASTNode root = context.getContainingFile().getNode();
    boolean valid = isValid(root.getText());
    return FormattingModelProvider.createFormattingModelForPsiFile(context.getContainingFile(),
        new QueryBlock(root, null, valid), context.getCodeStyleSettings());
  }

  private static final class QueryBlock extends AbstractBlock {
    private final QueryBlock parent;
    private final boolean valid;
    QueryBlock(ASTNode node, QueryBlock parent, boolean valid) {
      super(node, null, null);
      this.parent = parent;
      this.valid = valid;
    }

    private static boolean isOpening(IElementType type) {
      return type == type(LPAREN) || type == type(LBRACKET) || type == type(LBRACE);
    }

    private static boolean isClosing(IElementType type) {
      return type == type(RPAREN) || type == type(RBRACKET) || type == type(RBRACE);
    }

    private static Spacing spaces(int count) { return Spacing.createSpacing(count, count, 0, false, 0); }

    private static Spacing newline() { return Spacing.createSpacing(0, 0, 1, false, 0); }

    @Override protected @NotNull List<Block> buildChildren() {
      List<Block> children = new ArrayList<>();
      for (ASTNode child = myNode.getFirstChildNode(); child != null; child = child.getTreeNext()) {
        if (child.getElementType() != TokenType.WHITE_SPACE && child.getTextLength() > 0) {
          children.add(new QueryBlock(child, this, valid));
        }
      }
      return children;
    }

    @Override public @Nullable Indent getIndent() {
      if (!valid || parent == null) return Indent.getNoneIndent();
      IElementType kind = myNode.getElementType();
      if (parent.myNode.getElementType() == JsonQueryTypes.OBJECT
          && kind != type(LBRACE) && kind != type(RBRACE)) return Indent.getNormalIndent();
      if (parent.myNode.getElementType() == JsonQueryTypes.FILE && kind == type(PIPE)) return Indent.getNormalIndent();
      return Indent.getNoneIndent();
    }

    @Override public @NotNull ChildAttributes getChildAttributes(int newChildIndex) {
      return new ChildAttributes(myNode.getElementType() == JsonQueryTypes.OBJECT
          ? Indent.getNormalIndent() : Indent.getNoneIndent(), null);
    }

    @Override public boolean isLeaf() { return myNode.getFirstChildNode() == null; }

    @Override public @Nullable Spacing getSpacing(@Nullable Block child1, @NotNull Block child2) {
      if (!valid || !(child1 instanceof QueryBlock left) || !(child2 instanceof QueryBlock right)) return Spacing.getReadOnlySpacing();
      ASTNode a = left.myNode;
      ASTNode b = right.myNode;
      IElementType at = a.getElementType();
      IElementType bt = b.getElementType();
      // Dot adjacency and numeric literal boundaries are significant in JsonQuery.
      if (at == type(DOT)) return Spacing.getReadOnlySpacing();
      if (bt == type(DOT) && at != type(OPERATOR) && at != type(COMMA) && at != type(COLON)
          && at != type(PIPE) && !isOpening(at)) return Spacing.getReadOnlySpacing();
      // Preserve the adjacency of a minus and its operand. A signed literal is not unary subtraction.
      if (at == type(OPERATOR) && a.getText().equals("-")) {
        ASTNode previous = a.getTreePrev();
        while (previous != null && previous.getElementType() == TokenType.WHITE_SPACE) previous = previous.getTreePrev();
        if (previous == null || isOpening(previous.getElementType()) || previous.getElementType() == type(OPERATOR)
            || previous.getElementType() == type(COMMA) || previous.getElementType() == type(COLON)
            || previous.getElementType() == type(PIPE) || previous.getElementType() == type(KEYWORD)) return Spacing.getReadOnlySpacing();
      }
      if (at == type(LBRACE) && bt == type(RBRACE)) return spaces(0);
      if (myNode.getElementType() == JsonQueryTypes.OBJECT
          && (at == type(LBRACE) || at == type(COMMA) || bt == type(RBRACE))) return newline();
      if (bt == type(PIPE) && myNode.getElementType() == JsonQueryTypes.FILE) return newline();
      if (at == type(PIPE) || bt == type(PIPE)) return spaces(1);
      if (bt == type(COMMA) || bt == type(COLON) || isClosing(bt) || isOpening(at)) return spaces(0);
      if (at == type(COMMA) || at == type(COLON)) return spaces(1);
      if ((at == type(IDENTIFIER) || at == type(KEYWORD)) && bt == JsonQueryTypes.GROUP) {
        // Logical operators before a parenthesized expression must remain separated.
        return at == type(KEYWORD) && !a.getText().equals("not") ? spaces(1) : spaces(0);
      }
      if (at == type(OPERATOR) || bt == type(OPERATOR)) return spaces(1);
      return Spacing.getReadOnlySpacing();
    }
  }
}
