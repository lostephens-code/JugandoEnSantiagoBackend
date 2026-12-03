package cl.jugandoensantiago.learning.dto;
/** Contrato reducido que Identidad entrega por Eureka. */
public record UserProfileDto(Long id,String name,String email,String role,String phone,String address) {}