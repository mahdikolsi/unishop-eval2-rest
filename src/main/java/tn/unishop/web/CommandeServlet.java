package tn.unishop.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tn.unishop.domain.Commande;
import tn.unishop.domain.NouvelleCommande;
import tn.unishop.exception.RessourceIntrouvableException;
import tn.unishop.exception.StockInsuffisantException;
import tn.unishop.exception.ValidationException;
import java.io.IOException;

/** Contrôleur mince : extraction des paramètres HTTP -> appel du service -> choix de la vue. */
@WebServlet("/commande")
public class CommandeServlet extends BaseServlet {

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer id = parseId(req.getParameter("id"));
        if (id == null) { resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Identifiant invalide."); return; }
        try {
            req.setAttribute("produit", catalogue.obtenirProduit(id));
            render("commande", req, resp);
        } catch (RessourceIntrouvableException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        }
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        Integer produitId = parseId(req.getParameter("produitId"));
        Integer quantite = parseId(req.getParameter("quantite"));
        if (produitId == null || quantite == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Identifiant ou quantité invalide."); return;
        }
        String nom = req.getParameter("nom"), email = req.getParameter("email");
        try {
            Commande commande = commandes.passerCommande(NouvelleCommande.unProduit(nom, email, produitId, quantite));
            req.setAttribute("commande", commande);
            req.setAttribute("commandeId", commande.getId());
            req.setAttribute("nomClient", commande.getClientNom());
            render("confirmation", req, resp);
        } catch (ValidationException | StockInsuffisantException e) {
            req.setAttribute("erreur", e.getMessage());
            req.setAttribute("saisie", new Saisie(nom, email, quantite));
            req.setAttribute("produit", catalogue.obtenirProduit(produitId));
            render("commande", req, resp);
        } catch (RessourceIntrouvableException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        }
    }

    /** Valeurs saisies réaffichées en cas d'erreur (amélioration UX par rapport à la v1). */
    public record Saisie(String nom, String email, int quantite) {
        public String getNom() { return nom; }
        public String getEmail() { return email; }
        public int getQuantite() { return quantite; }
    }
}
