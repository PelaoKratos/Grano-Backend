package cl.grano.backend.repository;

import cl.grano.backend.model.Rol;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data usa este repositorio para consultar y guardar registros.
public interface RolRepository extends JpaRepository<Rol, Long> {
  Optional<Rol> findByNombre(String nombre);
}
