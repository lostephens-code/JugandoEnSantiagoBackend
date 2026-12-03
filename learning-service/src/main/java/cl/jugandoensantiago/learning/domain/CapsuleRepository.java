package cl.jugandoensantiago.learning.domain;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CapsuleRepository extends JpaRepository<Capsule,Long> {
 List<Capsule> findAllByLocationId(String locationId);
}