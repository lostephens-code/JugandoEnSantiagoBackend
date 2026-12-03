package cl.jugandoensantiago.exploration.web;

import java.util.List;
import cl.jugandoensantiago.exploration.dto.CreateLocationRequest;
import cl.jugandoensantiago.exploration.dto.LocationDto;
import cl.jugandoensantiago.exploration.service.AdventureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Puntos georreferenciados que alimentan el mapa y el generador de QR. */
@RestController
@RequestMapping("/api/locations")
@Tag(name = "Puntos de Santiago")
public class LocationController {
    private final AdventureService adventures;

    public LocationController(AdventureService adventures) {
        this.adventures = adventures;
    }

    @GetMapping
    @Operation(summary = "Listar puntos y ubicaciones QR")
    public List<LocationDto> list() {
        return adventures.listLocations();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Agregar un punto QR georreferenciado")
    public LocationDto create(@Valid @RequestBody CreateLocationRequest request) {
        return adventures.createLocation(request);
    }
}