package ma.enset.creditservice.exceptions;

public class InvalidLinkCodeException extends RuntimeException {
    public InvalidLinkCodeException() {
        super("Code de liaison invalide ou expire. Generez un nouveau code dans votre espace client.");
    }
}