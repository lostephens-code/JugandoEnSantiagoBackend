package cl.jugandoensantiago.learning.domain;
import jakarta.persistence.*;
/** Asignación de tema a estudiante; identidad y contraseña pertenecen a Identidad. */
@Entity @Table(name="learning_assignments", uniqueConstraints=@UniqueConstraint(columnNames={"studentId","topicId"}))
public class LearningAssignment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long studentId; private String topicId;
 protected LearningAssignment() {}
 public LearningAssignment(Long studentId,String topicId){this.studentId=studentId;this.topicId=topicId;}
 public Long getId(){return id;} public Long getStudentId(){return studentId;} public String getTopicId(){return topicId;}
}