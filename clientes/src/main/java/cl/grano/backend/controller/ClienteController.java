package cl.grano.backend.controller;

import cl.grano.backend.dto.DatosCuenta.*;
import cl.grano.backend.service.UsuarioService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

// Conservamos /usuarios para que los formularios de React sigan funcionando.
@RestController
@RequestMapping({"/api", "/api/v1"})
public class ClienteController {
  private final UsuarioService cuentas;
  public ClienteController(UsuarioService cuentas) { this.cuentas = cuentas; }
  @GetMapping("/usuarios/buscar")
  public UsuarioService.ClienteVenta buscar(@RequestParam String consulta) { return cuentas.buscarCliente(consulta); }

  @GetMapping("/usuarios")
  public List<Publico> listar() { return cuentas.listar(); }

  @PostMapping("/usuarios")
  @ResponseStatus(HttpStatus.CREATED)
  public Publico crear(@Valid @RequestBody Registro datos) { return cuentas.registrar(datos, true); }

  @PutMapping("/usuarios/{id}")
  public Publico editar(@PathVariable String id, @Valid @RequestBody Edicion datos, Principal sesion) {
    return cuentas.editar(id, datos, sesion.getName());
  }
}
