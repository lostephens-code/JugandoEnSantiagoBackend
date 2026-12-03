package cl.jugandoensantiago.exploration.dto;
public record RewardResponse(String locationId,String action,boolean firstTime,
 int pointsAwarded,int totalPoints,String message) {}