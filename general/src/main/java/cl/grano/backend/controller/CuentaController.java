package cl.grano.backend.controller;

import cl.grano.backend.dto.DatosAutenticacion;
import cl.grano.backend.dto.DatosCuenta.*;
import cl.grano.backend.dto.DatosLogin;
import cl.grano.backend.service.AutenticacionService;
import cl.grano.backend.service.UsuarioService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api", "/api/v1"})
public class CuentaController {
  private final UsuarioService cuentas;
  private final AutenticacionService autenticacion;

  public CuentaController(UsuarioService cuentas, AutenticacionService autenticacion) {
    this.cuentas = cuentas;
    this.autenticacion = autenticacion;
  }

  @GetMapping("/auth/csrf")
  public java.util.Map<String, String> csrf() {
    return java.util.Map.of("mensaje", "La API usa tokens Bearer.");
  }

  @GetMapping("/auth/me")
  public Publico actual(Principal sesion) { return Publico.de(cuentas.buscar(sesion.getName())); }

  @PostMapping("/auth/registro")
  @ResponseStatus(HttpStatus.CREATED)
  public DatosAutenticacion registrar(@Valid @RequestBody Registro datos) {
    return autenticacion.registrar(datos);
  }

  @PostMapping("/auth/login")
  public DatosAutenticacion ingresar(@Valid @RequestBody DatosLogin datos) {
    return autenticacion.ingresar(datos.correo(), datos.contrasena());
  }

  @PostMapping("/auth/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void salir() {}

  @PutMapping("/auth/perfil")
  public Publico perfil(@Valid @RequestBody Perfil datos, Principal sesion) {
    return cuentas.guardarPerfil(sesion.getName(), datos);
  }

  @PostMapping("/auth/clave")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clave(@Valid @RequestBody Clave datos) { cuentas.cambiarClave(datos); }
}
