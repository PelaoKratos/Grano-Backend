package cl.grano.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.config.http.SessionCreationPolicy;
import cl.grano.backend.repository.UsuarioRepository;

@Configuration
// Protege las cuatro APIs con tokens y permisos asociados a los roles.
public class SeguridadConfig {
  @Bean
  // Usamos BCrypt para no guardar contraseñas en texto.
  PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

  @Bean
  // Spring se encarga de comprobar las credenciales.
  AuthenticationManager authenticationManager(AuthenticationConfiguration configuracion) throws Exception {
    return configuracion.getAuthenticationManager();
  }

  @Bean
  // Cargamos la cuenta y sus permisos desde la base.
  UserDetailsService cuentas(UsuarioRepository repositorio) {
    return correo -> repositorio.findByCorreo(correo.trim().toLowerCase(Locale.ROOT))
        .map(CuentaAutenticada::new)
        .orElseThrow(() -> new UsernameNotFoundException("Credenciales incorrectas"));
  }

  @Bean
  // Definimos las rutas públicas y los roles permitidos en las demás.
  SecurityFilterChain seguridad(HttpSecurity http, UsuarioRepository repositorio, JwtService tokens,
      @Value("${grano.api:completa}") String api) throws Exception {
    http.cors(Customizer.withDefaults())
        .csrf(csrf -> csrf.disable())
        .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .requestCache(cache -> cache.disable())
        .authorizeHttpRequests(reglas -> reglas
            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
            .requestMatchers(peticion -> !rutaPropia(api, peticion.getServletPath())).denyAll()
            .requestMatchers(HttpMethod.GET, "/api/categorias", "/api/categorias/**", "/api/v1/categorias", "/api/v1/categorias/**").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/mensajes", "/api/v1/mensajes").permitAll()
            .requestMatchers("/api/categorias", "/api/categorias/**", "/api/v1/categorias", "/api/v1/categorias/**", "/api/mensajes", "/api/mensajes/**", "/api/v1/mensajes", "/api/v1/mensajes/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/pedidos/venta", "/api/v1/pedidos/venta").hasAnyRole("ADMIN", "VENDEDOR")
            .requestMatchers(HttpMethod.POST, "/api/pedidos", "/api/v1/pedidos").hasRole("COMPRADOR")
            .requestMatchers(HttpMethod.PUT, "/api/pedidos/*/estado", "/api/v1/pedidos/*/estado").hasAnyRole("ADMIN", "VENDEDOR")
            .requestMatchers(HttpMethod.GET, "/api/pedidos", "/api/pedidos/**", "/api/v1/pedidos", "/api/v1/pedidos/**").hasAnyRole("ADMIN", "VENDEDOR", "COMPRADOR")
            .requestMatchers(HttpMethod.GET, "/api/productos/movimientos", "/api/v1/productos/movimientos", "/api/usuarios/buscar", "/api/v1/usuarios/buscar").hasAnyRole("ADMIN", "VENDEDOR")
            .requestMatchers(HttpMethod.PATCH, "/api/productos/*/stock", "/api/v1/productos/*/stock").hasAnyRole("ADMIN", "VENDEDOR")
            .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**", "/api/v1/productos", "/api/v1/productos/**", "/api/auth/csrf", "/api/v1/auth/csrf").permitAll()
            .requestMatchers("/api/auth/login", "/api/auth/registro", "/api/auth/clave", "/api/auth/logout", "/api/v1/auth/login", "/api/v1/auth/registro", "/api/v1/auth/clave", "/api/v1/auth/logout").permitAll()
            .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
            .requestMatchers("/api/productos", "/api/productos/**", "/api/v1/productos", "/api/v1/productos/**", "/api/usuarios", "/api/usuarios/**", "/api/v1/usuarios", "/api/v1/usuarios/**").hasRole("ADMIN")
            .requestMatchers("/api/auth/me", "/api/auth/perfil", "/api/v1/auth/me", "/api/v1/auth/perfil").authenticated()
            .anyRequest().denyAll())
        .exceptionHandling(errores -> errores
            .authenticationEntryPoint((peticion, respuesta, fallo) -> responder(respuesta, 401, "Inicia sesión nuevamente."))
            .accessDeniedHandler((peticion, respuesta, fallo) -> responder(respuesta, 403, "Tu cuenta no tiene permiso para esta acción.")))
        .addFilterBefore(new JwtAuthenticationFilter(tokens, repositorio), UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }

  // Cada proceso atiende solamente sus rutas, también en su versión /api/v1.
  static boolean rutaPropia(String api, String ruta) {
    if (api.equals("completa") || ruta.startsWith("/swagger-ui/") || ruta.startsWith("/v3/api-docs") || ruta.equals("/error")) return true;
    String normalizada = ruta.startsWith("/api/v1/") ? "/api/" + ruta.substring(8) : ruta;
    return switch (api) {
      case "productos" -> recurso(normalizada, "productos");
      case "clientes" -> recurso(normalizada, "usuarios");
      case "pedidos" -> recurso(normalizada, "pedidos");
      case "general" -> recurso(normalizada, "auth") || recurso(normalizada, "categorias") || recurso(normalizada, "mensajes");
      default -> false;
    };
  }

  static boolean recurso(String ruta, String nombre) {
    return ruta.equals("/api/" + nombre) || ruta.startsWith("/api/" + nombre + "/");
  }

  public static void responder(HttpServletResponse respuesta, int estado, String mensaje) throws IOException {
    respuesta.setStatus(estado);
    respuesta.setContentType("application/json;charset=UTF-8");
    new ObjectMapper().writeValue(respuesta.getWriter(), Map.of("mensaje", mensaje));
  }
}
