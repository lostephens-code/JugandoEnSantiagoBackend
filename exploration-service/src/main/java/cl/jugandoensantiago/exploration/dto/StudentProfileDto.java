package cl.jugandoensantiago.exploration.dto;
/** Perfil de jugador confirmado por el servicio Identidad. */
public record StudentProfileDto(Long id,String name,String email,String role,String phone,String address) {}