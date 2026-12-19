package tn.unishop.api.dto;

import tn.unishop.domain.NouvelleCommande;
import java.util.List;

/**
 * Corps de POST /api/commandes :
 * { "client": {"nom": "...", "email": "..."}, "lignes": [ {"produitId": 1, "quantite": 2} ] }
 */
public record CommandeRequest(ClientDTO client, List<LigneRequest> lignes) {
    public record ClientDTO(String nom, String email) { }
    public record LigneRequest(Integer produitId, Integer quantite) { }

    public NouvelleCommande toDomain() {
        List<NouvelleCommande.Ligne> ls = lignes == null ? List.of() : lignes.stream()
                .map(l -> l == null ? null : new NouvelleCommande.Ligne(
                        l.produitId() == null ? 0 : l.produitId(), l.quantite() == null ? 0 : l.quantite()))
                .toList();
        return new NouvelleCommande(client == null ? null : client.nom(), client == null ? null : client.email(), ls);
    }
}
