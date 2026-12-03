package cl.jugandoensantiago.exploration.dto;
import jakarta.validation.constraints.*;
/** Datos que el administrador puede registrar para un nuevo QR georreferenciado. */
public record CreateLocationRequest(@NotBlank @Size(max=80) String id,
 @NotBlank @Pattern(regexp="[A-Za-z0-9-]{4,48}") String codigoQr,
 @NotBlank @Size(max=120) String nombre,@NotBlank @Size(max=100) String barrio,
 @NotBlank @Size(max=600) String descripcion,@NotBlank @Size(max=80) String categoria,
 @DecimalMin("-90.0") @DecimalMax("90.0") double latitud,
 @DecimalMin("-180.0") @DecimalMax("180.0") double longitud,
 boolean turistico,@NotBlank @Size(max=120) String videoTitulo,
 @NotBlank @Size(max=700) String videoUrl) {}