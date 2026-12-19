package tn.unishop.repository;

import tn.unishop.domain.Commande;
import tn.unishop.domain.NouvelleCommande;
import tn.unishop.domain.StatutCommande;
import java.util.List;
import java.util.Optional;

public interface CommandeRepository {
    /**
     * Enregistre de manière atomique client, commande, lignes et décrément du stock.
     * @throws tn.unishop.exception.StockInsuffisantException si un produit n'a pas le stock suffisant
     * @throws tn.unishop.exception.RessourceIntrouvableException si un produit n'existe pas
     */
    Commande creer(NouvelleCommande demande);
    Optional<Commande> findById(int id);
    List<Commande> findAll();
    /**
     * Change le statut si le statut courant vaut encore {@code attendu} (verrou optimiste).
     * Si {@code restituerStock}, les quantités des lignes sont réintégrées au stock dans la même transaction.
     * @return false si la commande a été modifiée entre-temps
     */
    boolean changerStatut(int id, StatutCommande attendu, StatutCommande nouveau, boolean restituerStock);
}
