package tn.unishop.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.client.Entity;
import jakarta.ws.rs.core.Application;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.glassfish.jersey.test.JerseyTest;
import org.glassfish.jersey.test.TestProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.unishop.service.impl.CatalogueServiceImpl;
import tn.unishop.service.impl.CommandeServiceImpl;
import tn.unishop.support.InMemoryRepositories;
import static org.junit.jupiter.api.Assertions.*;

/** Tests de la couche REST (routage, codes HTTP, JSON, mappers d'erreurs) sur un conteneur Jersey en mémoire. */
class RestApiTest extends JerseyTest {
    private static final ObjectMapper JSON = new ObjectMapper();

    @Override protected Application configure() {
        forceSet(TestProperties.CONTAINER_PORT, "0");
        InMemoryRepositories r = InMemoryRepositories.avecJeuDeDonnees();
        return new UniShopRestApplication(new CatalogueServiceImpl(r.produits), new CommandeServiceImpl(r.commandes, r.produits));
    }

    @BeforeEach @Override public void setUp() throws Exception { super.setUp(); }
    @AfterEach @Override public void tearDown() throws Exception { super.tearDown(); }

    private static JsonNode body(Response r) throws Exception { return JSON.readTree(r.readEntity(String.class)); }

    private Response post(String path, String json) {
        return target(path).request(MediaType.APPLICATION_JSON).post(Entity.entity(json, MediaType.APPLICATION_JSON));
    }
    private Response put(String path, String json) {
        return target(path).request(MediaType.APPLICATION_JSON).put(Entity.entity(json, MediaType.APPLICATION_JSON));
    }

    @Test void getProduits() throws Exception {
        Response r = target("produits").request().get();
        assertEquals(200, r.getStatus());
        assertEquals(3, body(r).size());
        assertEquals(2, body(target("produits").queryParam("q", "Accessoires").request().get()).size());
    }

    @Test void getProduitInconnuRenvoie404Json() throws Exception {
        Response r = target("produits/99").request().get();
        assertEquals(404, r.getStatus());
        JsonNode e = body(r);
        assertEquals("RESSOURCE_INTROUVABLE", e.get("code").asText());
        assertEquals("/produits/99", e.get("path").asText());
    }

    @Test void routeInexistanteRenvoie404AuFormatJson() throws Exception {
        Response r = target("produits/abc").request().get();
        assertEquals(404, r.getStatus());
        assertEquals("HTTP_404", body(r).get("code").asText());
    }

    @Test void disponibilite() throws Exception {
        JsonNode d = body(target("produits/3/disponibilite").queryParam("quantite", 5).request().get());
        assertFalse(d.get("disponible").asBoolean());
        assertEquals(2, d.get("stock").asInt());
    }

    @Test void creerProduitRenvoie201EtLocation() throws Exception {
        Response r = post("produits", "{\"nom\":\"Webcam\",\"description\":\"HD\",\"prix\":89.9,\"categorie\":\"Accessoires\",\"stock\":5}");
        assertEquals(201, r.getStatus());
        assertTrue(r.getLocation().toString().endsWith("/produits/4"));
        assertEquals(4, body(r).get("id").asInt());
    }

    @Test void produitInvalideRenvoie400() throws Exception {
        Response r = post("produits", "{\"nom\":\"\",\"prix\":-1,\"categorie\":\"A\",\"stock\":1}");
        assertEquals(400, r.getStatus());
        assertEquals("VALIDATION", body(r).get("code").asText());
    }

    @Test void jsonMalformeOuChampInconnuRenvoie400() throws Exception {
        assertEquals("JSON_INVALIDE", body(post("produits", "{\"nom\": ")).get("code").asText());
        assertEquals(400, post("produits", "{\"nomm\":\"x\"}").getStatus());
    }

    @Test void passerCommandeRenvoie201() throws Exception {
        Response r = post("commandes", "{\"client\":{\"nom\":\"Amira\",\"email\":\"amira@insat.tn\"},\"lignes\":[{\"produitId\":2,\"quantite\":2}]}");
        assertEquals(201, r.getStatus());
        JsonNode c = body(r);
        assertEquals("EN_ATTENTE", c.get("statut").asText());
        assertEquals(99.80, c.get("montantTotal").asDouble(), 0.001);
        assertEquals("Souris sans fil", c.get("lignes").get(0).get("produit").asText());
        assertEquals("2026-12-19T10:00:00", c.get("dateCommande").asText(), "date au format ISO-8601");
        assertEquals(38, body(target("produits/2").request().get()).get("stock").asInt());
    }

    @Test void stockInsuffisantRenvoie409() throws Exception {
        Response r = post("commandes", "{\"client\":{\"nom\":\"A\",\"email\":\"a@b.tn\"},\"lignes\":[{\"produitId\":3,\"quantite\":10}]}");
        assertEquals(409, r.getStatus());
        assertEquals("STOCK_INSUFFISANT", body(r).get("code").asText());
    }

    @Test void cycleDeVieDuStatut() throws Exception {
        post("commandes", "{\"client\":{\"nom\":\"A\",\"email\":\"a@b.tn\"},\"lignes\":[{\"produitId\":3,\"quantite\":2}]}");
        assertEquals("VALIDEE", body(put("commandes/1/statut", "{\"statut\":\"validee\"}")).get("statut").asText());
        assertEquals("ANNULEE", body(put("commandes/1/statut", "{\"statut\":\"ANNULEE\"}")).get("statut").asText());
        assertEquals(2, body(target("produits/3").request().get()).get("stock").asInt(), "stock réintégré");
        Response r = put("commandes/1/statut", "{\"statut\":\"EXPEDIEE\"}");
        assertEquals(409, r.getStatus());
        assertEquals("TRANSITION_INVALIDE", body(r).get("code").asText());
        assertEquals(400, put("commandes/1/statut", "{\"statut\":\"PERDUE\"}").getStatus());
    }

    @Test void listeEtDetailDesCommandes() throws Exception {
        post("commandes", "{\"client\":{\"nom\":\"A\",\"email\":\"a@b.tn\"},\"lignes\":[{\"produitId\":1,\"quantite\":1}]}");
        assertEquals(1, body(target("commandes").request().get()).size());
        assertEquals("a@b.tn", body(target("commandes/1").request().get()).get("client").get("email").asText());
        assertEquals(404, target("commandes/5").request().get().getStatus());
    }

    @Test void health() throws Exception {
        assertEquals("UP", body(target("health").request().get()).get("status").asText());
    }

    @Test void enTetesCors() {
        assertEquals("*", target("health").request().get().getHeaderString("Access-Control-Allow-Origin"));
    }
}
