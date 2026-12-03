package cl.jugandoensantiago.exploration.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record ScanRequest(@NotBlank @Size(max=48) String qrCode) {}