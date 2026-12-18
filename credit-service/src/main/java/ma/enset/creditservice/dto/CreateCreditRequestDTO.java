package ma.enset.creditservice.dto;

import jakarta.validation.constraints.*;
import ma.enset.creditservice.enums.CreditChannel;

// Donnees envoyees pour deposer une demande de credit.
// clientId est temporaire : avec Keycloak, il sera lu dans le token du client connecte.
public record CreateCreditRequestDTO(
        @NotBlank String clientId,
        @NotNull @DecimalMin(value = "1000", message = "Le montant minimum est de 1000 MAD") Double amount,
        @NotNull @Min(value = 6, message = "La duree minimum est de 6 mois")
        @Max(value = 360, message = "La duree maximum est de 360 mois") Integer durationMonths,
        @NotNull CreditChannel channel
) {}