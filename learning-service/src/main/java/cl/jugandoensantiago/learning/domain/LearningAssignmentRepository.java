package cl.jugandoensantiago.learning.domain;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface LearningAssignmentRepository extends JpaRepository<LearningAssignment,Long> {
 List<LearningAssignment> findAllByStudentId(Long studentId);
 void deleteAllByStudentId(Long studentId);
}