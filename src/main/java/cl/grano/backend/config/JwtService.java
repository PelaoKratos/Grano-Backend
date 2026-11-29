package cl.grano.backend.config;

import cl.grano.backend.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Firma y valida los tokens usados por el frontend en las cuatro APIs.
@Service
public class JwtService {
  private final SecretKey llave;
  private final long duracion;

  public JwtService(@Value("${grano.jwt.secret}") String secreto,
      @Value("${grano.jwt.expiration:864000000}") long duracion) {
    if (secreto == null || secreto.isBlank()) {
      throw new IllegalStateException("Configura GRANO_JWT_SECRET antes de iniciar las APIs.");
    }
    try {
      this.llave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secreto));
    } catch (RuntimeException fallo) {
      throw new IllegalStateException("GRANO_JWT_SECRET debe contener al menos 32 bytes en Base64.", fallo);
    }
    this.duracion = duracion;
  }

  // Firmamos el token con la cuenta y su versión de seguridad.
  public String crear(Usuario usuario) {
    Instant ahora = Instant.now();
    List<String> roles = usuario.roles.stream().map(rol -> rol.nombre).toList();
    return Jwts.builder()
        .subject(usuario.correo)
        .claim("roles", roles)
        .claim("version", usuario.versionSesion)
        .issuedAt(Date.from(ahora))
        .expiration(Date.from(ahora.plusMillis(duracion)))
        .signWith(llave)
        .compact();
  }

  // Comprobamos la firma y el vencimiento antes de aceptar el token.
  public Claims leer(String token) {
    return Jwts.parser().verifyWith(llave).build().parseSignedClaims(token).getPayload();
  }
}
