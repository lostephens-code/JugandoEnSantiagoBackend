package cl.jugandoensantiago.identity.dto;

import jakarta.validation.constraints.NotBlank;

/** Acepta el correo o alias de una cuenta y su contraseña. */
public record LoginRequest(@NotBlank String identifier, @NotBlank String password) {}