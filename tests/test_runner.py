import json, os, sys, unittest
sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "python"))
from runner import run

def go(code, data=""):
    return json.loads(run(code, data))

CASES = [  # código, fragmento esperado en el mensaje
    ("nombre = 1\nprint(nomre)", "¿Quisiste escribir `nombre`?"),
    ("print(hola)", "entre comillas"),
    ("nombres = ['a', 'b']\nprint(nombres[2])", "tiene 2 elementos (índices 0 a 1), pero pediste el 2"),
    ("d = {'edad': 1}\nd['eda']", "¿Quisiste decir 'edad'?"),
    ("if True\n    pass", "Falta `:`"),
    ("x = 1\nif x = 1:\n    pass", "`==`"),
    ("print((1)", "sin su pareja"),
    ("print('a)", "comillas"),
    ("for(i = 0, i > 2, i ++)\n    pass", "range"),
    ("'a' + 1", "Convierte con `str()`"),
    ("1 + 'a'", "entre `int` y `str`"),
    ("a = [1]\na(0)", "no es una función"),
    ("def f(a): pass\nf(1, 2)", "recibe 1"),
    ("def f(a): pass\nf()", "faltan 1"),
    ("int('hola')", "'hola'"),
    ("[].apend(1)", "¿Quisiste decir `append`?"),
    ("1 / 0", "cero"),
    ("for i in range(1):\nprint(i)", "sangría"),
    ("input()", "input()"),
    ("import nada", "módulo"),
]

class RunnerTest(unittest.TestCase):
    def test_mensajes(self):
        for code, expected in CASES:
            with self.subTest(code):
                self.assertIn(expected, go(code)["short"])

    def test_syntax_sin_variables(self):
        self.assertEqual(go("x = 1\nif x")["vars"], "")

    def test_lista_gigante_recortada(self):
        self.assertLess(len(go("a = list(range(10**5))\n1/0")["vars"]), 200)

    def test_limite_de_salida(self):
        self.assertNotIn("short", go("print('a' * 20000)"))
        self.assertIn("Demasiada", go("while True:\n    print()")["short"])

class V05Test(unittest.TestCase):
    def test_dos_puntos_con_argumento_nombrado(self):
        self.assertIn("Falta `:`", go("a = [1]\nif max(a, key=abs) > 0\n    pass")["short"])

    def test_igual_en_condicion_sin_dos_puntos(self):
        self.assertIn("`==`", go("x = 1\nif x = 1\n    pass")["short"])

    def test_limite_con_pista_propia(self):
        r = go("while True:\n    print()")
        self.assertIn("bucle", r["hint"])
        self.assertNotIn("traceback", r["hint"])

    def test_utf8(self):
        self.assertEqual(go("año = input()\nprint('Niño', año)", "canción")["out"], "Niño canción\n")

    def test_input_insuficiente(self):
        r = go("a = input()\nb = input()", "uno")
        self.assertEqual((r["type"], r["line"]), ("EOFError", 2))
