package tn.unishop.repository.jdbc;

import tn.unishop.exception.TechniqueException;
import tn.unishop.repository.ConnectionProvider;
import java.sql.Connection;
import java.sql.SQLException;

/** Gestion des transactions JDBC factorisée (évite la duplication commit/rollback dans chaque méthode). */
abstract class JdbcSupport {
    protected final ConnectionProvider connections;

    protected JdbcSupport(ConnectionProvider connections) { this.connections = connections; }

    @FunctionalInterface protected interface SqlWork<T> { T run(Connection c) throws SQLException; }

    protected <T> T query(String erreur, SqlWork<T> work) {
        try (Connection c = connections.getConnection()) {
            return work.run(c);
        } catch (SQLException e) {
            throw new TechniqueException(erreur, e);
        }
    }

    protected <T> T inTransaction(String erreur, SqlWork<T> work) {
        try (Connection c = connections.getConnection()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException r) { e.addSuppressed(r); }
                if (e instanceof RuntimeException re) throw re;
                throw new TechniqueException(erreur, e);
            } finally {
                try { c.setAutoCommit(true); } catch (SQLException ignored) { }
            }
        } catch (SQLException e) {
            throw new TechniqueException(erreur, e);
        }
    }
}
