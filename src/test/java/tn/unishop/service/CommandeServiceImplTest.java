package tn.unishop.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.unishop.domain.Commande;
import tn.unishop.domain.NouvelleCommande;
import tn.unishop.domain.StatutCommande;
import tn.unishop.exception.*;
import tn.unishop.service.impl.CommandeServiceImpl;
import tn.unishop.support.InMemoryRepositories;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CommandeServiceImplTest {
    private InMemoryRepositories repos;
    private CommandeService service;

    @BeforeEach void setUp() {
        repos = InMemoryRepositories.avecJeuDeDonnees();
        service = new CommandeServiceImpl(repos.commandes, repos.produits);
    }

    private int stock(int id) { return repos.produits.findById(id).orElseThrow().getStock(); }

    @Test void commandeMultiLignesCalculeLeTotalEtDecrementeLeStock() {
        Commande c = service.passerCommande(new NouvelleCommande("Amira", "amira@insat.tn",
                List.of(new NouvelleCommande.Ligne(2, 2), new NouvelleCommande.Ligne(3, 1))));
        assertEquals(new BigDecimal("168.80"), c.getMontantTotal());
        assertEquals(StatutCommande.EN_ATTENTE, c.getStatut());
        assertEquals(38, stock(2));
        assertEquals(1, stock(3));
    }

    @Test void emailInvalideRefuse() {
        assertThrows(ValidationException.class, () -> service.passerCommande(NouvelleCommande.unProduit("A", "pas-un-email", 1, 1)));
        assertThrows(ValidationException.class, () -> service.passerCommande(NouvelleCommande.unProduit("A", "a b@c.tn", 1, 1)));
    }

    @Test void nomVideOuQuantiteHorsBornesRefuses() {
        assertThrows(ValidationException.class, () -> service.passerCommande(NouvelleCommande.unProduit(" ", "a@b.tn", 1, 1)));
        assertThrows(ValidationException.class, () -> service.passerCommande(NouvelleCommande.unProduit("A", "a@b.tn", 1, 0)));
        assertThrows(ValidationException.class, () -> service.passerCommande(NouvelleCommande.unProduit("A", "a@b.tn", 1, 5000)));
    }

    @Test void produitEnDoubleRefuse() {
        var d = new NouvelleCommande("A", "a@b.tn", List.of(new NouvelleCommande.Ligne(1, 1), new NouvelleCommande.Ligne(1, 2)));
        assertThrows(ValidationException.class, () -> service.passerCommande(d));
    }

    @Test void produitInconnuRefuse() {
        assertThrows(RessourceIntrouvableException.class, () -> service.passerCommande(NouvelleCommande.unProduit("A", "a@b.tn", 99, 1)));
    }

    @Test void stockInsuffisantNeModifieRien() {
        var d = new NouvelleCommande("A", "a@b.tn", List.of(new NouvelleCommande.Ligne(2, 1), new NouvelleCommande.Ligne(3, 10)));
        assertThrows(StockInsuffisantException.class, () -> service.passerCommande(d));
        assertEquals(40, stock(2));
        assertEquals(2, stock(3));
        assertTrue(service.listerCommandes().isEmpty());
    }

    @Test void cycleDeVieValideeExpediee() {
        int id = service.passerCommande(NouvelleCommande.unProduit("A", "a@b.tn", 1, 1)).getId();
        assertEquals(StatutCommande.VALIDEE, service.changerStatut(id, StatutCommande.VALIDEE).getStatut());
        assertEquals(StatutCommande.EXPEDIEE, service.changerStatut(id, StatutCommande.EXPEDIEE).getStatut());
        assertThrows(TransitionInvalideException.class, () -> service.changerStatut(id, StatutCommande.ANNULEE));
    }

    @Test void annulationReintegreLeStock() {
        int id = service.passerCommande(NouvelleCommande.unProduit("A", "a@b.tn", 3, 2)).getId();
        assertEquals(0, stock(3));
        service.changerStatut(id, StatutCommande.ANNULEE);
        assertEquals(2, stock(3));
    }

    @Test void changementDeStatutIdempotent() {
        int id = service.passerCommande(NouvelleCommande.unProduit("A", "a@b.tn", 3, 1)).getId();
        service.changerStatut(id, StatutCommande.ANNULEE);
        service.changerStatut(id, StatutCommande.ANNULEE);
        assertEquals(2, stock(3), "le stock ne doit être réintégré qu'une seule fois");
    }

    @Test void commandeInconnue() {
        assertThrows(RessourceIntrouvableException.class, () -> service.obtenirCommande(7));
    }
}
