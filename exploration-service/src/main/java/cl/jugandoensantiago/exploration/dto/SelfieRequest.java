package cl.jugandoensantiago.exploration.dto;
import jakarta.validation.constraints.NotBlank;
public record SelfieRequest(@NotBlank String locationId) {}