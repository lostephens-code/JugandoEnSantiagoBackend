package cl.jugandoensantiago.exploration.dto;
import java.util.List;
/** Resultado idempotente de un QR con las cápsulas que se pudieron encontrar. */
public record ScanResponse(LocationDto location,boolean firstVisit,int pointsAwarded,
 int totalPoints,List<CapsuleDto> capsules,String message) {}