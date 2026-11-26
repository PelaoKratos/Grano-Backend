package cl.grano.backend.config;

import javax.sql.DataSource;
import org.springframework.context.annotation.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.*;
import org.springframework.session.jdbc.config.annotation.web.http.EnableJdbcHttpSession;

// Las cuatro APIs leen la misma sesión. El navegador mantiene una sola cookie.
@Configuration
@Profile("distribuido")
@EnableJdbcHttpSession(maxInactiveIntervalInSeconds = 1800)
public class SesionesCompartidasConfig {
  @Bean
  DataSourceInitializer tablasSesiones(DataSource datos) {
    DataSourceInitializer inicializador = new DataSourceInitializer();
    inicializador.setDataSource(datos);
    inicializador.setDatabasePopulator(new ResourceDatabasePopulator(new ClassPathResource("sesiones-postgres.sql")));
    return inicializador;
  }
}
