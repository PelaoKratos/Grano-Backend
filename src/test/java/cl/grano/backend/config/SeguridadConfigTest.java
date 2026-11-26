package cl.grano.backend.config;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class SeguridadConfigTest {
 @Test void cadaApiReconoceSoloSusRutas() {
  assertTrue(SeguridadConfig.rutaPropia("productos", "/api/productos/abc"));
  assertFalse(SeguridadConfig.rutaPropia("productos", "/api/pedidos"));
  assertTrue(SeguridadConfig.rutaPropia("clientes", "/api/usuarios"));
  assertFalse(SeguridadConfig.rutaPropia("clientes", "/api/auth/me"));
  assertTrue(SeguridadConfig.rutaPropia("pedidos", "/api/pedidos"));
  assertFalse(SeguridadConfig.rutaPropia("pedidos", "/api/productos"));
  assertTrue(SeguridadConfig.rutaPropia("general", "/api/auth/csrf"));
  assertFalse(SeguridadConfig.rutaPropia("general", "/api/usuarios"));
 }
}
