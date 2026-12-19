package tn.unishop.repository.jdbc;

import tn.unishop.domain.*;
import tn.unishop.exception.RessourceIntrouvableException;
import tn.unishop.exception.StockInsuffisantException;
import tn.unishop.repository.CommandeRepository;
import tn.unishop.repository.ConnectionProvider;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public class JdbcCommandeRepository extends JdbcSupport implements CommandeRepository {

    public JdbcCommandeRepository(ConnectionProvider connections) { super(connections); }

    @Override public Commande creer(NouvelleCommande demande) {
        return inTransaction("Impossible d'enregistrer la commande.", c -> {
            // Verrouillage des produits par id croissant : ordre stable => pas d'interblocage entre commandes concurrentes
            List<NouvelleCommande.Ligne> lignesTriees = new ArrayList<>(demande.lignes());
            lignesTriees.sort(Comparator.comparingInt(NouvelleCommande.Ligne::produitId));
            List<LigneCommande> lignes = new ArrayList<>();
            for (NouvelleCommande.Ligne l : lignesTriees) {
                try (PreparedStatement ps = c.prepareStatement("SELECT nom, prix, stock FROM Produit WHERE id = ? FOR UPDATE")) {
                    ps.setInt(1, l.produitId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new RessourceIntrouvableException("Produit " + l.produitId() + " introuvable.");
                        if (rs.getInt("stock") < l.quantite())
                            throw new StockInsuffisantException("Stock insuffisant pour « " + rs.getString("nom") + " » (disponible : "
                                    + rs.getInt("stock") + ", demandé : " + l.quantite() + ").");
                        lignes.add(new LigneCommande(l.produitId(), rs.getString("nom"), l.quantite(), rs.getBigDecimal("prix")));
                    }
                }
            }
            Commande commande = new Commande();
            commande.setLignes(lignes);
            commande.setMontantTotal(commande.calculerTotal());
            commande.setClientNom(demande.nomClient().trim());
            commande.setClientEmail(demande.emailClient().trim());

            try (PreparedStatement ps = c.prepareStatement("INSERT INTO Client(nom,email) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, commande.getClientNom()); ps.setString(2, commande.getClientEmail()); ps.executeUpdate();
                commande.setClientId(generatedKey(ps));
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO Commande(client_id, montant_total, statut) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, commande.getClientId()); ps.setBigDecimal(2, commande.getMontantTotal());
                ps.setString(3, StatutCommande.EN_ATTENTE.name()); ps.executeUpdate();
                commande.setId(generatedKey(ps));
            }
            try (PreparedStatement ins = c.prepareStatement("INSERT INTO LigneCommande(commande_id, produit_id, quantite, prix_unitaire) VALUES (?,?,?,?)");
                 PreparedStatement upd = c.prepareStatement("UPDATE Produit SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
                for (LigneCommande l : lignes) {
                    ins.setInt(1, commande.getId()); ins.setInt(2, l.getProduitId()); ins.setInt(3, l.getQuantite());
                    ins.setBigDecimal(4, l.getPrixUnitaire()); ins.executeUpdate();
                    upd.setInt(1, l.getQuantite()); upd.setInt(2, l.getProduitId()); upd.setInt(3, l.getQuantite());
                    if (upd.executeUpdate() != 1) throw new StockInsuffisantException("Le stock a changé. Veuillez réessayer.");
                }
            }
            return findById(c, commande.getId()).orElseThrow();
        });
    }

    @Override public Optional<Commande> findById(int id) {
        return query("Impossible de charger la commande.", c -> findById(c, id));
    }

    @Override public List<Commande> findAll() {
        return query("Impossible de charger les commandes.", c -> {
            List<Integer> ids = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM Commande ORDER BY id DESC"); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
            List<Commande> commandes = new ArrayList<>();
            for (int id : ids) findById(c, id).ifPresent(commandes::add);
            return commandes;
        });
    }

    @Override public boolean changerStatut(int id, StatutCommande attendu, StatutCommande nouveau, boolean restituerStock) {
        return inTransaction("Impossible de modifier le statut de la commande.", c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE Commande SET statut = ? WHERE id = ? AND statut = ?")) {
                ps.setString(1, nouveau.name()); ps.setInt(2, id); ps.setString(3, attendu.name());
                if (ps.executeUpdate() != 1) return false;
            }
            if (restituerStock) {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE Produit p JOIN LigneCommande l ON l.produit_id = p.id SET p.stock = p.stock + l.quantite WHERE l.commande_id = ?")) {
                    ps.setInt(1, id); ps.executeUpdate();
                }
            }
            return true;
        });
    }

    private Optional<Commande> findById(Connection c, int id) throws SQLException {
        Commande cmd;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT c.id, c.client_id, c.date_commande, c.statut, c.montant_total, cl.nom, cl.email "
              + "FROM Commande c JOIN Client cl ON cl.id = c.client_id WHERE c.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                cmd = new Commande();
                cmd.setId(rs.getInt("id"));
                cmd.setClientId(rs.getInt("client_id"));
                Timestamp ts = rs.getTimestamp("date_commande");
                cmd.setDateCommande(ts == null ? null : ts.toLocalDateTime());
                cmd.setStatut(StatutCommande.valueOf(rs.getString("statut")));
                cmd.setMontantTotal(rs.getBigDecimal("montant_total"));
                cmd.setClientNom(rs.getString("nom"));
                cmd.setClientEmail(rs.getString("email"));
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT l.produit_id, p.nom, l.quantite, l.prix_unitaire FROM LigneCommande l JOIN Produit p ON p.id = l.produit_id "
              + "WHERE l.commande_id = ? ORDER BY l.produit_id")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<LigneCommande> lignes = new ArrayList<>();
                while (rs.next()) lignes.add(new LigneCommande(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getBigDecimal(4)));
                cmd.setLignes(lignes);
            }
        }
        return Optional.of(cmd);
    }

    private static int generatedKey(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) throw new SQLException("Clé générée absente.");
            return keys.getInt(1);
        }
    }
}
