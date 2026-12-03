package cl.jugandoensantiago.shared.errors;

import java.time.Instant;

/** Formato uniforme de error que también entiende Android y Postman. */
public record ApiError(Instant timestamp, int status, String error, String message, String path) {}