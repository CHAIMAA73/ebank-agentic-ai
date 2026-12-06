package ma.enset.ebankservice.model;

import lombok.*;

// Copie du client recupere depuis customer-service (pas stocke dans cette base)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Customer {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
}
