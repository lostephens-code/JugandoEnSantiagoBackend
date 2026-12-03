package cl.jugandoensantiago.exploration.domain;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface LocationRepository extends JpaRepository<Location, String> {
    Optional<Location> findByQrCodeIgnoreCase(String qrCode);
    boolean existsByQrCodeIgnoreCase(String qrCode);
}