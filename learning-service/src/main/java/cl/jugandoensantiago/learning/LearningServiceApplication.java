package cl.jugandoensantiago.learning;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
/** Gestiona temas, asignaciones y cápsulas de aprendizaje. */
@SpringBootApplication(scanBasePackages={"cl.jugandoensantiago.learning","cl.jugandoensantiago.shared"})
@EnableDiscoveryClient
@EnableFeignClients
public class LearningServiceApplication {
 public static void main(String[] args){SpringApplication.run(LearningServiceApplication.class,args);}
}