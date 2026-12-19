package ma.enset.creditservice.dto;

import jakarta.validation.constraints.NotBlank;

// Decision du conseiller : le motif est obligatoire (le conseiller est lu dans son token)
public record DecisionDTO(
        @NotBlank(message = "Le motif de la decision est obligatoire") String reason
) {}