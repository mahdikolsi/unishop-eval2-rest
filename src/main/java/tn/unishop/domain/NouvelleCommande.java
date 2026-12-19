package tn.unishop.domain;

import java.util.List;

/** Demande de création de commande (objet de commande, indépendant du Web et de la base). */
public record NouvelleCommande(String nomClient, String emailClient, List<Ligne> lignes) {
    public record Ligne(int produitId, int quantite) { }

    public static NouvelleCommande unProduit(String nom, String email, int produitId, int quantite) {
        return new NouvelleCommande(nom, email, List.of(new Ligne(produitId, quantite)));
    }
}
