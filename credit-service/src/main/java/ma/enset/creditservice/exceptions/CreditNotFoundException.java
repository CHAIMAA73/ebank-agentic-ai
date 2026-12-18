package ma.enset.creditservice.exceptions;

public class CreditNotFoundException extends RuntimeException {
    public CreditNotFoundException(String reference) {
        super("Aucune demande de credit avec la reference " + reference);
    }
}