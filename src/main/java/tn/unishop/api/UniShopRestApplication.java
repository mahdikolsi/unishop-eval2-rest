package tn.unishop.api;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.ServerProperties;
import tn.unishop.api.provider.CorsFilter;
import tn.unishop.api.provider.ExceptionMappers;
import tn.unishop.api.provider.JacksonConfig;
import tn.unishop.config.AppContext;
import tn.unishop.service.CatalogueService;
import tn.unishop.service.CommandeService;

/**
 * Point d'entrée de l'API REST (/api/*), détecté automatiquement par Jersey (Servlet 6 pluggability).
 * Les ressources reçoivent leurs services par constructeur : en test, on injecte des doublures.
 */
@ApplicationPath("/api")
public class UniShopRestApplication extends ResourceConfig {

    public UniShopRestApplication() {
        this(AppContext.get().catalogueService(), AppContext.get().commandeService());
    }

    public UniShopRestApplication(CatalogueService catalogue, CommandeService commandes) {
        register(new ProduitResource(catalogue));
        register(new CommandeResource(commandes));
        register(HealthResource.class);
        register(JacksonFeature.withoutExceptionMappers());
        register(JacksonConfig.class);
        register(ExceptionMappers.UniShopMapper.class);
        register(ExceptionMappers.JsonMapper.class);
        register(ExceptionMappers.FallbackMapper.class);
        register(CorsFilter.class);
        property(ServerProperties.RESPONSE_SET_STATUS_OVER_SEND_ERROR, true);
        property(ServerProperties.BV_SEND_ERROR_IN_RESPONSE, true);
    }
}
