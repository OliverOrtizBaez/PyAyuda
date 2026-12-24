package org.pyayuda;

import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.text.style.ForegroundColorSpan;
import android.widget.EditText;
import java.util.regex.*;

/** EditText con números de línea y colores. "extends": hereda de EditText. */
final class CodeEditor extends EditText {
  // Grupos: 1 comentario, 2 texto, 3 palabra clave, 4 número
  private static final Pattern TOKENS = Pattern.compile(
      "(#.*)|(\"\"\"[\\s\\S]*?\"\"\"|'''[\\s\\S]*?'''|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*')"
      + "|\\b(and|as|assert|break|class|continue|def|del|elif|else|except|False|finally|for|from|global|if|import|in|is|lambda|None|nonlocal|not|or|pass|raise|return|True|try|while|with|yield)\\b"
      + "|\\b(\\d+(?:\\.\\d+)?)\\b");
  // comentario, texto, palabra clave, número (tema claro y oscuro)
  private static final int[] LIGHT = {0xFF616161, 0xFF2E7D32, 0xFF7B1FA2, 0xFFB45309};
  private static final int[] DARK = {0xFF9E9E9E, 0xFF81C784, 0xFFCE93D8, 0xFFFFB74D};
  private final int[] colors;
  private final Paint numbers = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Runnable paint = this::colorize;

  CodeEditor(Context c, boolean dark) {
    super(c);
    colors = dark ? DARK : LIGHT;
    numbers.setTypeface(Typeface.MONOSPACE);
    numbers.setColor(0xFF888888);
    addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
      public void onTextChanged(CharSequence s, int a, int b, int c) { }
      public void afterTextChanged(Editable e) {
        removeCallbacks(paint);
        postDelayed(paint, 200); // espera a que dejes de teclear
      }
    });
  }

  private void colorize() {
    Editable e = getText();
    for (ForegroundColorSpan s : e.getSpans(0, e.length(), ForegroundColorSpan.class)) e.removeSpan(s);
    if (e.length() > 20000) return; // archivos grandes: sin color
    Matcher m = TOKENS.matcher(e);
    while (m.find())
      for (int g = 1; g <= 4; g++)
        if (m.group(g) != null)
          e.setSpan(new ForegroundColorSpan(colors[g - 1]), m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
  }

  @Override protected void onDraw(Canvas canvas) {
    numbers.setTextSize(getTextSize());
    int left = (int) numbers.measureText(getLineCount() + "  ");
    if (getPaddingLeft() != left) setPadding(left, getPaddingTop(), getPaddingRight(), getPaddingBottom());
    super.onDraw(canvas);
    // Sin ajuste de línea: cada línea dibujada es una línea de código
    for (int i = 0; i < getLineCount(); i++)
      canvas.drawText(String.valueOf(i + 1), getScrollX() + 4, getLineBounds(i, null), numbers);
  }
}
