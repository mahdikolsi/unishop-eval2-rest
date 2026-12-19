package tn.unishop.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Page d'erreur unique (déclarée dans web.xml) : plus de trace technique exposée à l'utilisateur. */
@WebServlet("/erreur")
public class ErreurServlet extends BaseServlet {
    @Override public void init() { /* pas de dépendance aux services : doit fonctionner même si la base est indisponible */ }

    @Override protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Object code = req.getAttribute("jakarta.servlet.error.status_code");
        Object message = req.getAttribute("jakarta.servlet.error.message");
        Throwable ex = (Throwable) req.getAttribute("jakarta.servlet.error.exception");
        if (ex != null) log("Erreur non gérée sur " + req.getAttribute("jakarta.servlet.error.request_uri"), ex);
        req.setAttribute("code", code == null ? 500 : code);
        req.setAttribute("message", ex != null ? "Le service est momentanément indisponible." : message);
        render("erreur", req, resp);
    }
}
