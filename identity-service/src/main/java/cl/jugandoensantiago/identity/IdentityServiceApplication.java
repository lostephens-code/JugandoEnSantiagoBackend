package cl.jugandoensantiago.identity;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
/** Perfiles, autenticación y emisión de tokens de acceso. */
@SpringBootApplication(scanBasePackages={"cl.jugandoensantiago.identity","cl.jugandoensantiago.shared"})
@EnableDiscoveryClient
public class IdentityServiceApplication {
 public static void main(String[] args){SpringApplication.run(IdentityServiceApplication.class,args);}
}