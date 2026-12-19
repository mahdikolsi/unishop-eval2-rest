package tn.unishop.repository.jdbc;

import tn.unishop.domain.Produit;
import tn.unishop.repository.ConnectionProvider;
import tn.unishop.repository.ProduitRepository;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcProduitRepository extends JdbcSupport implements ProduitRepository {
    private static final String SELECT = "SELECT id, nom, description, prix, categorie, stock FROM Produit";

    public JdbcProduitRepository(ConnectionProvider connections) { super(connections); }

    @Override public List<Produit> findAll() {
        return query("Impossible de charger le catalogue.", c -> {
            try (PreparedStatement ps = c.prepareStatement(SELECT + " ORDER BY nom"); ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        });
    }

    @Override public List<Produit> search(String terme) {
        return query("La recherche a échoué.", c -> {
            try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE nom LIKE ? OR categorie LIKE ? ORDER BY nom")) {
                String pattern = "%" + terme.trim() + "%";
                ps.setString(1, pattern); ps.setString(2, pattern);
                try (ResultSet rs = ps.executeQuery()) { return mapAll(rs); }
            }
        });
    }

    @Override public Optional<Produit> findById(int id) {
        return query("Impossible de charger le produit.", c -> {
            try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(map(rs)) : Optional.empty(); }
            }
        });
    }

    @Override public Produit insert(Produit p) {
        return query("Impossible de créer le produit.", c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Produit(nom, description, prix, categorie, stock) VALUES (?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                bind(ps, p);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) { keys.next(); p.setId(keys.getInt(1)); }
                return p;
            }
        });
    }

    @Override public boolean update(Produit p) {
        return query("Impossible de modifier le produit.", c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE Produit SET nom=?, description=?, prix=?, categorie=?, stock=? WHERE id=?")) {
                bind(ps, p);
                ps.setInt(6, p.getId());
                return ps.executeUpdate() == 1;
            }
        });
    }

    private static void bind(PreparedStatement ps, Produit p) throws SQLException {
        ps.setString(1, p.getNom()); ps.setString(2, p.getDescription()); ps.setBigDecimal(3, p.getPrix());
        ps.setString(4, p.getCategorie()); ps.setInt(5, p.getStock());
    }

    private static List<Produit> mapAll(ResultSet rs) throws SQLException {
        List<Produit> produits = new ArrayList<>();
        while (rs.next()) produits.add(map(rs));
        return produits;
    }

    static Produit map(ResultSet rs) throws SQLException {
        return new Produit(rs.getInt("id"), rs.getString("nom"), rs.getString("description"),
                rs.getBigDecimal("prix"), rs.getString("categorie"), rs.getInt("stock"));
    }
}
