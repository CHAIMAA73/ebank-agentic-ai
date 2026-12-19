package ma.enset.creditservice.dto;

import jakarta.validation.constraints.*;

// Donnees envoyees par le client pour deposer une demande.
// L'identite du client n'est pas envoyee : elle est lue dans son token Keycloak.
public record CreateCreditRequestDTO(
        @NotNull @DecimalMin(value = "1000", message = "Le montant minimum est de 1000 MAD") Double amount,
        @NotNull @Min(value = 6, message = "La duree minimum est de 6 mois")
        @Max(value = 360, message = "La duree maximum est de 360 mois") Integer durationMonths
) {}