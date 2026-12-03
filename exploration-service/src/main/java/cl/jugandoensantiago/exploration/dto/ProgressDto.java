package cl.jugandoensantiago.exploration.dto;
public record ProgressDto(Long userId,int totalPoints,int qrCount,int videoCount,
 int selfieCount,int discoveredLocations) {}