package tn.unishop.api.provider;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

/** Autorise les appels depuis un front-end ou un orchestrateur hébergé sur une autre origine. */
@Provider
public class CorsFilter implements ContainerResponseFilter {
    @Override public void filter(ContainerRequestContext req, ContainerResponseContext resp) {
        resp.getHeaders().putSingle("Access-Control-Allow-Origin", "*");
        resp.getHeaders().putSingle("Access-Control-Allow-Methods", "GET, POST, PUT, OPTIONS");
        resp.getHeaders().putSingle("Access-Control-Allow-Headers", "Content-Type, Accept");
    }
}
