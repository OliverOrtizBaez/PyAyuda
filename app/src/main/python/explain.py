"""Mensajes con los datos reales del error. Devuelve None si no sabe."""
import ast, builtins, difflib, re

def _close(word, options):
    found = difflib.get_close_matches(str(word), [o for o in options if isinstance(o, str) and o != word], 1, 0.6)
    return found[0] if found else None

def _nodes(code, line):
    try:
        return [n for n in ast.walk(ast.parse(code)) if getattr(n, "lineno", 0) == line]
    except SyntaxError:
        return []

def _value(node, scope):
    # Solo lee constantes y variables: nunca vuelve a ejecutar código
    if isinstance(node, ast.Name):
        return scope.get(node.id)
    try:
        return ast.literal_eval(node)
    except Exception:
        return None

def _syntax(e, code):
    rows = code.split("\n")
    text = rows[e.lineno - 1].strip() if e.lineno and e.lineno <= len(rows) else ""
    msg = e.msg or ""
    word = text.split(" ")[0].split("(")[0]
    if "never closed" in msg or "unmatched" in msg:
        return "Hay un paréntesis, corchete o llave sin su pareja."
    if "unterminated" in msg:
        return "Abriste comillas y no las cerraste."
    if word == "for" and "=" in text:
        return "El `for` de Python no se escribe como en Java o C: usa `for i in range(n):`."
    if "expected ':'" in msg:
        return f"Falta `:` al final de la línea de `{word}`."
    if word in ("if", "elif", "while") and re.search(r"(?<![=!<>:+\-*/])=(?!=)", text):
        return f"En la condición de `{word}` usaste `=` (asignar). Para comparar es `==`."
    if word in ("if", "for", "while", "def") and not text.split("#")[0].rstrip().endswith(":"):
        return f"Falta `:` al final de la línea de `{word}`."

def specific(e, code, line, local, glob):
    scope = {**glob, **local}
    name, msg = type(e).__name__, str(e)
    if name == "SyntaxError":
        return _syntax(e, code)
    if name == "NameError" and e.name:
        names = set(scope) | set(dir(builtins))
        try:
            for n in ast.walk(ast.parse(code)):
                if isinstance(n, ast.Name) and isinstance(n.ctx, ast.Store):
                    names.add(n.id)
                elif isinstance(n, (ast.FunctionDef, ast.ClassDef)):
                    names.add(n.name)
        except SyntaxError:
            pass
        other = _close(e.name, names)
        return f"`{e.name}` no existe. " + (f"¿Quisiste escribir `{other}`?" if other else "Si era un texto, ponlo entre comillas.")
    if name in ("IndexError", "KeyError"):
        for n in _nodes(code, line):
            if not (isinstance(n, ast.Subscript) and isinstance(n.value, ast.Name)):
                continue
            box, i = scope.get(n.value.id), _value(n.slice, scope)
            if name == "IndexError" and type(box) in (list, tuple, str) and type(i) is int and not -len(box) <= i < len(box):
                valid = f"índices 0 a {len(box) - 1}" if box else "está vacía"
                return f"`{n.value.id}` tiene {len(box)} elementos ({valid}), pero pediste el {i}."
            if name == "KeyError" and type(box) is dict and e.args and e.args[0] not in box:
                other = _close(e.args[0], list(box))
                return f"`{n.value.id}` no tiene la clave {e.args[0]!r}." + (f" ¿Quisiste decir {other!r}?" if other else "")
        if name == "KeyError" and e.args:
            return f"No existe la clave {e.args[0]!r}."
    if name == "AttributeError" and getattr(e, "name", None):
        kind = type(e.obj).__name__
        other = _close(e.name, dir(e.obj))
        return f"Un valor de tipo `{kind}` no tiene `{e.name}`." + (f" ¿Quisiste decir `{other}`?" if other else "")
    if name == "TypeError":
        if m := re.search(r'concatenate str \(not "(\w+)"\)', msg):
            return f"Intentaste unir un texto (`str`) con un `{m[1]}`. Convierte con `str()`."
        if m := re.search(r"for (\S+): '(\w+)' and '(\w+)'", msg):
            return f"No se puede usar `{m[1]}` entre `{m[2]}` y `{m[3]}`."
        if m := re.search(r"'(\w+)' object is not callable", msg):
            return f"Pusiste `()` después de un `{m[1]}`, que no es una función. Para elementos usa `[]`."
        if m := re.search(r"([\w.]+)\(\) takes (\d+) positional arguments? but (\d+)", msg):
            return f"`{m[1]}` recibe {m[2]} argumento(s), pero le diste {m[3]}."
        if m := re.search(r"([\w.]+)\(\) missing (\d+) required", msg):
            return f"A `{m[1]}` le faltan {m[2]} argumento(s)."
    if name == "ValueError":
        if m := re.search(r"(?:for int\(\) with base 10|convert string to float): (.+)", msg):
            return f"El texto {m[1]} no se puede convertir en número."
