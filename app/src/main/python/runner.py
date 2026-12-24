import builtins, io, json, re, reprlib, sys, traceback, types
from explain import specific

FILE = "<tu_codigo>"

# tipo: (mensaje breve, pista, explicación)
HELP = {
 "SyntaxError": ("Python no entiende cómo está escrito el código.", "Revisa dos puntos, paréntesis y comillas en esa línea y en la anterior.", "Antes de ejecutar, Python lee todo el archivo. Si una instrucción rompe las reglas de escritura, no ejecuta nada. Causas comunes: falta ':' tras if, for, while o def; un paréntesis o comilla sin cerrar; usar = en lugar de == al comparar."),
 "IndentationError": ("La sangría (espacios al inicio) es incorrecta.", "Lo que va dentro de un bloque lleva 4 espacios más.", "Python usa la sangría para saber qué pertenece a un if, for o def. Todas las líneas de un bloque deben empezar en la misma columna."),
 "TabError": ("Se mezclan tabuladores y espacios.", "Usa solo espacios.", "Borra los espacios iniciales del bloque y vuelve a ponerlos con la tecla Tab de este editor, que inserta 4 espacios."),
 "NameError": ("Usaste un nombre que no existe.", "¿Está bien escrito? ¿Lo creaste antes de usarlo?", "Una variable o función existe solo después de asignarla o definirla. Python distingue mayúsculas, y un texto sin comillas se toma como nombre."),
 "UnboundLocalError": ("Usaste una variable local antes de darle valor.", "Mira si la función asigna esa variable más abajo.", "Si una función asigna una variable, la considera local en toda la función. Pásala como parámetro y devuelve el resultado con return."),
 "TypeError": ("Una operación recibió un tipo de dato equivocado.", "Revisa los tipos: ¿texto, número, lista, None?", "Cada tipo admite ciertas operaciones. Para unir texto y número usa str(numero) o un f-string. También ocurre al llamar una función con argumentos de más o de menos."),
 "ValueError": ("El tipo es correcto, pero el valor no sirve.", "¿Qué valor exacto recibió la función?", "Por ejemplo, int() acepta texto, pero int('hola') no representa un número."),
 "IndexError": ("Pediste una posición que no existe.", "Los índices empiezan en 0. Compara con len().", "En una secuencia de n elementos los índices válidos van de 0 a n-1. Revisa los límites de tu range()."),
 "KeyError": ("Esa clave no está en el diccionario.", "Revisa cómo se escribió la clave.", "Comprueba con 'clave in d' antes de acceder, o usa d.get(clave), que devuelve None si no existe."),
 "ZeroDivisionError": ("Intentaste dividir entre cero.", "¿Qué variable es el divisor y cuánto vale?", "La división entre cero no está definida. Comprueba el divisor con un if antes de dividir."),
 "AttributeError": ("Ese objeto no tiene el atributo o método que pediste.", "¿De qué tipo es el objeto? ¿Es None?", "Cada clase tiene sus propios métodos. Revisa la ortografía y recuerda que métodos como list.sort() devuelven None."),
 "RecursionError": ("Una función se llamó a sí misma demasiadas veces.", "¿Cuál es el caso base?", "Toda recursión necesita una condición que detenga las llamadas y que se alcance en algún momento."),
 "_OutputLimitError": ("Demasiada salida: ¿hay un bucle imprimiendo sin fin?", "Revisa la condición del bucle: ¿en algún momento deja de cumplirse?", "La app corta la salida a los 20 000 caracteres para no trabarse."),
 "EOFError": ("input() no encontró datos.", "Escribe los datos en el cuadro de datos para input().", "Cada input() consume una línea de ese cuadro."),
 "ModuleNotFoundError": ("Ese módulo no está disponible.", "Revisa el nombre.", "La app trae solo la biblioteca estándar de Python y no instala paquetes."),
}
OTHER = ("Ocurrió un error al ejecutar.", "Lee la última línea del traceback.", "Este tipo de error aún no tiene explicación propia.")

