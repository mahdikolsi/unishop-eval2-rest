package tn.unishop.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.unishop.domain.Produit;
import tn.unishop.exception.RessourceIntrouvableException;
import tn.unishop.exception.ValidationException;
import tn.unishop.service.impl.CatalogueServiceImpl;
import tn.unishop.support.InMemoryRepositories;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class CatalogueServiceImplTest {
    private CatalogueService service;

    @BeforeEach void setUp() { service = new CatalogueServiceImpl(InMemoryRepositories.avecJeuDeDonnees().produits); }

    @Test void listeTousLesProduits() { assertEquals(3, service.listerProduits().size()); }

    @Test void rechercheParCategorieEtParNom() {
        assertEquals(2, service.rechercher("accessoires").size());
        assertEquals(1, service.rechercher("  souris ").size());
    }

    @Test void rechercheVideRenvoieToutLeCatalogue() {
        assertEquals(3, service.rechercher("").size());
        assertEquals(3, service.rechercher(null).size());
    }

    @Test void produitInconnuLeveRessourceIntrouvable() {
        assertThrows(RessourceIntrouvableException.class, () -> service.obtenirProduit(99));
    }

    @Test void disponibiliteSelonLeStock() {
        assertTrue(service.verifierDisponibilite(3, 2).disponible());
        assertFalse(service.verifierDisponibilite(3, 3).disponible());
        assertThrows(ValidationException.class, () -> service.verifierDisponibilite(3, 0));
    }

    @Test void creationValideLesDonnees() {
        Produit invalide = new Produit(0, "", null, new BigDecimal("-1"), "", -5);
        ValidationException e = assertThrows(ValidationException.class, () -> service.creerProduit(invalide));
        assertTrue(e.getMessage().contains("nom obligatoire"));
        assertTrue(e.getMessage().contains("prix positif"));
        Produit cree = service.creerProduit(new Produit(0, "Webcam", "HD", new BigDecimal("89.90"), "Accessoires", 5));
        assertEquals(4, cree.getId());
    }

    @Test void modificationDUnProduitInexistant() {
        Produit p = new Produit(0, "X", null, BigDecimal.ONE, "Y", 1);
        assertThrows(RessourceIntrouvableException.class, () -> service.modifierProduit(42, p));
    }
}
