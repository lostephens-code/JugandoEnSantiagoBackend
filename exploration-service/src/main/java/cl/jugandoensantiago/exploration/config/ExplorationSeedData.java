package cl.jugandoensantiago.exploration.config;

import java.util.List;
import cl.jugandoensantiago.exploration.domain.Location;
import cl.jugandoensantiago.exploration.domain.LocationRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Datos iniciales que permiten recorrer la app sin precargar el mapa desde otra fuente. */
@Configuration
public class ExplorationSeedData {
    private static final List<Location> LOCATIONS = List.of(
            point("plaza-armas", "SCL-PLAZA-001", "Plaza de Armas", "Centro Histórico",
                    "Centro histórico y cultural de Santiago.", "Hito histórico", -33.4372, -70.6506, true),
            point("santa-lucia", "SCL-SANTALUCIA-002", "Cerro Santa Lucía", "Lastarria",
                    "Mirador histórico del centro de Santiago.", "Parque", -33.4378, -70.6417, true),
            point("parque-forestal", "SCL-FORESTAL-003", "Parque Forestal", "Bellavista",
                    "Recorrido verde junto al río Mapocho.", "Parque", -33.4348, -70.6425, true),
            point("la-moneda", "SCL-MONEDA-004", "Palacio de La Moneda", "Centro Histórico",
                    "Edificio cívico emblemático de Chile.", "Arquitectura", -33.4429, -70.6536, true),
            point("museo-bellas-artes", "SCL-MUSEO-005", "Museo de Bellas Artes", "Parque Forestal",
                    "Museo nacional de arte en el Parque Forestal.", "Museo", -33.4350, -70.6434, true),
            point("gam", "SCL-GAM-006", "Centro Cultural GAM", "Lastarria",
                    "Espacio cultural dedicado a las artes y la ciudadanía.", "Cultura", -33.4381, -70.6390, false));

    private static Location point(String id, String qr, String name, String neighborhood,
                                  String description, String category, double lat, double lon, boolean tourist) {
        return new Location(id, qr, name, neighborhood, description, category, lat, lon, tourist,
                "Cápsula de IA en " + name,
                "https://www.youtube.com/results?search_query=inteligencia+artificial");
    }

    @Bean
    ApplicationRunner seedLocations(LocationRepository locations) {
        return args -> LOCATIONS.forEach(point -> {
            if (!locations.existsById(point.getId())) {
                locations.save(point);
            }
        });
    }
}