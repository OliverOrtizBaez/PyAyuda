package org.pyayuda;

import static org.junit.Assert.*;
import java.util.List;
import org.junit.Test;

public class CompleterTest {
  private static List<String> at(String code) { return Completer.matches(code, code.length()); }

  @Test public void bloqueConComentario() {
    assertTrue(Completer.opensBlock("if x:  # nota"));
    assertFalse(Completer.opensBlock("x = 1  # nota:"));
  }
  @Test public void prefijo() { assertEquals("tot", Completer.prefix("print(tot", 9)); }
  @Test public void metodosTrasPunto() { assertTrue(at("x = []\nx.ap").contains("append")); }
  @Test public void nadaEnTextoNiComentario() {
    assertTrue(at("print('pri").isEmpty());
    assertTrue(at("# pri").isEmpty());
  }
  @Test public void primeroLosNombresDelUsuario() {
    assertEquals("promedio", at("promedio = 1\npr").get(0));
  }
}
