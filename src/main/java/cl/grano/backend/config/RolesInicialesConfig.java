package cl.grano.backend.config;

import cl.grano.backend.model.Rol;
import cl.grano.backend.model.Usuario;
import cl.grano.backend.repository.RolRepository;
import cl.grano.backend.repository.UsuarioRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Crea los roles y vincula las cuentas existentes en el primer servicio que arranca.
@Component
@Order(1)
@ConditionalOnExpression("'${grano.api:general}' == 'general'")
public class RolesInicialesConfig implements CommandLineRunner {
  private final RolRepository roles;
  private final UsuarioRepository usuarios;

  public RolesInicialesConfig(RolRepository roles, UsuarioRepository usuarios) {
    this.roles = roles;
    this.usuarios = usuarios;
  }

  @Override
  @Transactional
  public void run(String... argumentos) {
    for (String nombre : List.of("admin", "vendedor", "comprador")) {
      roles.findByNombre(nombre).orElseGet(() -> roles.save(new Rol(nombre)));
    }

    for (Usuario usuario : usuarios.findAll()) {
      String nombreRol = List.of("admin", "vendedor", "comprador").contains(usuario.rol)
          ? usuario.rol : "comprador";
      Rol rol = roles.findByNombre(nombreRol).orElseThrow();
      if (usuario.roles.isEmpty() || !usuario.roles.iterator().next().nombre.equals(nombreRol)) {
        usuario.asignarRol(rol);
        usuarios.save(usuario);
      }
    }
  }
}
