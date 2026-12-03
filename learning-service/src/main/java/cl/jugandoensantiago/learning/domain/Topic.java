package cl.jugandoensantiago.learning.domain;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
/** Tema educativo disponible para asignar a estudiantes. */
@Entity @Table(name="learning_topics")
public class Topic {
 @Id private String id;
 @Column(nullable=false, unique=true, length=120) private String name;
 @Column(nullable=false, length=500) private String description;
 protected Topic() {}
 public Topic(String id,String name,String description){this.id=id;this.name=name;this.description=description;}
 public String getId(){return id;} public String getName(){return name;} public String getDescription(){return description;}
}