package tn.unishop.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tn.unishop.config.AppContext;
import tn.unishop.service.CatalogueService;
import tn.unishop.service.CommandeService;
import java.io.IOException;

/** Contrôleur Web de base : récupère les services et factorise le rendu des vues. */
abstract class BaseServlet extends HttpServlet {
    protected CatalogueService catalogue;
    protected CommandeService commandes;

    @Override public void init() {
        AppContext ctx = AppContext.get();
        this.catalogue = ctx.catalogueService();
        this.commandes = ctx.commandeService();
    }

    protected void render(String vue, HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/views/" + vue + ".jsp").forward(req, resp);
    }

    protected static Integer parseId(String value) {
        try { return Integer.valueOf(value); } catch (NumberFormatException e) { return null; }
    }
}
