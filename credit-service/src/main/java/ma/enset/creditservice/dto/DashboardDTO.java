package ma.enset.creditservice.dto;

// Indicateurs du tableau de bord conseiller
public record DashboardDTO(
        long pending,
        long accepted,
        long rejected,
        long total,
        Double averageDecisionMinutes
) {}