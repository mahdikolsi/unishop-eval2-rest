package tn.unishop.service;

import tn.unishop.domain.Commande;
import tn.unishop.domain.NouvelleCommande;
import tn.unishop.domain.StatutCommande;
import java.util.List;

/** Cas d'utilisation des commandes. */
public interface CommandeService {
    Commande passerCommande(NouvelleCommande demande);
    Commande obtenirCommande(int id);
    List<Commande> listerCommandes();
    /** Applique une transition de statut ; l'annulation réintègre le stock. */
    Commande changerStatut(int id, StatutCommande nouveau);
}
