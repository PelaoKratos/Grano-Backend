package cl.grano.backend.service;

import cl.grano.backend.config.JwtService;
import cl.grano.backend.dto.DatosAutenticacion;
import cl.grano.backend.dto.DatosCuenta.Publico;
import cl.grano.backend.dto.DatosCuenta.Registro;
import cl.grano.backend.model.Usuario;
import cl.grano.backend.repository.UsuarioRepository;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

// Registra y autentica cuentas, y entrega un token firmado para React.
@Service
public class AutenticacionService {
  private final AuthenticationManager autenticacion;
  private final UsuarioService usuarios;
  private final UsuarioRepository repositorio;
  private final JwtService tokens;

  public AutenticacionService(AuthenticationManager autenticacion, UsuarioService usuarios,
      UsuarioRepository repositorio, JwtService tokens) {
    this.autenticacion = autenticacion;
    this.usuarios = usuarios;
    this.repositorio = repositorio;
    this.tokens = tokens;
  }

  // Revisamos las credenciales y entregamos el token para usar las APIs.
  public DatosAutenticacion ingresar(String correo, String clave) {
    try {
      var resultado = autenticacion.authenticate(new UsernamePasswordAuthenticationToken(
          correo.trim().toLowerCase(Locale.ROOT), clave));
      Usuario usuario = repositorio.findByCorreo(resultado.getName()).orElseThrow();
      return new DatosAutenticacion(tokens.crear(usuario), Publico.de(usuario));
    } catch (RuntimeException fallo) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
          "Correo o contraseña incorrectos, o cuenta desactivada.");
    }
  }

  // Creamos el comprador y entregamos su token para entrar de inmediato.
  public DatosAutenticacion registrar(Registro datos) {
    Publico nuevo = usuarios.registrar(datos, false);
    Usuario usuario = repositorio.findById(nuevo.id()).orElseThrow();
    return new DatosAutenticacion(tokens.crear(usuario), nuevo);
  }
}
