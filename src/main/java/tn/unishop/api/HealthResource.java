package tn.unishop.api;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.time.Instant;
import java.util.Map;

/** Sonde de disponibilité (utilisée par les scripts de déploiement et par l'orchestrateur). */
@Path("health")
public class HealthResource {
    @GET @Produces(MediaType.APPLICATION_JSON)
    public Map<String, Object> health() { return Map.of("status", "UP", "service", "unishop", "timestamp", Instant.now().toString()); }
}
