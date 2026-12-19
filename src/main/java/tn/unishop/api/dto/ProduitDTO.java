package tn.unishop.api.dto;

import tn.unishop.domain.Produit;
import java.math.BigDecimal;

/** Représentation JSON d'un produit (contrat public de l'API, découplé de l'entité). */
public record ProduitDTO(Integer id, String nom, String description, BigDecimal prix, String categorie, Integer stock) {
    public static ProduitDTO of(Produit p) {
        return new ProduitDTO(p.getId(), p.getNom(), p.getDescription(), p.getPrix(), p.getCategorie(), p.getStock());
    }
    public Produit toEntity() {
        return new Produit(id == null ? 0 : id, nom, description, prix, categorie, stock == null ? 0 : stock);
    }
}
