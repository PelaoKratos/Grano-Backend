package cl.grano.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Estos objetos definen los datos que recibe o devuelve la API.
public record DatosStock(@NotNull @Min(0) Integer stock) {}
