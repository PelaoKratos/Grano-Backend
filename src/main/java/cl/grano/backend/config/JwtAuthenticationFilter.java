package cl.grano.backend.config;

import cl.grano.backend.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

// Lee el Bearer token y reconstruye la cuenta usando sus permisos actuales.
public class JwtAuthenticationFilter extends OncePerRequestFilter {
  private final JwtService tokens;
  private final UsuarioRepository usuarios;

  public JwtAuthenticationFilter(JwtService tokens, UsuarioRepository usuarios) {
    this.tokens = tokens;
    this.usuarios = usuarios;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta,
      FilterChain cadena) throws ServletException, IOException {
    String encabezado = peticion.getHeader("Authorization");
    if (encabezado != null && encabezado.startsWith("Bearer ")) {
      try {
        Claims datos = tokens.leer(encabezado.substring(7));
        var usuario = usuarios.findByCorreo(datos.getSubject()).orElse(null);
        Number version = datos.get("version", Number.class);
        if (usuario == null || !usuario.activo || version == null || version.intValue() != usuario.versionSesion) {
          SeguridadConfig.responder(respuesta, 401, "Tu token venció o la cuenta cambió. Inicia sesión nuevamente.");
          return;
        }
        var cuenta = new CuentaAutenticada(usuario);
        var autenticacion = UsernamePasswordAuthenticationToken.authenticated(cuenta, null, cuenta.getAuthorities());
        autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(peticion));
        SecurityContextHolder.getContext().setAuthentication(autenticacion);
      } catch (RuntimeException invalido) {
        SecurityContextHolder.clearContext();
        SeguridadConfig.responder(respuesta, 401, "El token no es válido o ya venció. Inicia sesión nuevamente.");
        return;
      }
    }
    cadena.doFilter(peticion, respuesta);
  }
}
