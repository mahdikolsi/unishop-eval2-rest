package tn.unishop.config;

import tn.unishop.repository.ConnectionProvider;
import tn.unishop.repository.jdbc.JdbcCommandeRepository;
import tn.unishop.repository.jdbc.JdbcProduitRepository;
import tn.unishop.service.CatalogueService;
import tn.unishop.service.CommandeService;
import tn.unishop.service.impl.CatalogueServiceImpl;
import tn.unishop.service.impl.CommandeServiceImpl;

/**
 * Racine de composition (« composition root ») : seul endroit où les implémentations concrètes sont assemblées.
 * Les servlets et ressources REST ne dépendent que des interfaces de service (injection par constructeur).
 */
public final class AppContext {
    private static volatile AppContext instance;

    private final CatalogueService catalogueService;
    private final CommandeService commandeService;

    private AppContext(ConnectionProvider connections) {
        var produits = new JdbcProduitRepository(connections);
        var commandes = new JdbcCommandeRepository(connections);
        this.catalogueService = new CatalogueServiceImpl(produits);
        this.commandeService = new CommandeServiceImpl(commandes, produits);
    }

    public static AppContext get() {
        AppContext local = instance;
        if (local == null) {
            synchronized (AppContext.class) {
                local = instance;
                if (local == null) instance = local = new AppContext(DatabaseConfig.load().connectionProvider());
            }
        }
        return local;
    }

    public CatalogueService catalogueService() { return catalogueService; }
    public CommandeService commandeService() { return commandeService; }
}
