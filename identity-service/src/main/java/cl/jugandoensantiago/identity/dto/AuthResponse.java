package cl.jugandoensantiago.identity.dto;

/** Respuesta de autenticación con JWT de corta duración y perfil público. */
public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, UserSummary user) {}