package tn.unishop.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tn.unishop.exception.RessourceIntrouvableException;
import java.io.IOException;

@WebServlet("/produit")
public class DetailProduitServlet extends BaseServlet {
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer id = parseId(req.getParameter("id"));
        if (id == null) { resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Identifiant invalide."); return; }
        try {
            req.setAttribute("produit", catalogue.obtenirProduit(id));
            render("detailProduit", req, resp);
        } catch (RessourceIntrouvableException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        }
    }
}
