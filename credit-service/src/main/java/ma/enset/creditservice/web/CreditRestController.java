package ma.enset.creditservice.web;

import jakarta.validation.Valid;
import ma.enset.creditservice.dto.CreateCreditRequestDTO;
import ma.enset.creditservice.dto.DashboardDTO;
import ma.enset.creditservice.dto.DecisionDTO;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.services.CreditService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/credits")
public class CreditRestController {

    private final CreditService creditService;

    public CreditRestController(CreditService creditService) {
        this.creditService = creditService;
    }

    // Depot d'une demande -> renvoie la demande avec sa reference
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequest create(@Valid @RequestBody CreateCreditRequestDTO request) {
        return creditService.create(request.clientId(), request.amount(),
                request.durationMonths(), request.channel());
    }

    // Toutes les demandes (conseiller), filtre optionnel : ?from=2026-12-01&to=2026-12-31
    @GetMapping
    public List<CreditRequest> all(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.findAll(from, to);
    }

    // Tableau de bord conseiller
    @GetMapping("/dashboard")
    public DashboardDTO dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.dashboard(from, to);
    }

    // Demandes d'un client (temporaire : avec Keycloak, ce sera "mes demandes")
    @GetMapping("/client/{clientId}")
    public List<CreditRequest> byClient(@PathVariable String clientId) {
        return creditService.findByClient(clientId);
    }

    @GetMapping("/{reference}")
    public CreditRequest byReference(@PathVariable String reference) {
        return creditService.findByReference(reference);
    }

    @PutMapping("/{reference}/accept")
    public CreditRequest accept(@PathVariable String reference, @Valid @RequestBody DecisionDTO decision) {
        return creditService.decide(reference, true, decision.reason(), decision.decidedBy());
    }

    @PutMapping("/{reference}/reject")
    public CreditRequest reject(@PathVariable String reference, @Valid @RequestBody DecisionDTO decision) {
        return creditService.decide(reference, false, decision.reason(), decision.decidedBy());
    }
}