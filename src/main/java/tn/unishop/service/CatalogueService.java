package tn.unishop.service;

import tn.unishop.domain.Produit;
import java.util.List;

/** Cas d'utilisation du catalogue. */
public interface CatalogueService {
    List<Produit> listerProduits();
    List<Produit> rechercher(String terme);
    /** @throws tn.unishop.exception.RessourceIntrouvableException si le produit n'existe pas */
    Produit obtenirProduit(int id);
    Disponibilite verifierDisponibilite(int produitId, int quantite);
    Produit creerProduit(Produit produit);
    Produit modifierProduit(int id, Produit produit);

    record Disponibilite(int produitId, String nom, int quantiteDemandee, int stock, boolean disponible) { }
}
