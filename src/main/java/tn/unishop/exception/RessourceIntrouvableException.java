package tn.unishop.exception;

public class RessourceIntrouvableException extends UniShopException {
    public RessourceIntrouvableException(String message) { super(message); }
    @Override public String getCode() { return "RESSOURCE_INTROUVABLE"; }
}
