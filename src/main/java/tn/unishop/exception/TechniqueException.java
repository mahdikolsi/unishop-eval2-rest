package tn.unishop.exception;

/** Erreur d'infrastructure (base indisponible, SQL invalide...) : encapsule l'exception technique d'origine. */
public class TechniqueException extends UniShopException {
    public TechniqueException(String message, Throwable cause) { super(message, cause); }
    @Override public String getCode() { return "ERREUR_TECHNIQUE"; }
}
