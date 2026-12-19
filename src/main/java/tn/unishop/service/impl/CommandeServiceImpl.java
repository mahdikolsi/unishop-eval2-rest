package tn.unishop.service.impl;

import tn.unishop.domain.Commande;
import tn.unishop.domain.NouvelleCommande;
import tn.unishop.domain.StatutCommande;
import tn.unishop.exception.RessourceIntrouvableException;
import tn.unishop.exception.TransitionInvalideException;
import tn.unishop.exception.ValidationException;
import tn.unishop.repository.CommandeRepository;
import tn.unishop.repository.ProduitRepository;
import tn.unishop.service.CommandeService;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class CommandeServiceImpl implements CommandeService {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    public static final int QUANTITE_MAX_PAR_LIGNE = 1000;

    private final CommandeRepository commandes;
    private final ProduitRepository produits;

    public CommandeServiceImpl(CommandeRepository commandes, ProduitRepository produits) {
        this.commandes = commandes;
        this.produits = produits;
    }

    @Override public Commande passerCommande(NouvelleCommande demande) {
        valider(demande);
        return commandes.creer(demande);
    }

    @Override public Commande obtenirCommande(int id) {
        return commandes.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Commande " + id + " introuvable."));
    }

    @Override public List<Commande> listerCommandes() { return commandes.findAll(); }

    @Override public Commande changerStatut(int id, StatutCommande nouveau) {
        if (nouveau == null) throw new ValidationException("Statut cible obligatoire.");
        Commande cmd = obtenirCommande(id);
        StatutCommande actuel = cmd.getStatut();
        if (actuel == nouveau) return cmd; // idempotent : utile si l'orchestrateur rejoue un appel
        if (!actuel.peutPasserA(nouveau))
            throw new TransitionInvalideException("Transition " + actuel + " -> " + nouveau + " interdite pour la commande " + id
                    + " (possibles : " + actuel.suivantsPossibles() + ").");
        boolean ok = commandes.changerStatut(id, actuel, nouveau, nouveau == StatutCommande.ANNULEE);
        if (!ok) throw new TransitionInvalideException("La commande " + id + " a été modifiée entre-temps, veuillez réessayer.");
        return obtenirCommande(id);
    }

    private void valider(NouvelleCommande d) {
        if (d == null) throw new ValidationException("Demande de commande manquante.");
        if (d.nomClient() == null || d.nomClient().isBlank() || d.nomClient().trim().length() > 120)
            throw new ValidationException("Veuillez saisir un nom (120 caractères max).");
        if (d.emailClient() == null || d.emailClient().trim().length() > 180 || !EMAIL.matcher(d.emailClient().trim()).matches())
            throw new ValidationException("Veuillez saisir une adresse e-mail valide.");
        if (d.lignes() == null || d.lignes().isEmpty())
            throw new ValidationException("La commande doit contenir au moins une ligne.");
        Set<Integer> vus = new HashSet<>();
        for (NouvelleCommande.Ligne l : d.lignes()) {
            if (l == null) throw new ValidationException("Ligne de commande vide.");
            if (l.quantite() < 1 || l.quantite() > QUANTITE_MAX_PAR_LIGNE)
                throw new ValidationException("La quantité doit être comprise entre 1 et " + QUANTITE_MAX_PAR_LIGNE + ".");
            if (!vus.add(l.produitId()))
                throw new ValidationException("Le produit " + l.produitId() + " apparaît plusieurs fois dans la commande.");
            if (produits.findById(l.produitId()).isEmpty())
                throw new RessourceIntrouvableException("Produit " + l.produitId() + " introuvable.");
        }
    }
}
