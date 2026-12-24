# PyAyuda

**Aprende Python entendiendo tus errores — en español, 100% offline, sin anuncios ni cuentas.**

PyAyuda es una aplicación educativa para Android (actualmente en **v0.5**, fase de pruebas) pensada para estudiantes y principiantes que programan desde una tablet con teclado físico o un celular. El editor es solo el medio: el valor central está en explicar qué salió mal cuando falla un script, mostrar pistas progresivas antes de la respuesta y ofrecer ejemplos claros.

## Qué ofrece

* **Ayuda progresiva en español:** al ocurrir un error (`SyntaxError`, `NameError`, `TypeError`, `IndexError`, `KeyError`, `AttributeError`, etc.), marca la línea exacta, muestra las variables locales en errores de ejecución y revela la ayuda por capas:
  1. Mensaje breve en español.
  2. Botón **Ver pista** (con sugerencias contextuales y guía de la instrucción involucrada).
  3. Botón **Explicación detallada**.
  4. Opción para consultar el **Traceback original (inglés)**.
* **Explicaciones contextuales:** utiliza solo la biblioteca estándar de Python para sugerir nombres o métodos parecidos y señalar causas comunes de sintaxis sin depender de internet ni IA.
* **Ejecución aislada y segura:** corre Python 3.11 localmente con Chaquopy en un servicio en segundo plano, con botón **Detener**, límite automático de **10 segundos** contra bucles infinitos y tope de salida en consola.
* **Cómodo para tablet y celular:** vista en dos paneles en horizontal (editor y salida/ayuda), vista apilada en vertical, cuadro de entrada para `input()`, tema claro/oscuro y ajuste de tamaño de texto.
* **Edición práctica:** autocompletado ligero (palabras clave, métodos y nombres del propio archivo, ignorando cadenas y comentarios), números de línea, resaltado de sintaxis, auto-indentación tras `:`, ejemplos guiados y apertura/guardado de archivos `.py` (UTF-8) mediante el selector oficial de Android (SAF).


## English Overview

**PyAyuda** is an offline, ad-free, open-source Android app (Java + Chaquopy / Python 3.11) designed to help Spanish-speaking beginners understand Python errors. Instead of dumping a raw traceback, it highlights the failing line, displays local runtime variables, and offers progressive explanations in plain Spanish (short message, hint with examples, detailed breakdown, and optional raw English traceback), built with tablet + hardware keyboard workflows in mind.

## Licencias

Consulta el archivo `LICENSE` en la raíz del repositorio para la licencia del código de PyAyuda. **Chaquopy** y **Python** mantienen sus propias licencias.
