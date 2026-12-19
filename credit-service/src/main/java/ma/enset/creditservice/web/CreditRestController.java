package ma.enset.creditservice.web;

import jakarta.validation.Valid;
import ma.enset.creditservice.dto.CreateCreditRequestDTO;
import ma.enset.creditservice.dto.DashboardDTO;
import ma.enset.creditservice.dto.DecisionDTO;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.CreditChannel;
import ma.enset.creditservice.services.CreditService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/credits")
public class CreditRestController {

    private final CreditService creditService;

    public CreditRestController(CreditService creditService) {
        this.creditService = creditService;
    }

    // CLIENT : depot depuis Angular, l'identite vient du token
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequest create(@Valid @RequestBody CreateCreditRequestDTO request, Authentication auth) {
        return creditService.create(auth.getName(), request.amount(),
                request.durationMonths(), CreditChannel.ANGULAR);
    }

    // CLIENT : uniquement ses propres demandes
    @GetMapping("/mine")
    public List<CreditRequest> mine(Authentication auth) {
        return creditService.findByClient(auth.getName());
    }

    // CONSEILLER : toutes les demandes, filtre optionnel ?from=2026-12-01&to=2026-12-31
    @GetMapping
    public List<CreditRequest> all(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.findAll(from, to);
    }

    // CONSEILLER : tableau de bord
    @GetMapping("/dashboard")
    public DashboardDTO dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.dashboard(from, to);
    }

    // CLIENT (seulement la sienne) ou CONSEILLER
    @GetMapping("/{reference}")
    public CreditRequest byReference(@PathVariable String reference, Authentication auth) {
        CreditRequest credit = creditService.findByReference(reference);
        boolean conseiller = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CONSEILLER"));
        if (!conseiller && !credit.getClientId().equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Cette demande appartient a un autre client");
        }
        return credit;
    }

    // CONSEILLER : decision avec motif obligatoire
    @PutMapping("/{reference}/accept")
    public CreditRequest accept(@PathVariable String reference, @Valid @RequestBody DecisionDTO decision,
                                Authentication auth) {
        return creditService.decide(reference, true, decision.reason(), auth.getName());
    }

    @PutMapping("/{reference}/reject")
    public CreditRequest reject(@PathVariable String reference, @Valid @RequestBody DecisionDTO decision,
                                Authentication auth) {
        return creditService.decide(reference, false, decision.reason(), auth.getName());
    }
}