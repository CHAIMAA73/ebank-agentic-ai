package ma.enset.creditservice.dto;

import jakarta.validation.constraints.NotBlank;

// Decision du conseiller : le motif est obligatoire
public record DecisionDTO(
        @NotBlank(message = "Le motif de la decision est obligatoire") String reason,
        String decidedBy
) {}