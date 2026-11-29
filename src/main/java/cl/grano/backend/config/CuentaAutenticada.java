package cl.grano.backend.config;

import cl.grano.backend.model.Usuario;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

// Esta versión invalida los tokens cuando cambia la clave o los permisos.
public class CuentaAutenticada extends User {
  private static final long serialVersionUID = 1L;
  public final int versionSesion;
  public CuentaAutenticada(Usuario usuario) {
    super(usuario.correo, usuario.contrasenaHash, usuario.activo, true, true, true,
        AuthorityUtils.createAuthorityList(
            (usuario.roles.isEmpty() ? java.util.Set.of(usuario.rol)
                : usuario.roles.stream().map(rol -> rol.nombre).collect(java.util.stream.Collectors.toSet()))
                .stream().map(rol -> "ROLE_" + rol.toUpperCase(java.util.Locale.ROOT)).toArray(String[]::new)));
    versionSesion = usuario.versionSesion;
  }
}
