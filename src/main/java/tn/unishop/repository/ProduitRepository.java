package tn.unishop.repository;

import tn.unishop.domain.Produit;
import java.util.List;
import java.util.Optional;

/** Port de persistance des produits (interface : l'implémentation JDBC est interchangeable et simulable en test). */
public interface ProduitRepository {
    List<Produit> findAll();
    List<Produit> search(String terme);
    Optional<Produit> findById(int id);
    Produit insert(Produit produit);
    boolean update(Produit produit);
}
