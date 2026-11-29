package cl.grano.backend.service;
import cl.grano.backend.model.*;
import cl.grano.backend.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogoInicialService {
  private final ProductoRepository productos;
  private final CategoriaRepository categorias;
  private final MarcaInicialRepository marcas;
  private final CategoriaService servicioCategorias;
  private final ObjectMapper json;
  public CatalogoInicialService(ProductoRepository productos, CategoriaRepository categorias, MarcaInicialRepository marcas, CategoriaService servicioCategorias, ObjectMapper json) {
    this.productos = productos; this.categorias = categorias; this.marcas = marcas; this.servicioCategorias = servicioCategorias; this.json = json;
  }
  // Se carga una sola vez: no reemplaza productos ni repone unidades vendidas.
  @Transactional
  public void cargar() throws java.io.IOException {
    if (marcas.existsById("catalogo-grano-2026-v1")) return;
    servicioCategorias.inicializar();
    if (categorias.findByClave("packs").isEmpty()) {
      Categoria packs = new Categoria(); packs.id = "packs"; packs.clave = "packs"; packs.nombre = "Packs"; categorias.save(packs);
    }
    try (var archivo = new ClassPathResource("catalogo-grano.json").getInputStream()) {
      for (Producto producto : json.readValue(archivo, Producto[].class)) {
        if (!productos.existsById(producto.getId()) && productos.findByNombreIgnoreCase(producto.getNombre()).isEmpty()) productos.save(producto);
      }
    }
    marcas.save(new MarcaInicial("catalogo-grano-2026-v1"));
  }
}
