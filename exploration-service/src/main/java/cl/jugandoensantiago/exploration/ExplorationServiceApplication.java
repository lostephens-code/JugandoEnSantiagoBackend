package cl.jugandoensantiago.exploration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
/** Mantiene el mapa, los escaneos QR y las recompensas por jugador. */
@SpringBootApplication(scanBasePackages={"cl.jugandoensantiago.exploration","cl.jugandoensantiago.shared"})
@EnableDiscoveryClient
@EnableFeignClients
public class ExplorationServiceApplication {
 public static void main(String[] args){SpringApplication.run(ExplorationServiceApplication.class,args);}
}