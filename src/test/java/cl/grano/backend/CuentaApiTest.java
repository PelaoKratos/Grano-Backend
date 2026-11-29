package cl.grano.backend;

import cl.grano.backend.model.Usuario;
import cl.grano.backend.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CuentaApiTest {
  @Autowired MockMvc api;
  @Autowired UsuarioRepository usuarios;
  @Autowired PasswordEncoder claves;
  @Autowired ObjectMapper json;

  @BeforeEach
  void preparar() {
    usuarios.deleteAll();
    crear("admin@grano.cl", "admin");
    crear("venta@grano.cl", "vendedor");
    crear("cliente@grano.cl", "comprador");
  }

  private Usuario crear(String correo, String rol) {
    Usuario usuario = new Usuario();
    usuario.nombre = "Cuenta de prueba";
    usuario.correo = correo;
    usuario.rol = rol;
    usuario.contrasenaHash = claves.encode("Clave123");
    return usuarios.save(usuario);
  }

  private String entrar(String correo) throws Exception {
    var respuesta = api.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .content(json.createObjectNode().put("correo", correo).put("contrasena", "Clave123").toString()))
        .andExpect(status().isOk()).andExpect(jsonPath("$.usuario.contrasenaHash").doesNotExist())
        .andExpect(jsonPath("$.usuario.contrasena").doesNotExist()).andReturn();
    return json.readTree(respuesta.getResponse().getContentAsString()).get("token").asText();
  }

  private String registro(String correo, String rut) {
    return "{\"nombre\":\"Nuevo cliente\",\"correo\":\"" + correo + "\",\"rut\":\"" + rut
        + "\",\"contrasena\":\"Clave123\",\"rol\":\"admin\"}";
  }

  @Test
  void usaBearerYRechazaTokensInvalidos() throws Exception {
    api.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    api.perform(get("/api/auth/me").header("Authorization", "Bearer token-alterado")).andExpect(status().isUnauthorized());
    String token = entrar("cliente@grano.cl");
    api.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
  }

  @Test
  void registroPublicoSiempreCreaCompradorConHash() throws Exception {
    api.perform(post("/api/auth/registro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content(registro("nuevo@grano.cl", "12.345.678-5")))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.usuario.rol").value("comprador"))
        .andExpect(jsonPath("$.contrasenaHash").doesNotExist());
    Usuario creado = usuarios.findByCorreo("nuevo@grano.cl").orElseThrow();
    assertNotEquals("Clave123", creado.contrasenaHash);
    assertTrue(claves.matches("Clave123", creado.contrasenaHash));
    String sesion = entrar("nuevo@grano.cl");
    api.perform(get("/api/auth/me").header("Authorization", "Bearer " + sesion)).andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("comprador"));
  }

  @Test
  void rechazaCorreoRutYClaveInvalidos() throws Exception {
    api.perform(post("/api/auth/registro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content(registro("nuevo@grano.cl", "12.345.678-9"))).andExpect(status().isBadRequest());
    api.perform(post("/api/auth/registro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content(registro("mal-correo", "12.345.678-5").replace("Clave123", "123")))
        .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.correo").exists());
  }

  @Test
  void noDuplicaCorreoNiRutConDiferenteFormato() throws Exception {
    api.perform(post("/api/auth/registro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content(registro("nuevo@grano.cl", "12.345.678-5"))).andExpect(status().isCreated());
    api.perform(post("/api/auth/registro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content(registro("otro@grano.cl", "123456785"))).andExpect(status().isConflict());
    api.perform(post("/api/auth/registro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content(registro("NUEVO@grano.cl", "11.111.111-1"))).andExpect(status().isConflict());
  }

  @Test
  void rechazaClaveIncorrectaYCuentaDesactivada() throws Exception {
    api.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.createObjectNode().put("correo", "admin@grano.cl").put("contrasena", "otra").toString()))
        .andExpect(status().isUnauthorized());
    Usuario cliente = usuarios.findByCorreo("cliente@grano.cl").orElseThrow();
    cliente.activo = false;
    usuarios.save(cliente);
    api.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.createObjectNode().put("correo", cliente.correo).put("contrasena", "Clave123").toString()))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void soloAdminPuedeModificarProductosOConsultarUsuarios() throws Exception {
    api.perform(get("/api/productos")).andExpect(status().isOk());
    api.perform(post("/api/productos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isUnauthorized());
    for (String correo : new String[]{"venta@grano.cl", "cliente@grano.cl"}) {
      String sesion = entrar(correo);
      api.perform(post("/api/productos").header("Authorization", "Bearer " + sesion).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
          .andExpect(status().isForbidden());
      api.perform(get("/api/usuarios").header("Authorization", "Bearer " + sesion)).andExpect(status().isForbidden());
    }
    api.perform(get("/api/usuarios").header("Authorization", "Bearer " + entrar("admin@grano.cl"))).andExpect(status().isOk())
        .andExpect(jsonPath("$[0].contrasenaHash").doesNotExist());
  }

  @Test
  void sinTokenNoHaySesionAunqueSeHayaIniciadoAntes() throws Exception {
    entrar("cliente@grano.cl");
    api.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    api.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
  }

  @Test
  void guardaPerfilSinPermitirCambiarElRolDesdeEseFormulario() throws Exception {
    String sesion = entrar("cliente@grano.cl");
    api.perform(put("/api/auth/perfil").header("Authorization", "Bearer " + sesion).with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"nombre\":\"Cliente editado\",\"telefono\":\"+56 9 1234 5678\",\"rol\":\"admin\"}"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("comprador"));
    api.perform(put("/api/auth/perfil").header("Authorization", "Bearer " + sesion).with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"nombre\":\"Cliente\",\"telefono\":\"abc123\"}")).andExpect(status().isBadRequest());
  }

  @Test
  void cambiarClaveInvalidaLasSesionesAnteriores() throws Exception {
    String sesion = entrar("cliente@grano.cl");
    api.perform(post("/api/auth/clave").with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"correo\":\"cliente@grano.cl\",\"actual\":\"Clave123\",\"nueva\":\"Nueva123\"}"))
        .andExpect(status().isNoContent());
    api.perform(get("/api/auth/me").header("Authorization", "Bearer " + sesion)).andExpect(status().isUnauthorized());
    api.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.createObjectNode().put("correo", "cliente@grano.cl").put("contrasena", "Nueva123").toString()))
        .andExpect(status().isOk());
  }

  @Test
  void desactivarOQuitarRolAdminSeAplicaALaSesionAbierta() throws Exception {
    String sesion = entrar("admin@grano.cl");
    Usuario admin = usuarios.findByCorreo("admin@grano.cl").orElseThrow();
    admin.rol = "comprador";
    usuarios.save(admin);
    api.perform(get("/api/usuarios").header("Authorization", "Bearer " + sesion)).andExpect(status().isForbidden());
    admin.activo = false;
    usuarios.save(admin);
    api.perform(get("/api/auth/me").header("Authorization", "Bearer " + sesion)).andExpect(status().isUnauthorized());
  }

  @Test
  void adminCreaUsuariosYNoPuedeDesactivarseASiMismo() throws Exception {
    String sesion = entrar("admin@grano.cl");
    api.perform(post("/api/usuarios").header("Authorization", "Bearer " + sesion).with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"nombre\":\"Vendedor nuevo\",\"correo\":\"nuevo@grano.cl\",\"contrasena\":\"Clave123\",\"rol\":\"vendedor\"}"))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.rol").value("vendedor"));
    String id = usuarios.findByCorreo("admin@grano.cl").orElseThrow().id;
    api.perform(put("/api/usuarios/{id}", id).header("Authorization", "Bearer " + sesion).with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"nombre\":\"Admin\",\"rol\":\"comprador\",\"activo\":false}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void tokenExpiradoNoPermiteAcceso() throws Exception {
    Usuario cliente = usuarios.findByCorreo("cliente@grano.cl").orElseThrow();
    var tokens = new cl.grano.backend.config.JwtService("Z3Jhbm8tY2xhdmUtZXhjbHVzaXZhLXBydWViYXMtMjAyNi02NC1ieXRlcy1zaW4tdXNvLXJlYWwtMTIzNDU2Nzg5MA==", -1000);
    api.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokens.crear(cliente))).andExpect(status().isUnauthorized());
  }

  @Test
  void adminActualizaUnaCuentaYLosCambiosQuedanEnLaBase() throws Exception {
    String sesion = entrar("admin@grano.cl");
    Usuario cliente = usuarios.findByCorreo("cliente@grano.cl").orElseThrow();
    api.perform(put("/api/usuarios/{id}", cliente.id).header("Authorization", "Bearer " + sesion).with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"nombre\":\"Ahora vendedor\",\"rol\":\"vendedor\",\"activo\":true}"))
        .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("vendedor"));
    assertEquals("vendedor", usuarios.findById(cliente.id).orElseThrow().rol);
    cliente.cuentaDemostracion = true;
    usuarios.save(cliente);
    api.perform(put("/api/usuarios/{id}", cliente.id).header("Authorization", "Bearer " + sesion).with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content("{\"nombre\":\"Cliente\",\"rol\":\"comprador\",\"activo\":false}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void noCambiaClaveConCredencialesIncorrectasNiEnCuentasDeDemostracion() throws Exception {
    String cuerpo = "{\"correo\":\"cliente@grano.cl\",\"actual\":\"Otra123\",\"nueva\":\"Nueva123\"}";
    api.perform(post("/api/auth/clave").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
        .andExpect(status().isUnauthorized());
    Usuario cliente = usuarios.findByCorreo("cliente@grano.cl").orElseThrow();
    cliente.cuentaDemostracion = true;
    usuarios.save(cliente);
    api.perform(post("/api/auth/clave").with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content(cuerpo.replace("Otra123", "Clave123"))).andExpect(status().isBadRequest());
  }

  @Test
  void rechazaClavesQueSuperanElLimiteDeBytesYPermiteCorsConCookies() throws Exception {
    api.perform(post("/api/auth/registro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
        .content(registro("nuevo@grano.cl", "12.345.678-5").replace("Clave123", "á".repeat(40))))
        .andExpect(status().isBadRequest());
    api.perform(options("/api/auth/login").header("Origin", "http://localhost:5173")
        .header("Access-Control-Request-Method", "POST")
        .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
        .andExpect(status().isOk()).andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
  }
  @Test
  void vendedorBuscaClientesSinExponerDatosPrivadosYCompradorNoPuede() throws Exception {
    api.perform(get("/api/v1/usuarios/buscar").param("consulta", "cliente@grano.cl").header("Authorization", "Bearer " + entrar("venta@grano.cl")))
        .andExpect(status().isOk()).andExpect(jsonPath("$.correo").value("cliente@grano.cl"))
        .andExpect(jsonPath("$.contrasenaHash").doesNotExist()).andExpect(jsonPath("$.direccion").doesNotExist());
    api.perform(get("/api/v1/usuarios/buscar").param("consulta", "cliente@grano.cl").header("Authorization", "Bearer " + entrar("cliente@grano.cl")))
        .andExpect(status().isForbidden());
  }
}
