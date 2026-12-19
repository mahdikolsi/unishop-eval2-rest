package tn.unishop.exception;

/** Racine des exceptions applicatives (non vérifiées : les couches hautes ne dépendent plus de SQLException). */
public abstract class UniShopException extends RuntimeException {
    protected UniShopException(String message) { super(message); }
    protected UniShopException(String message, Throwable cause) { super(message, cause); }
    /** Code d'erreur stable, exposé par l'API et réutilisé par l'orchestrateur BPMN. */
    public abstract String getCode();
}
