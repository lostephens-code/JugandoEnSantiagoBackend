package cl.jugandoensantiago.identity.domain;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AccountRepository extends JpaRepository<Account,Long> {
 Optional<Account> findByEmailIgnoreCase(String email);
 Optional<Account> findByNameIgnoreCase(String name);
 boolean existsByEmailIgnoreCase(String email);
}