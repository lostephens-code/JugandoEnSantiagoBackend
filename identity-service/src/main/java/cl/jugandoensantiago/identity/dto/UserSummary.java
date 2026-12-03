package cl.jugandoensantiago.identity.dto;

/** Datos no sensibles que pueden compartirse entre microservicios y con Android. */
public record UserSummary(
        Long id, String name, String email, String role, String phone, String address) {}