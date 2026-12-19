package tn.unishop.repository;

import java.sql.Connection;
import java.sql.SQLException;

/** Abstraction de la source de connexions : la couche d'accès aux données ne connaît plus la configuration. */
@FunctionalInterface
public interface ConnectionProvider {
    Connection getConnection() throws SQLException;
}
