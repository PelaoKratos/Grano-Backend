package cl.grano.backend.config;

import cl.grano.backend.dto.DatosCuenta.Publico;
import cl.grano.backend.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
public class SeguridadConfig {
  @Bean
  PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

  @Bean
  UserDetailsService cuentas(UsuarioRepository repositorio) {
    return correo -> {
      var usuario = repositorio.findByCorreo(correo.trim().toLowerCase(Locale.ROOT))
          .orElseThrow(() -> new UsernameNotFoundException("Credenciales incorrectas"));
      return new CuentaAutenticada(usuario);
    };
  }

  @Bean
  SecurityFilterChain seguridad(HttpSecurity http, UsuarioRepository repositorio, ObjectMapper json, @Value("${grano.api:completa}") String api) throws Exception {
    http.cors(Customizer.withDefaults())
        // Conservamos CSRF. React obtiene el token desde /api/auth/csrf antes de escribir.
        .csrf(Customizer.withDefaults())
        .requestCache(cache -> cache.disable())
        .authorizeHttpRequests(reglas -> reglas
            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
            .requestMatchers(peticion -> !rutaPropia(api, peticion.getServletPath())).denyAll()
            .requestMatchers(HttpMethod.GET, "/api/categorias", "/api/categorias/**").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/mensajes").permitAll()
            .requestMatchers("/api/categorias", "/api/categorias/**", "/api/mensajes", "/api/mensajes/**").hasRole("admin")
            .requestMatchers(HttpMethod.POST, "/api/pedidos").hasRole("comprador")
            .requestMatchers(HttpMethod.PUT, "/api/pedidos/*/estado").hasAnyRole("admin", "vendedor")
            .requestMatchers(HttpMethod.GET, "/api/pedidos", "/api/pedidos/**").hasAnyRole("admin", "vendedor", "comprador")
            .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**", "/api/auth/csrf").permitAll()
            .requestMatchers("/api/auth/login", "/api/auth/registro", "/api/auth/clave").permitAll()
            .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
            .requestMatchers("/api/productos", "/api/productos/**", "/api/usuarios", "/api/usuarios/**").hasRole("admin")
            .requestMatchers("/api/auth/me", "/api/auth/perfil").authenticated()
            .anyRequest().denyAll())
        .exceptionHandling(errores -> errores
            .authenticationEntryPoint((peticion, respuesta, fallo) -> responder(respuesta, 401, "Inicia sesión nuevamente."))
            .accessDeniedHandler((peticion, respuesta, fallo) -> responder(respuesta, 403, "No tienes permiso o la sesión de seguridad cambió. Vuelve a intentar.")));
    if (api.equals("general") || api.equals("completa")) http.formLogin(login -> login.loginProcessingUrl("/api/auth/login")
            .usernameParameter("correo").passwordParameter("contrasena")
            .successHandler((peticion, respuesta, autenticacion) -> {
              respuesta.setContentType("application/json;charset=UTF-8");
              json.writeValue(respuesta.getWriter(), Publico.de(repositorio.findByCorreo(autenticacion.getName()).orElseThrow()));
            })
            .failureHandler((peticion, respuesta, fallo) -> responder(respuesta, 401, "Correo o contraseña incorrectos, o cuenta desactivada.")))
        .logout(salir -> salir.logoutUrl("/api/auth/logout")
            .deleteCookies("JSESSIONID", "SESSION")
            .logoutSuccessHandler((peticion, respuesta, autenticacion) -> respuesta.setStatus(204)));
    http.addFilterBefore(new FiltroCuentaActiva(repositorio), AuthorizationFilter.class);
    return http.build();
  }

  static boolean rutaPropia(String api, String ruta) {
    if (api.equals("completa") || ruta.startsWith("/swagger-ui/") || ruta.startsWith("/v3/api-docs") || ruta.equals("/error")) return true;
    return switch (api) {
      case "productos" -> recurso(ruta, "productos");
      case "clientes" -> recurso(ruta, "usuarios");
      case "pedidos" -> recurso(ruta, "pedidos");
      case "general" -> recurso(ruta, "auth") || recurso(ruta, "categorias") || recurso(ruta, "mensajes");
      default -> false;
    };
  }

  static boolean recurso(String ruta, String nombre) {
    return ruta.equals("/api/" + nombre) || ruta.startsWith("/api/" + nombre + "/");
  }

  static void responder(HttpServletResponse respuesta, int estado, String mensaje) throws IOException {
    respuesta.setStatus(estado);
    respuesta.setContentType("application/json;charset=UTF-8");
    new ObjectMapper().writeValue(respuesta.getWriter(), Map.of("mensaje", mensaje));
  }
}
