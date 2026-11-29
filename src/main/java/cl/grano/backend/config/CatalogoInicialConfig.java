package cl.grano.backend.config;
import cl.grano.backend.service.CatalogoInicialService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;

@Configuration
@Profile("!test")
@ConditionalOnExpression("'${grano.api:general}' == 'general'")
public class CatalogoInicialConfig {
  @Bean
  // Cargamos el catálogo de ejemplo una sola vez al iniciar.
  ApplicationRunner cargarCatalogoGrano(CatalogoInicialService servicio) { return argumentos -> servicio.cargar(); }
}
