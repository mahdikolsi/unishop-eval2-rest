package tn.unishop.api.provider;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import tn.unishop.api.dto.ErreurDTO;
import tn.unishop.exception.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Traduction centralisée des exceptions métier en réponses HTTP (aucun try/catch dans les ressources). */
public final class ExceptionMappers {
    private static final Logger LOG = Logger.getLogger(ExceptionMappers.class.getName());
    private ExceptionMappers() { }

    static Response erreur(Response.Status status, String code, String message, UriInfo uri) {
        String path = uri == null ? null : "/" + uri.getPath();
        return Response.status(status).type(MediaType.APPLICATION_JSON_TYPE)
                .entity(ErreurDTO.of(status.getStatusCode(), code, message, path)).build();
    }

    @Provider
    public static class UniShopMapper implements ExceptionMapper<UniShopException> {
        @Context UriInfo uri;
        @Override public Response toResponse(UniShopException e) {
            Response.Status status;
            if (e instanceof RessourceIntrouvableException) status = Response.Status.NOT_FOUND;
            else if (e instanceof ValidationException) status = Response.Status.BAD_REQUEST;
            else if (e instanceof StockInsuffisantException || e instanceof TransitionInvalideException) status = Response.Status.CONFLICT;
            else {
                LOG.log(Level.SEVERE, "Erreur technique", e);
                return erreur(Response.Status.INTERNAL_SERVER_ERROR, e.getCode(), "Erreur interne, consulter les journaux du serveur.", uri);
            }
            return erreur(status, e.getCode(), e.getMessage(), uri);
        }
    }

    @Provider
    public static class JsonMapper implements ExceptionMapper<JsonProcessingException> {
        @Context UriInfo uri;
        @Override public Response toResponse(JsonProcessingException e) {
            return erreur(Response.Status.BAD_REQUEST, "JSON_INVALIDE", "Corps JSON invalide : " + e.getOriginalMessage(), uri);
        }
    }

    /** Erreurs JAX-RS (404 de routage, 405, 415...) au même format JSON ; tout le reste => 500 générique. */
    @Provider
    public static class FallbackMapper implements ExceptionMapper<Throwable> {
        @Context UriInfo uri;
        @Override public Response toResponse(Throwable e) {
            if (e instanceof WebApplicationException wae) {
                Response r = wae.getResponse();
                Response.Status s = Response.Status.fromStatusCode(r.getStatus());
                if (s == null) return r;
                return erreur(s, "HTTP_" + r.getStatus(), s.getReasonPhrase(), uri);
            }
            LOG.log(Level.SEVERE, "Erreur inattendue", e);
            return erreur(Response.Status.INTERNAL_SERVER_ERROR, "ERREUR_INTERNE", "Erreur interne.", uri);
        }
    }
}
