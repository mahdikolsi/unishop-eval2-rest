package tn.unishop.exception;

public class ValidationException extends UniShopException {
    public ValidationException(String message) { super(message); }
    @Override public String getCode() { return "VALIDATION"; }
}
