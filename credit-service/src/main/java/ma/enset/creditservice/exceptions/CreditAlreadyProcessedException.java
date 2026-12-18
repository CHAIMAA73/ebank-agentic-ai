package ma.enset.creditservice.exceptions;

public class CreditAlreadyProcessedException extends RuntimeException {
    public CreditAlreadyProcessedException(String reference, String status) {
        super("La demande " + reference + " a deja ete traitee (statut : " + status + ")");
    }
}