# instrucción: (para qué sirve, ejemplo correcto)
GUIDE = {
 "for": ("Repite un bloque una vez por cada elemento de una secuencia.", "nombres = ['Ana', 'Luis']\nfor i in range(len(nombres)):   # i vale 0 y luego 1\n    print(nombres[i])\n\n# Más sencillo, sin índices:\nfor nombre in nombres:\n    print(nombre)"),
 "while": ("Repite un bloque mientras la condición sea verdadera.", "i = 0\nwhile i < 3:\n    print(i)\n    i += 1"),
 "if": ("Ejecuta un bloque solo si se cumple una condición.", "edad = 17\nif edad >= 18:\n    print('Mayor')\nelse:\n    print('Menor')"),
 "def": ("Crea una función: código con nombre que puedes reutilizar.", "def sumar(a, b):\n    return a + b\n\nprint(sumar(2, 3))"),
 "class": ("Define un tipo de objeto con sus datos y métodos.", "class Perro:\n    def __init__(self, nombre):\n        self.nombre = nombre\n\n    def saludar(self):\n        print('Guau, soy', self.nombre)\n\nPerro('Max').saludar()"),
 "try": ("Intenta algo que puede fallar y maneja el error.", "try:\n    n = int(input())\nexcept ValueError:\n    print('No es un número')"),
 "import": ("Carga un módulo para usar sus funciones.", "import math\nprint(math.sqrt(9))"),
 "print": ("Muestra valores en la salida.", "nombre = 'Ana'\nprint('Hola,', nombre)"),
 "input": ("Lee una línea de texto que escribe la persona.", "edad = int(input('Edad: '))\nprint(edad + 1)"),
 "range": ("Genera números seguidos; el final no se incluye.", "for n in range(1, 4):   # 1, 2, 3\n    print(n)"),
 "int": ("Convierte un valor a número entero.", "n = int('25')\nprint(n + 1)"),
 "lista": ("Guarda varios elementos en orden; el primero es el 0.", "notas = [8, 9, 10]\nprint(notas[0])\nprint(notas[len(notas) - 1])   # el último"),
 "diccionario": ("Guarda valores que se buscan por una clave.", "edades = {'Ana': 17}\nprint(edades['Ana'])"),
}
ALIAS = {"elif": "if", "else": "if", "except": "try", "from": "import"}

def guide(code, line, name):
    rows = code.split("\n")
    if not 0 < line <= len(rows):
        return ""
    if name == "IndentationError" and line > 1:
        line -= 1  # el bloque se declara en la línea anterior
    text = re.sub(r"'[^']*'|\"[^\"]*\"|#.*", "", rows[line - 1])
    words = [ALIAS.get(w, w) for w in re.findall(r"\w+", text)]
    start = words[:1]
    key = {"IndexError": "lista", "KeyError": "diccionario"}.get(name)
    if not key:
        # primero la instrucción inicial; print al final, porque suele envolver lo demás
        found = [w for w in start + sorted(words, key=lambda w: w == "print") if w in GUIDE]
        key = found[0] if found else None
    extra = "\n\nEn Python no existe ++; usa i += 1." if "++" in text else ""
    if not key:
        return extra
    use, example = GUIDE[key]
    return f"\n\n¿Para qué sirve {key}?\n{use}\n\nEjemplo correcto:\n{example}{extra}"

class _OutputLimitError(BaseException):
    pass

class Out(io.StringIO):
    lost = 0
    def write(self, s):
        room = 20000 - self.tell()
        super().write(s[:max(room, 0)])
        if len(s) > room:
            extra = s[max(room, 0):]
            self.lost += len(extra)
            if extra != "\n" or self.lost > 1:  # un último salto de línea no cuenta
                raise _OutputLimitError()
        return len(s)

def run(code, data):
    out = Out()
    old = sys.stdin, sys.stdout, sys.stderr
    sys.stdin, sys.stdout, sys.stderr = io.StringIO(data), out, out
    result = {}
    try:
        exec(compile(code, FILE, "exec"), {"__name__": "__main__", "__builtins__": builtins})
    except SystemExit:
        pass
    except BaseException as e:
        name = type(e).__name__
        short, hint, detail = HELP.get(name, OTHER)
        line, local, glob = 0, {}, {}
        if isinstance(e, SyntaxError) and e.filename == FILE:
            line = e.lineno or 0
        tb = e.__traceback__
        while tb:
            if tb.tb_frame.f_code.co_filename == FILE:
                line, local, glob = tb.tb_lineno, tb.tb_frame.f_locals, tb.tb_frame.f_globals
            tb = tb.tb_next
        rows = []
        for k, v in list(local.items()):
            if k.startswith("__") or isinstance(v, (types.ModuleType, types.FunctionType, type)):
                continue
            try:
                rows.append(f"  {k} = {reprlib.repr(v)}")
            except Exception:
                rows.append(f"  {k} = (no se puede mostrar)")
        try:
            short = specific(e, code, line, local, glob) or short
        except Exception:
            pass  # si falla el análisis, queda el mensaje general
        result = dict(line=line, type=name, short=f"{short} ({'límite de salida' if name == '_OutputLimitError' else name})", hint=hint + guide(code, line, name), detail=detail,
                      vars="\n\nVariables en ese momento:\n" + "\n".join(rows[:30]) if rows else "",
                      trace="".join(traceback.format_exception(type(e), e, e.__traceback__))[-6000:])
    finally:
        sys.stdin, sys.stdout, sys.stderr = old
    result["out"] = out.getvalue()
    return json.dumps(result)
