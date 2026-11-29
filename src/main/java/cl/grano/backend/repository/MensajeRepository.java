package cl.grano.backend.repository;

import cl.grano.backend.model.Mensaje;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data usa este repositorio para consultar y guardar registros.
public interface MensajeRepository extends JpaRepository<Mensaje, String> {}
