package org.pyayuda;

import java.util.*;
import java.util.regex.*;

/** Calcula sugerencias. No depende de Android. */
final class Completer {
  private static final String WORDS = "and as assert break class continue def del elif else except "
      + "False finally for from global if import in is lambda None nonlocal not or pass raise return "
      + "True try while with yield abs all any bool dict enumerate filter float format input int "
      + "isinstance len list map max min open print range reversed round set sorted str sum super "
      + "tuple type zip self __init__ Exception ValueError TypeError ZeroDivisionError";
  private static final String METHODS = "append extend insert remove pop clear index count sort "
      + "reverse copy keys values items get update add split join strip replace find lower upper "
      + "startswith endswith format isdigit isalpha";
  private static final Pattern NAME = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*");
  private static final Pattern LAST = Pattern.compile("(?<![\\p{L}\\p{N}_])[\\p{L}_][\\p{L}\\p{N}_]*$");
  // Textos entre comillas y comentarios
  private static final Pattern SKIP = Pattern.compile("\"[^\"\\n]*\"|'[^'\\n]*'|#.*");

  /** ¿La línea abre un bloque? Ignora textos y comentarios. */
  static boolean opensBlock(String line) {
    return SKIP.matcher(line).replaceAll("").trim().endsWith(":");
  }

  static String prefix(String code, int at) {
    Matcher m = LAST.matcher(code.substring(code.lastIndexOf('\n', at - 1) + 1, at));
    return m.find() ? m.group() : "";
  }

  static List<String> matches(String code, int at) {
    List<String> found = new ArrayList<>();
    String typed = prefix(code, at);
    String before = code.substring(code.lastIndexOf('\n', at - 1) + 1, at - typed.length());
    // Dentro de un comentario o de un texto no se sugiere nada
    String clean = SKIP.matcher(before).replaceAll("");
    if (clean.contains("#") || clean.contains("\"") || clean.contains("'")) return found;
    boolean dot = before.matches(".*[\\p{L}_\\])\"'][\\p{L}\\p{N}_]*\\.");
    if (!dot && typed.length() < 2) return found;

    // LinkedHashSet: sin repetidos y conserva el orden
    Set<String> all = new LinkedHashSet<>();
    if (dot) Collections.addAll(all, METHODS.split(" "));
    // Nombres del propio código, sin contar la palabra que se está escribiendo
    String rest = code.substring(0, at - typed.length()) + " " + code.substring(at);
    Matcher m = NAME.matcher(SKIP.matcher(rest).replaceAll(" "));
    while (m.find()) all.add(m.group());
    if (!dot) Collections.addAll(all, WORDS.split(" "));

    for (String w : all) {
      if (w.startsWith(typed) && !w.equals(typed)) found.add(w);
      if (found.size() == 8) break;
    }
    return found;
  }
}
