package cl.grano.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class GranoBackendApplication {
  // Inicia Spring Boot y carga la configuración de la aplicación.
  public static void main(String[] args) {
    SpringApplication.run(GranoBackendApplication.class, args);
  }
}
