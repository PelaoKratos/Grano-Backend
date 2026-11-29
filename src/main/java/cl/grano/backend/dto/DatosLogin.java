package cl.grano.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

// Estos objetos definen los datos que recibe o devuelve la API.
public record DatosLogin(@NotBlank @Email String correo, @NotBlank String contrasena) {}
