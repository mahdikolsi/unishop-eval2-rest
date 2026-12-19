package tn.unishop.api;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import tn.unishop.api.dto.ProduitDTO;
import tn.unishop.service.CatalogueService;
import java.util.List;

/** Ressource REST « produits ». Contrôleur mince : HTTP <-> DTO <-> service. */
@Path("produits")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProduitResource {
    private final CatalogueService catalogue;

    public ProduitResource(CatalogueService catalogue) { this.catalogue = catalogue; }

    /** GET /api/produits?q=souris */
    @GET
    public List<ProduitDTO> lister(@QueryParam("q") String q) {
        return catalogue.rechercher(q).stream().map(ProduitDTO::of).toList();
    }

    /** GET /api/produits/1 */
    @GET @Path("{id: \\d+}")
    public ProduitDTO obtenir(@PathParam("id") int id) {
        return ProduitDTO.of(catalogue.obtenirProduit(id));
    }

    /** GET /api/produits/1/disponibilite?quantite=3 */
    @GET @Path("{id: \\d+}/disponibilite")
    public CatalogueService.Disponibilite disponibilite(@PathParam("id") int id, @QueryParam("quantite") @DefaultValue("1") int quantite) {
        return catalogue.verifierDisponibilite(id, quantite);
    }

    /** POST /api/produits -> 201 Created + en-tête Location */
    @POST
    public Response creer(ProduitDTO dto, @Context UriInfo uri) {
        var cree = catalogue.creerProduit(dto == null ? null : dto.toEntity());
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(cree.getId())).build())
                .entity(ProduitDTO.of(cree)).build();
    }

    /** PUT /api/produits/1 */
    @PUT @Path("{id: \\d+}")
    public ProduitDTO modifier(@PathParam("id") int id, ProduitDTO dto) {
        return ProduitDTO.of(catalogue.modifierProduit(id, dto == null ? null : dto.toEntity()));
    }
}
