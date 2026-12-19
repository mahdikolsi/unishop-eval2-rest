package tn.unishop.config;

import tn.unishop.repository.ConnectionProvider;
import java.io.IOException;
import java.io.InputStream;
import java.sql.DriverManager;
import java.util.Properties;

/**
 * Configuration externalisée de la base. Ordre de priorité :
 * 1) variables d'environnement UNISHOP_DB_URL / UNISHOP_DB_USER / UNISHOP_DB_PASSWORD,
 * 2) propriétés système -Ddb.url=..., 3) fichier db.properties du classpath.
 * => plus besoin de modifier le WAR pour changer d'environnement (problème identifié à l'évaluation 1).
 */
public final class DatabaseConfig {
    private final String url, user, password;

    private DatabaseConfig(String url, String user, String password) {
        this.url = url; this.user = user; this.password = password;
    }

    public static DatabaseConfig load() {
        Properties file = new Properties();
        try (InputStream in = DatabaseConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) file.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de db.properties impossible", e);
        }
        String url = pick("UNISHOP_DB_URL", "db.url", file);
        String user = pick("UNISHOP_DB_USER", "db.user", file);
        String password = pick("UNISHOP_DB_PASSWORD", "db.password", file);
        if (url == null || user == null)
            throw new IllegalStateException("Configuration base manquante : définir UNISHOP_DB_URL/UNISHOP_DB_USER ou db.properties");
        return new DatabaseConfig(url, user, password == null ? "" : password);
    }

    private static String pick(String env, String key, Properties file) {
        String v = System.getenv(env);
        if (v == null || v.isBlank()) v = System.getProperty(key);
        if (v == null || v.isBlank()) v = file.getProperty(key);
        return v == null ? null : v.trim();
    }

    public ConnectionProvider connectionProvider() {
        // Enregistrement explicite : dans Tomcat, un pilote placé dans WEB-INF/lib n'est pas toujours
        // découvert automatiquement par DriverManager (chargé par le chargeur de classes système).
        try { Class.forName("com.mysql.cj.jdbc.Driver"); } catch (ClassNotFoundException ignored) { }
        return () -> DriverManager.getConnection(url, user, password);
    }

    public String url() { return url; }
}
