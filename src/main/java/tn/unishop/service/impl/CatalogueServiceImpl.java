package tn.unishop.service.impl;

import tn.unishop.domain.Produit;
import tn.unishop.exception.RessourceIntrouvableException;
import tn.unishop.exception.ValidationException;
import tn.unishop.repository.ProduitRepository;
import tn.unishop.service.CatalogueService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CatalogueServiceImpl implements CatalogueService {
    private final ProduitRepository produits;

    public CatalogueServiceImpl(ProduitRepository produits) { this.produits = produits; }

    @Override public List<Produit> listerProduits() { return produits.findAll(); }

    @Override public List<Produit> rechercher(String terme) {
        if (terme == null || terme.isBlank()) return produits.findAll();
        return produits.search(terme.trim());
    }

    @Override public Produit obtenirProduit(int id) {
        return produits.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Produit " + id + " introuvable."));
    }

    @Override public Disponibilite verifierDisponibilite(int produitId, int quantite) {
        if (quantite < 1) throw new ValidationException("La quantité doit être supérieure à zéro.");
        Produit p = obtenirProduit(produitId);
        return new Disponibilite(p.getId(), p.getNom(), quantite, p.getStock(), p.estDisponible(quantite));
    }

    @Override public Produit creerProduit(Produit produit) {
        valider(produit);
        produit.setId(0);
        return produits.insert(produit);
    }

    @Override public Produit modifierProduit(int id, Produit produit) {
        valider(produit);
        obtenirProduit(id);
        produit.setId(id);
        produits.update(produit);
        return obtenirProduit(id);
    }

    private static void valider(Produit p) {
        List<String> erreurs = new ArrayList<>();
        if (p == null) throw new ValidationException("Corps de requête manquant.");
        if (p.getNom() == null || p.getNom().isBlank() || p.getNom().length() > 120) erreurs.add("nom obligatoire (120 caractères max)");
        if (p.getCategorie() == null || p.getCategorie().isBlank() || p.getCategorie().length() > 80) erreurs.add("catégorie obligatoire (80 caractères max)");
        if (p.getPrix() == null || p.getPrix().compareTo(BigDecimal.ZERO) < 0) erreurs.add("prix positif obligatoire");
        if (p.getStock() < 0) erreurs.add("stock positif ou nul");
        if (!erreurs.isEmpty()) throw new ValidationException("Produit invalide : " + String.join(", ", erreurs) + ".");
    }
}
