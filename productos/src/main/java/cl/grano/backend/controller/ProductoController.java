package cl.grano.backend.controller;

import cl.grano.backend.model.Producto;
import cl.grano.backend.dto.DatosStock;
import cl.grano.backend.service.ProductoService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/productos", "/api/v1/productos"})
// Convierte solicitudes HTTP de productos en llamadas al servicio.
public class ProductoController {
  private final ProductoService servicio;
  private final cl.grano.backend.service.InventarioService inventario;

  public ProductoController(ProductoService servicio, cl.grano.backend.service.InventarioService inventario) {
    this.inventario = inventario;
    this.servicio = servicio;
  }

  @GetMapping("/movimientos")
  public List<cl.grano.backend.model.MovimientoStock> movimientos() { return inventario.listar(); }

  // Devuelve el catálogo para mostrarlo en la tienda.
  @GetMapping
  public List<Producto> listar() { return servicio.listar(); }

  @GetMapping("/mas-vendidos")
  public List<Producto> masVendidos() { return servicio.masVendidos(); }

  @GetMapping("/{id}")
  public Producto obtener(@PathVariable String id) { return servicio.obtener(id); }

  // Crea un producto y devuelve la ID generada por el backend.
  @PostMapping
  public ResponseEntity<Producto> crear(@Valid @RequestBody Producto datos) {
    Producto producto = servicio.crear(datos);
    return ResponseEntity.created(URI.create("/api/productos/" + producto.getId())).body(producto);
  }

  // Actualiza los datos de un producto existente.
  @PutMapping("/{id}")
  public Producto actualizar(@PathVariable String id, @Valid @RequestBody Producto datos) {
    return servicio.actualizar(id, datos);
  }

  // Permite al vendedor cambiar solo el stock, sin editar el resto del producto.
  @PatchMapping("/{id}/stock")
  public Producto actualizarStock(@PathVariable String id, @Valid @RequestBody DatosStock datos) {
    return servicio.actualizarStock(id, datos.stock());
  }

  // Elimina el producto indicado si existe.
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> eliminar(@PathVariable String id) {
    servicio.eliminar(id);
    return ResponseEntity.noContent().build();
  }
}
