package tn.unishop.api.dto;

import tn.unishop.domain.Commande;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CommandeDTO(int id, String statut, LocalDateTime dateCommande, BigDecimal montantTotal,
                          Client client, List<Ligne> lignes) {
    public record Client(int id, String nom, String email) { }
    public record Ligne(int produitId, String produit, int quantite, BigDecimal prixUnitaire, BigDecimal sousTotal) { }

    public static CommandeDTO of(Commande c) {
        return new CommandeDTO(c.getId(), c.getStatut().name(), c.getDateCommande(), c.getMontantTotal(),
                new Client(c.getClientId(), c.getClientNom(), c.getClientEmail()),
                c.getLignes().stream().map(l -> new Ligne(l.getProduitId(), l.getProduitNom(), l.getQuantite(),
                        l.getPrixUnitaire(), l.getSousTotal())).toList());
    }
}
