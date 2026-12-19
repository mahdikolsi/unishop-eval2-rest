package tn.unishop.support;

import tn.unishop.domain.*;
import tn.unishop.exception.RessourceIntrouvableException;
import tn.unishop.exception.StockInsuffisantException;
import tn.unishop.repository.CommandeRepository;
import tn.unishop.repository.ProduitRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Doublures en mémoire des ports de persistance : tests rapides, sans base de données. */
public final class InMemoryRepositories {
    public final Produits produits = new Produits();
    public final Commandes commandes = new Commandes(produits);

    public static InMemoryRepositories avecJeuDeDonnees() {
        InMemoryRepositories r = new InMemoryRepositories();
        r.produits.insert(new Produit(0, "Ordinateur portable", "PC", new BigDecimal("1899.00"), "Informatique", 12));
        r.produits.insert(new Produit(0, "Souris sans fil", "Souris", new BigDecimal("49.90"), "Accessoires", 40));
        r.produits.insert(new Produit(0, "Clavier USB", "Clavier", new BigDecimal("69.00"), "Accessoires", 2));
        return r;
    }

    public static final class Produits implements ProduitRepository {
        final Map<Integer, Produit> data = new TreeMap<>();
        final AtomicInteger seq = new AtomicInteger();
        @Override public List<Produit> findAll() { return new ArrayList<>(data.values()); }
        @Override public List<Produit> search(String t) {
            String q = t.toLowerCase();
            return data.values().stream().filter(p -> p.getNom().toLowerCase().contains(q) || p.getCategorie().toLowerCase().contains(q)).toList();
        }
        @Override public Optional<Produit> findById(int id) { return Optional.ofNullable(data.get(id)); }
        @Override public Produit insert(Produit p) { p.setId(seq.incrementAndGet()); data.put(p.getId(), p); return p; }
        @Override public boolean update(Produit p) { return data.replace(p.getId(), p) != null; }
    }

    public static final class Commandes implements CommandeRepository {
        final Map<Integer, Commande> data = new TreeMap<>();
        final AtomicInteger seq = new AtomicInteger();
        private final Produits produits;
        Commandes(Produits produits) { this.produits = produits; }

        @Override public Commande creer(NouvelleCommande d) {
            List<LigneCommande> lignes = new ArrayList<>();
            for (var l : d.lignes()) {
                Produit p = produits.findById(l.produitId()).orElseThrow(() -> new RessourceIntrouvableException("Produit introuvable"));
                if (p.getStock() < l.quantite()) throw new StockInsuffisantException("Stock insuffisant pour « " + p.getNom() + " »");
                lignes.add(new LigneCommande(p.getId(), p.getNom(), l.quantite(), p.getPrix()));
            }
            for (var l : d.lignes()) { Produit p = produits.data.get(l.produitId()); p.setStock(p.getStock() - l.quantite()); }
            Commande c = new Commande();
            c.setId(seq.incrementAndGet()); c.setClientId(c.getId()); c.setClientNom(d.nomClient().trim()); c.setClientEmail(d.emailClient().trim());
            c.setDateCommande(LocalDateTime.of(2026, 12, 19, 10, 0)); c.setLignes(lignes); c.setMontantTotal(c.calculerTotal());
            data.put(c.getId(), c);
            return c;
        }
        @Override public Optional<Commande> findById(int id) { return Optional.ofNullable(data.get(id)); }
        @Override public List<Commande> findAll() { return new ArrayList<>(data.values()); }
        @Override public boolean changerStatut(int id, StatutCommande attendu, StatutCommande nouveau, boolean restituer) {
            Commande c = data.get(id);
            if (c == null || c.getStatut() != attendu) return false;
            c.setStatut(nouveau);
            if (restituer) c.getLignes().forEach(l -> { Produit p = produits.data.get(l.getProduitId()); p.setStock(p.getStock() + l.getQuantite()); });
            return true;
        }
    }
}
