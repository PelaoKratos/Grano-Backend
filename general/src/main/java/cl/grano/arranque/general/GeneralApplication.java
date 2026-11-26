package cl.grano.arranque.general;

import cl.grano.backend.GranoBackendApplication;
import java.util.Map;
import org.springframework.boot.SpringApplication;

// Cada API arranca en un proceso propio y carga los controladores de su JAR.
public class GeneralApplication {
  public static void main(String[] args) {
    SpringApplication app = new SpringApplication(GranoBackendApplication.class);
    app.setAdditionalProfiles("postgres", "distribuido");
    app.setDefaultProperties(Map.of("grano.api", "general"));
    app.run(args);
  }
}
