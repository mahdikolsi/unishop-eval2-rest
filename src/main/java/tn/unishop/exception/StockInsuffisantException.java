package tn.unishop.exception;

public class StockInsuffisantException extends UniShopException {
    public StockInsuffisantException(String message) { super(message); }
    @Override public String getCode() { return "STOCK_INSUFFISANT"; }
}
