package cl.grano.backend.model;
import jakarta.persistence.*;
import java.time.Instant;

// Conserva cada cambio aunque después se elimine el producto.
@Entity
@Table(name = "movimientos_stock")
public class MovimientoStock {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public String productoId;
  public String producto;
  public int anterior;
  public int nuevo;
  public String responsable;
  public String motivo;
  public Instant fecha = Instant.now();
}
