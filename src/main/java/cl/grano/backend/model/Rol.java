package cl.grano.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Guarda los roles disponibles para asignarlos a las cuentas.
@Entity
@Table(name = "roles")
public class Rol {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(nullable = false, unique = true, length = 30)
  public String nombre;

  protected Rol() {}

  public Rol(String nombre) {
    this.nombre = nombre;
  }
}
