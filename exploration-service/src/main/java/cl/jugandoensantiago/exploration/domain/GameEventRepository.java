package cl.jugandoensantiago.exploration.domain;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface GameEventRepository extends JpaRepository<GameEvent, Long> {
    boolean existsByUserIdAndLocationIdAndType(Long userId, String locationId, String type);
    List<GameEvent> findAllByUserId(Long userId);
    List<GameEvent> findAllByUserIdOrderByOccurredAtDesc(Long userId);
}