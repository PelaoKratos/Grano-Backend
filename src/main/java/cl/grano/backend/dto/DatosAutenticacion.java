package cl.grano.backend.dto;

import cl.grano.backend.dto.DatosCuenta.Publico;

// Estos objetos definen los datos que recibe o devuelve la API.
public record DatosAutenticacion(String token, Publico usuario) {}
