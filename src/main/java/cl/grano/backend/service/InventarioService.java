package cl.grano.backend.service;
import cl.grano.backend.model.*;
import cl.grano.backend.repository.MovimientoStockRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InventarioService {
  private final MovimientoStockRepository movimientos;
  public InventarioService(MovimientoStockRepository movimientos) { this.movimientos = movimientos; }
  // Se ejecuta dentro de la misma transacción que cambia el producto.
  public void registrar(Producto producto, int anterior, String motivo) {
    if (anterior == producto.getStock()) return;
    var movimiento = new MovimientoStock();
    movimiento.productoId = producto.getId(); movimiento.producto = producto.getNombre();
    movimiento.anterior = anterior; movimiento.nuevo = producto.getStock(); movimiento.motivo = motivo;
    var sesion = SecurityContextHolder.getContext().getAuthentication();
    movimiento.responsable = sesion == null ? "Sistema" : sesion.getName();
    movimientos.save(movimiento);
  }
  @Transactional(readOnly = true)
  // Mostramos primero los movimientos más recientes.
  public List<MovimientoStock> listar() { return movimientos.findAll(Sort.by(Sort.Direction.DESC, "fecha")); }
}
