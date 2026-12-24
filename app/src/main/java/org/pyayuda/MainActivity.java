package org.pyayuda;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.provider.OpenableColumns;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.os.Process;
import android.text.*;
import android.text.style.BackgroundColorSpan;
import android.view.*;
import android.widget.*;
import java.io.*;
import org.json.JSONObject;

public class MainActivity extends Activity {
  private static final int OPEN = 1, SAVE = 2, LIMIT_MS = 10000;
  private final Handler timer = new Handler(Looper.getMainLooper());
  private SharedPreferences prefs;
  private EditText editor, input;
  private TextView output, help;
  private Button run, stop, hint, detail, trace;
  private LinearLayout panels, suggestions;
  private String first; // sugerencia que acepta Tab
  private Uri file;
  private String name, example; // example: código original del ejemplo abierto
  private TextView title;
  private Button restore;
  private Drawable inputBg;
  private boolean dirty, running;
  private int runId, pid;
  private float size;

  @Override protected void onCreate(Bundle saved) {
    prefs = getSharedPreferences("p", MODE_PRIVATE);
    setTheme(prefs.getBoolean("dark", false) ? android.R.style.Theme_Material_NoActionBar
        : android.R.style.Theme_Material_Light_NoActionBar);
    super.onCreate(saved);
    size = prefs.getFloat("size", 16);

    LinearLayout root = column();
    root.setFitsSystemWindows(true);
    boolean dark = prefs.getBoolean("dark", false);
    root.setBackgroundColor(dark ? 0xFF121417 : 0xFFFAFAFA);
    LinearLayout bar = new LinearLayout(this);
    run = tool(bar, "▶", 0.7f, this::execute);
    stop = tool(bar, "■", 0.7f, () -> finishRun(getString(R.string.stopped)));
    tool(bar, getString(R.string.examples), 1.2f, this::examples);
    tool(bar, getString(R.string.open), 1, () -> confirm(this::open));
    tool(bar, getString(R.string.save), 1, this::save);
    tool(bar, "⋮", 0.5f, () -> menu(bar));
    root.addView(bar);

    LinearLayout head = new LinearLayout(this);
    title = text(head);
    title.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
    restore = button(head, getString(R.string.restore),
        () -> confirm(() -> load(example, null, name, example)));
    root.addView(head);

    suggestions = new LinearLayout(this);
    HorizontalScrollView strip = new HorizontalScrollView(this);
    strip.addView(suggestions);
    root.addView(strip, new LinearLayout.LayoutParams(-1,
        (int) (48 * getResources().getDisplayMetrics().density))); // alto fijo: no "salta"

    editor = new CodeEditor(this, dark);
    editor.setGravity(Gravity.TOP);
    editor.setTypeface(Typeface.MONOSPACE);
    editor.setHint(getString(R.string.code_hint));
    editor.setHorizontallyScrolling(true);
    editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
        | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    editor.setText(prefs.getString("code", "nombres = ['Ana', 'Luis']\nprint(nombres[2])\n"));
    dirty = prefs.getBoolean("dirty", false);
    String u = prefs.getString("uri", null);
    if (u != null) file = Uri.parse(u);
    name = prefs.getString("name", null);
    example = prefs.getString("example", null);

    LinearLayout right = column();
    section(right, R.string.in_title);
    input = new EditText(this);
    inputBg = input.getBackground();
    input.setHint(getString(R.string.input_hint));
    input.setMaxLines(3);
    input.setText(prefs.getString("input", ""));
    right.addView(input);
    section(right, R.string.out_title);
    output = text(right);
    output.setTypeface(Typeface.MONOSPACE);
    help = text(right);
    GradientDrawable card = new GradientDrawable(); // tarjeta redondeada
    card.setColor(0x22808080);
    card.setCornerRadius(24);
    help.setBackground(card);
    hint = button(right, getString(R.string.hint), null);
    detail = button(right, getString(R.string.detail), null);
    trace = button(right, getString(R.string.trace), null);
    clearResult();
    ScrollView results = new ScrollView(this);
    results.addView(right);

    panels = new LinearLayout(this);
    panels.addView(editor);
    panels.addView(results);
    root.addView(panels, new LinearLayout.LayoutParams(-1, 0, 1));
    setContentView(root);
    arrange(getResources().getConfiguration());
    font(0);
    stop.setEnabled(false);

    editor.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
      public void onTextChanged(CharSequence s, int a, int b, int c) { dirty = true; title(); }
      public void afterTextChanged(Editable e) { unmark(); suggest(); }
    });
    title();
  }

  // ---------- Interfaz ----------
  private LinearLayout column() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }
  private Button button(ViewGroup parent, String label, Runnable action) {
    Button b = new Button(this);
    b.setText(label);
    b.setAllCaps(false);
    if (action != null) b.setOnClickListener(v -> action.run()); // v -> ... es una lambda
    parent.addView(b);
    return b;
  }
  // Botón que reparte el ancho según su "peso": así ninguno queda escondido
  private Button tool(LinearLayout bar, String label, float weight, Runnable action) {
    Button b = button(bar, label, action);
    b.setMinWidth(0);
    b.setMinimumWidth(0);
    b.setPadding(0, 0, 0, 0);
    b.setTextSize(12);
    b.setLayoutParams(new LinearLayout.LayoutParams(0, -2, weight));
    return b;
  }
  private void menu(View anchor) {
    PopupMenu p = new PopupMenu(this, anchor, Gravity.END);
    p.getMenu().add(0, 0, 0, getString(R.string.theme));
    p.getMenu().add(0, 1, 1, getString(R.string.smaller));
    p.getMenu().add(0, 2, 2, getString(R.string.bigger));
    p.setOnMenuItemClickListener(item -> {
      if (item.getItemId() == 0) {
        finishRun(null);
        prefs.edit().putBoolean("dark", !prefs.getBoolean("dark", false)).apply();
        recreate();
      } else font(item.getItemId() == 1 ? -2 : 2);
      return true;
    });
    p.show();
  }
  private TextView text(ViewGroup parent) {
    TextView t = new TextView(this);
    t.setPadding(16, 12, 16, 12);
    t.setTextIsSelectable(true);
    parent.addView(t);
    return t;
  }
  private void arrange(Configuration c) {
    boolean wide = c.orientation == Configuration.ORIENTATION_LANDSCAPE;
    panels.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    for (int i = 0; i < 2; i++)
      panels.getChildAt(i).setLayoutParams(new LinearLayout.LayoutParams(wide ? 0 : -1, wide ? -1 : 0, 1));
  }
  @Override public void onConfigurationChanged(Configuration c) {
    super.onConfigurationChanged(c);
    arrange(c);
  }
  private void font(int delta) {
    size = Math.max(10, Math.min(32, size + delta));
    for (TextView t : new TextView[]{editor, input, output, help}) t.setTextSize(size);
    prefs.edit().putFloat("size", size).apply();
  }

  private void section(ViewGroup parent, int label) {
    TextView t = text(parent);
    t.setText(label);
    t.setTypeface(Typeface.DEFAULT_BOLD);
  }
  private void title() {
    String n = name != null ? name : getString(R.string.untitled);
    title.setText(dirty ? "• " + n : n);
    restore.setVisibility(example != null ? View.VISIBLE : View.GONE);
  }
  private String fileName(Uri uri) {
    try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
      if (c != null && c.moveToFirst())
        return c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME));
    } catch (Exception ignored) { }
    return uri.getLastPathSegment();
  }

  // ---------- Autocompletar ----------
  private void suggest() {
    suggestions.removeAllViews();
    first = null;
    int at = editor.getSelectionStart();
    if (at < 0 || at != editor.getSelectionEnd()) return;
    for (String word : Completer.matches(editor.getText().toString(), at)) {
      if (first == null) first = word;
      button(suggestions, first.equals(word) ? word + getString(R.string.tab_suffix) : word, () -> accept(word));
    }
  }
  private void accept(String word) {
    int at = editor.getSelectionStart();
    String code = editor.getText().toString();
    // Se vuelve a calcular por si el cursor se movió
    if (at < 0 || !Completer.matches(code, at).contains(word)) { suggest(); return; }
    editor.getText().replace(at - Completer.prefix(code, at).length(), at, word);
    clearSuggestions();
  }
  private void clearSuggestions() {
    suggestions.removeAllViews();
    first = null;
  }

  // ---------- Ejecución ----------
  private void execute() {
    if (running) return;
    clearResult();
    unmark();
    running = true;
    run.setEnabled(false);
    stop.setEnabled(true);
    output.setText(getString(R.string.running));
    final int id = ++runId;
    Messenger reply = new Messenger(new Handler(Looper.getMainLooper(), m -> {
      if (m.what == 0) {
        if (id == runId && running) pid = m.arg1;
        else Process.killProcess(m.arg1); // se detuvo antes de arrancar
      } else if (id == runId && running) {
        String json = m.getData().getString("json");
        finishRun(null);
        show(json);
      }
      return true;
    }));
    startService(new Intent(this, RunnerService.class).putExtra("reply", reply)
        .putExtra("code", editor.getText().toString()).putExtra("input", input.getText().toString()));
    timer.postDelayed(() -> finishRun(getString(R.string.timeout)), LIMIT_MS);
  }
  private void finishRun(String message) {
    if (!running) return;
    running = false;
    timer.removeCallbacksAndMessages(null);
    stopService(new Intent(this, RunnerService.class));
    if (pid != 0) Process.killProcess(pid);
    pid = 0;
    run.setEnabled(true);
    stop.setEnabled(false);
    if (message != null) output.setText(message);
  }
  private void clearResult() {
    output.setText("");
    help.setText("");
    help.setVisibility(View.GONE);
    input.setBackground(inputBg);
    for (View v : new View[]{hint, detail, trace}) v.setVisibility(View.GONE);
  }
  private void show(String json) {
    try {
      JSONObject r = new JSONObject(json);
      String out = r.optString("out");
      output.setText(out.isEmpty() ? getString(R.string.no_output) : out);
      if (!r.has("short")) return;
      int line = r.optInt("line");
      help.setText((line > 0 ? getString(R.string.line) + line + ": " : "") + r.getString("short") + r.optString("vars"));
      reveal(hint, getString(R.string.tip) + r.getString("hint"));
      reveal(trace, r.getString("trace"));
      hint.setVisibility(View.VISIBLE);
      detail.setOnClickListener(v -> { help.append("\n\n" + r.optString("detail")); detail.setVisibility(View.GONE); });
      help.setVisibility(View.VISIBLE);
      if ("EOFError".equals(r.optString("type"))) input.setBackgroundColor(0x66FFB300);
      mark(line);
    } catch (Exception e) {
      output.setText(getString(R.string.bad_result));
    }
  }
  private void reveal(Button b, String extra) {
    b.setOnClickListener(v -> {
      help.append("\n\n" + extra);
      b.setVisibility(View.GONE);
      if (b == hint) { detail.setVisibility(View.VISIBLE); trace.setVisibility(View.VISIBLE); }
    });
  }
  private void mark(int line) {
    if (line < 1) return;
    String s = editor.getText().toString();
    int start = 0;
    for (int i = 1; i < line; i++) {
      int n = s.indexOf('\n', start);
      if (n < 0) break;
      start = n + 1;
    }
    int end = s.indexOf('\n', start);
    editor.getText().setSpan(new BackgroundColorSpan(0x66FF5555), start,
        end < 0 ? s.length() : end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    editor.requestFocus();
    editor.setSelection(start);
  }
  private void unmark() {
    Editable e = editor.getText();
    for (BackgroundColorSpan s : e.getSpans(0, e.length(), BackgroundColorSpan.class)) e.removeSpan(s);
  }

  // ---------- Archivos y ejemplos ----------
  private void confirm(Runnable action) {
    if (!dirty) { action.run(); return; }
    new AlertDialog.Builder(this).setMessage(getString(R.string.discard_q))
        .setPositiveButton(getString(R.string.discard), (d, w) -> action.run()).setNegativeButton(getString(R.string.cancel), null).show();
  }
  private void open() {
    startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), OPEN);
  }
  private void save() {
    if (file != null) write(file);
    else saveAs();
  }
  private void saveAs() {
    startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
        .addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream")
        .putExtra(Intent.EXTRA_TITLE, name != null && name.endsWith(".py") ? name : getString(R.string.default_file)), SAVE);
  }
  private void write(Uri uri) {
    try (OutputStream o = getContentResolver().openOutputStream(uri, "wt")) {
      o.write(editor.getText().toString().getBytes("UTF-8"));
      file = uri;
      dirty = false;
      name = fileName(uri);
      example = null;
      title();
      toast(getString(R.string.saved));
    } catch (Exception e) {
      file = null;
      toast(getString(R.string.save_fail));
    }
  }
  @Override protected void onActivityResult(int request, int result, Intent data) {
    if (result != RESULT_OK || data == null) return;
    Uri uri = data.getData();
    try { // conservar el permiso tras cerrar la app
      getContentResolver().takePersistableUriPermission(uri,
          data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION));
    } catch (SecurityException ignored) { }
    if (request == SAVE) { write(uri); return; }
    try (InputStream in = getContentResolver().openInputStream(uri)) {
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      byte[] buf = new byte[4096];
      for (int n; (n = in.read(buf)) > 0; ) {
        bytes.write(buf, 0, n);
        if (bytes.size() > 100000) throw new IOException("muy grande");
      }
      load(bytes.toString("UTF-8"), uri, fileName(uri), null);
    } catch (Exception e) {
      toast(getString(R.string.open_fail));
    }
  }
  private void load(String code, Uri uri, String newName, String original) {
    finishRun(null);
    clearResult();
    editor.setText(code);
    file = uri;
    name = newName;
    example = original;
    dirty = false;
    title();
  }
  private void examples() {
    String[][] ex = {
      {getString(R.string.ex_name), "total = 5\nprint(totl)\n"},
      {getString(R.string.ex_sum), "edad = 17\nprint('Edad: ' + edad)\n"},
      {getString(R.string.ex_index), "notas = [8, 9]\nfor i in range(3):\n    print(notas[i])\n"},
      {getString(R.string.ex_zero), "def promedio(suma, n):\n    return suma / n\n\nprint(promedio(10, 0))\n"},
      {getString(R.string.ex_colon), "x = 3\nif x > 2\n    print(x)\n"},
      {getString(R.string.ex_indent), "for i in range(3):\nprint(i)\n"},
      {getString(R.string.ex_loop), "n = 0\nwhile n < 5:\n    pass\n"}};
    String[] names = new String[ex.length];
    for (int i = 0; i < ex.length; i++) names[i] = ex[i][0];
    new AlertDialog.Builder(this).setTitle(getString(R.string.ex_title))
        .setItems(names, (d, i) -> confirm(() -> {
          load(ex[i][1], null, ex[i][0], ex[i][1]);
          help.setText(getString(R.string.ex_help));
          help.setVisibility(View.VISIBLE);
        })).show();
  }
  private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

  // ---------- Teclado físico ----------
  @Override public boolean dispatchKeyEvent(KeyEvent e) {
    if (e.getAction() == KeyEvent.ACTION_DOWN) {
      int k = e.getKeyCode();
      if (e.isCtrlPressed()) {
        if (k == KeyEvent.KEYCODE_ENTER) { execute(); return true; }
        if (k == KeyEvent.KEYCODE_S) { save(); return true; }
        if (k == KeyEvent.KEYCODE_O) { confirm(this::open); return true; }
      }
      if (k == KeyEvent.KEYCODE_ESCAPE && first != null) { clearSuggestions(); return true; }
      if (k == KeyEvent.KEYCODE_ESCAPE) { finishRun(getString(R.string.stopped)); return true; }
      if (editor.hasFocus() && !e.isShiftPressed()) {
        if (k == KeyEvent.KEYCODE_TAB) {
          if (first != null) accept(first);
          else insert("    ");
          return true;
        }
        if (k == KeyEvent.KEYCODE_ENTER) { // sangría automática
          String before = editor.getText().toString().substring(0, Math.max(0, editor.getSelectionStart()));
          String last = before.substring(before.lastIndexOf('\n') + 1);
          String indent = last.substring(0, last.length() - last.replaceAll("^ +", "").length());
          insert("\n" + indent + (Completer.opensBlock(last) ? "    " : ""));
          return true;
        }
      }
    }
    return super.dispatchKeyEvent(e);
  }
  private void insert(String s) {
    int a = editor.getSelectionStart(), b = editor.getSelectionEnd();
    editor.getText().replace(Math.min(a, b), Math.max(a, b), s);
  }

  @Override protected void onPause() {
    super.onPause();
    prefs.edit().putString("code", editor.getText().toString()).putBoolean("dirty", dirty)
        .putString("input", input.getText().toString())
        .putString("name", name).putString("example", example)
        .putString("uri", file == null ? null : file.toString()).apply();
  }
  @Override protected void onDestroy() { finishRun(null); super.onDestroy(); }
}
