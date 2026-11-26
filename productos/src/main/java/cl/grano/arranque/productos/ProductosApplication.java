package cl.grano.arranque.productos;

import cl.grano.backend.GranoBackendApplication;
import java.util.Map;
import org.springframework.boot.SpringApplication;

// Cada API arranca en un proceso propio y carga los controladores de su JAR.
public class ProductosApplication {
  public static void main(String[] args) {
    SpringApplication app = new SpringApplication(GranoBackendApplication.class);
    app.setAdditionalProfiles("postgres", "distribuido");
    app.setDefaultProperties(Map.of("grano.api", "productos", "grano.inicializar", "false", "grano.cuentas-demo.enabled", "false"));
    // Las propiedades comunes contienen el puerto del backend anterior.
    app.run(conPuerto(args));
  }

  static String[] conPuerto(String[] args) {
    String[] opciones = java.util.Arrays.copyOf(args, args.length + 1);
    opciones[args.length] = "--server.port=8081";
    return opciones;
  }
}
