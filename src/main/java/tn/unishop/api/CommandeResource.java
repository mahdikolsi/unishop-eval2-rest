package tn.unishop.api;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import tn.unishop.api.dto.CommandeDTO;
import tn.unishop.api.dto.CommandeRequest;
import tn.unishop.api.dto.StatutRequest;
import tn.unishop.domain.StatutCommande;
import tn.unishop.exception.ValidationException;
import tn.unishop.service.CommandeService;
import java.util.Arrays;
import java.util.List;

@Path("commandes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CommandeResource {
    private final CommandeService commandes;

    public CommandeResource(CommandeService commandes) { this.commandes = commandes; }

    @GET
    public List<CommandeDTO> lister() {
        return commandes.listerCommandes().stream().map(CommandeDTO::of).toList();
    }

    @GET @Path("{id: \\d+}")
    public CommandeDTO obtenir(@PathParam("id") int id) {
        return CommandeDTO.of(commandes.obtenirCommande(id));
    }

    /** POST /api/commandes -> 201 + Location ; 409 STOCK_INSUFFISANT ; 400 VALIDATION ; 404 produit inconnu */
    @POST
    public Response passer(CommandeRequest req, @Context UriInfo uri) {
        if (req == null) throw new ValidationException("Corps de requête manquant.");
        CommandeDTO cree = CommandeDTO.of(commandes.passerCommande(req.toDomain()));
        return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(cree.id())).build()).entity(cree).build();
    }

    /** PUT /api/commandes/1/statut {"statut":"VALIDEE"} ; ANNULEE réintègre le stock ; 409 si transition interdite */
    @PUT @Path("{id: \\d+}/statut")
    public CommandeDTO changerStatut(@PathParam("id") int id, StatutRequest req) {
        if (req == null || req.statut() == null) throw new ValidationException("Champ 'statut' obligatoire.");
        StatutCommande cible;
        try { cible = StatutCommande.valueOf(req.statut().trim().toUpperCase()); }
        catch (IllegalArgumentException e) {
            throw new ValidationException("Statut inconnu : " + req.statut() + ". Valeurs : " + Arrays.toString(StatutCommande.values()));
        }
        return CommandeDTO.of(commandes.changerStatut(id, cible));
    }
}
