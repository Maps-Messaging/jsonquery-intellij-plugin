/*
 * Copyright [2026] MapsMessaging B.V.
 * Licensed under the Apache License, Version 2.0 with the Commons Clause.
 * See LICENSE for details.
 */

package io.mapsmessaging.development.intellij.jsonquery;

import java.util.Collection;
import java.util.Locale;

final class JsonQuerySpelling {
  private JsonQuerySpelling() {}

  static String suggest(String name, Collection<String> candidates) {
    if (name.length() < 2 || name.length() > 64 || candidates.contains(name)) return null;
    int limit = name.length() <= 4 ? 1 : 2;
    int best = limit + 1;
    String suggestion = null;
    String lowerName = name.toLowerCase(Locale.ROOT);
    for (String candidate : candidates) {
      if (!candidate.matches("[A-Za-z_$][A-Za-z0-9_$]*")) continue;
      if (Math.abs(candidate.length() - name.length()) > limit) continue;
      int distance = distance(lowerName, candidate.toLowerCase(Locale.ROOT));
      if (distance < best) {
        best = distance;
        suggestion = candidate;
      } else if (distance == best) {
        suggestion = null;
      }
    }
    return best <= limit ? suggestion : null;
  }

  // Optimal string alignment also recognises a single transposition.
  private static int distance(String first, String second) {
    int[][] cost = new int[first.length() + 1][second.length() + 1];
    for (int i = 0; i <= first.length(); i++) cost[i][0] = i;
    for (int j = 0; j <= second.length(); j++) cost[0][j] = j;
    for (int i = 1; i <= first.length(); i++) {
      for (int j = 1; j <= second.length(); j++) {
        int substitution = first.charAt(i - 1) == second.charAt(j - 1) ? 0 : 1;
        cost[i][j] = Math.min(Math.min(cost[i - 1][j] + 1, cost[i][j - 1] + 1), cost[i - 1][j - 1] + substitution);
        if (i > 1 && j > 1 && first.charAt(i - 1) == second.charAt(j - 2)
            && first.charAt(i - 2) == second.charAt(j - 1)) {
          cost[i][j] = Math.min(cost[i][j], cost[i - 2][j - 2] + 1);
        }
      }
    }
    return cost[first.length()][second.length()];
  }
}
