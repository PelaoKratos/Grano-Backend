package cl.grano.backend.service;

import cl.grano.backend.model.Producto;
import cl.grano.backend.repository.ProductoRepository;
import cl.grano.backend.repository.CategoriaRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ProductoService {
  private final ProductoRepository repositorio;
  private final CategoriaRepository categorias;
  private final InventarioService inventario;
  private final cl.grano.backend.repository.PedidoRepository pedidos;

  public ProductoService(ProductoRepository repositorio, CategoriaRepository categorias, InventarioService inventario, cl.grano.backend.repository.PedidoRepository pedidos) {
    this.pedidos = pedidos;
    this.inventario = inventario;
    this.repositorio = repositorio;
    this.categorias = categorias;
  }

  // Ordena el catálogo por nombre para entregar una lista estable.
  @Transactional(readOnly = true)
  public List<Producto> listar() {
    return repositorio.findAll(Sort.by("nombre"));
  }

  // Ordena por unidades compradas y devuelve solamente datos públicos del producto.
  @Transactional(readOnly = true)
  public List<Producto> masVendidos() {
    java.util.Map<String, Integer> unidades = new java.util.HashMap<>();
    for (var pedido : pedidos.findAll()) for (var linea : pedido.productos) unidades.merge(linea.id, linea.cantidad, Integer::sum);
    return repositorio.findAll().stream().filter(p -> unidades.containsKey(p.getId()))
        .sorted(java.util.Comparator.<Producto>comparingInt(p -> unidades.get(p.getId())).reversed().thenComparing(Producto::getNombre))
        .limit(3).toList();
  }

  // Busca un producto por ID y responde 404 si no existe.
  @Transactional(readOnly = true)
  public Producto obtener(String id) {
    return repositorio.findById(id).orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos este producto."));
  }

  // Valida los datos y crea la ID antes de guardar el producto.
  public Producto crear(Producto datos) {
    validar(datos, null);
    comprobarCategoria(datos.getCategoria());
    Producto producto = new Producto();
    // La ID nueva la decide el servidor, aunque el cliente envíe otra.
    producto.setId("nuevo-" + UUID.randomUUID());
    copiarDatos(datos, producto);
    inventario.registrar(producto, 0, "Ingreso de producto");
    return repositorio.save(producto);
  }

  // Bloquea el registro y aplica los datos validados de edición.
  public Producto actualizar(String id, Producto datos) {
    comprobarCategoria(datos.getCategoria());
    Producto producto = bloquear(id);
    validar(datos, id);
    int anterior = producto.getStock();
    copiarDatos(datos, producto);
    inventario.registrar(producto, anterior, "Edición de producto");
    return repositorio.save(producto);
  }

  // Cambia únicamente el inventario; los demás datos siguen reservados al admin.
  public Producto actualizarStock(String id, Integer stock) {
    Producto producto = bloquear(id);
    if (stock == null || stock < 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El stock debe ser un número entero desde cero.");
    }
    int anterior = producto.getStock();
    producto.setStock(stock);
    inventario.registrar(producto, anterior, "Ajuste de stock");
    return repositorio.save(producto);
  }

  private void comprobarCategoria(String nombre) {
    // Tomamos primero la categoría, igual que al renombrar, para no cruzar bloqueos.
    categorias.bloquearPorNombre(nombre.trim()).orElseThrow(() ->
        new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona una categoría existente y actualiza el catálogo si cambió."));
  }

  // Busca el registro y lo elimina dentro de la transacción.
  public void eliminar(String id) {
    repositorio.delete(bloquear(id));
  }

  private Producto bloquear(String id) {
    return repositorio.bloquear(id).orElseThrow(() ->
        new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos este producto."));
  }

  private void validar(Producto datos, String idActual) {
    Optional<Producto> repetido = repositorio.findByNombreIgnoreCase(datos.getNombre().trim());
    if (repetido.isPresent() && !repetido.get().getId().equals(idActual)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un producto con ese nombre.");
    }
    if (datos.getGaleria().stream().anyMatch(url -> url == null || !(url.startsWith("/catalogo/") || url.startsWith("https://")))) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Las fotos de galería deben usar HTTPS o una ruta /catalogo/.");
    }
    BigDecimal anterior = datos.getPrecioAnterior();
    if (anterior != null && anterior.signum() > 0 && anterior.compareTo(datos.getPrecio()) <= 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
          "El precio anterior debe ser mayor que el precio actual.");
    }
  }

  private void copiarDatos(Producto datos, Producto producto) {
    producto.setGaleria(datos.getGaleria());
    producto.setAdmiteMolienda(datos.isAdmiteMolienda());
    producto.setDestacado(datos.isDestacado());
    producto.setNombre(datos.getNombre().trim());
    producto.setCategoria(datos.getCategoria().trim());
    producto.setDescripcion(datos.getDescripcion().trim());
    producto.setDetalle(datos.getDetalle().trim());
    producto.setNotas(datos.getNotas() == null ? "" : datos.getNotas().trim());
    producto.setImagen(datos.getImagen() == null ? "" : datos.getImagen().trim());
    producto.setPrecio(datos.getPrecio());
    producto.setPrecioAnterior(datos.getPrecioAnterior() != null && datos.getPrecioAnterior().signum() == 0
        ? null : datos.getPrecioAnterior());
    producto.setStock(datos.getStock());
    producto.setCritico(datos.getCritico());
  }
}
