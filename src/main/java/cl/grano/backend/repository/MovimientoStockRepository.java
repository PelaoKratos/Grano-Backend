package cl.grano.backend.repository;
import cl.grano.backend.model.MovimientoStock;
import org.springframework.data.jpa.repository.JpaRepository;
// Spring Data usa este repositorio para consultar y guardar registros.
public interface MovimientoStockRepository extends JpaRepository<MovimientoStock, Long> {}
