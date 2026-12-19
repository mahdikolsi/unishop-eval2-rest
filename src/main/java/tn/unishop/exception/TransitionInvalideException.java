package tn.unishop.exception;

public class TransitionInvalideException extends UniShopException {
    public TransitionInvalideException(String message) { super(message); }
    @Override public String getCode() { return "TRANSITION_INVALIDE"; }
}
