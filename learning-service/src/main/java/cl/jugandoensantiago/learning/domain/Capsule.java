package cl.jugandoensantiago.learning.domain;
import jakarta.persistence.*;
/** Cápsula breve vinculada a un punto de Santiago y un tema de IA. */
@Entity @Table(name="learning_capsules")
public class Capsule {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=80) private String locationId;
 @Column(nullable=false,length=80) private String topicId;
 @Column(nullable=false,length=140) private String title;
 @Column(nullable=false,length=100) private String author;
 @Column(nullable=false,length=500) private String description;
 @Column(nullable=false,length=700) private String videoUrl;
 @Column(nullable=false) private boolean publicAllowed;
 @Column(nullable=false) private boolean standardIntro;
 protected Capsule() {}
 public Capsule(String locationId,String topicId,String title,String author,String description,String videoUrl,boolean publicAllowed,boolean standardIntro){
  this.locationId=locationId;this.topicId=topicId;this.title=title;this.author=author;this.description=description;this.videoUrl=videoUrl;this.publicAllowed=publicAllowed;this.standardIntro=standardIntro;
 }
 public Long getId(){return id;} public String getLocationId(){return locationId;} public String getTopicId(){return topicId;}
 public String getTitle(){return title;} public String getAuthor(){return author;} public String getDescription(){return description;}
 public String getVideoUrl(){return videoUrl;} public boolean isPublicAllowed(){return publicAllowed;} public boolean isStandardIntro(){return standardIntro;}
}