package cl.jugandoensantiago.exploration.dto;
import java.time.Instant;
import cl.jugandoensantiago.exploration.domain.GameEvent;
public record GameEventDto(Long id,Long userId,String locationId,String type,String title,
 String detail,int points,Instant occurredAt) {
 public static GameEventDto from(GameEvent event){return new GameEventDto(event.getId(),event.getUserId(),
  event.getLocationId(),event.getType(),event.getTitle(),event.getDetail(),event.getPoints(),event.getOccurredAt());}
}