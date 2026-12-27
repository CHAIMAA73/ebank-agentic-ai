package ma.enset.creditservice.mcp;

import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.CreditChannel;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.exceptions.CreditNotFoundException;
import ma.enset.creditservice.exceptions.InvalidLinkCodeException;
import ma.enset.creditservice.services.CreditService;
import ma.enset.creditservice.services.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// Outils MCP de credit (http://localhost:8086/mcp) utilises par le chatbot Telegram.
// Le client est identifie par son chatId Telegram, lie a son compte E-Bank depuis Angular.
@Component
public class CreditMcpTools {

    private static final int DRAFT_VALIDITY_MINUTES = 15;
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final CreditService creditService;
    private final TelegramLinkService telegramLinkService;

    // Recapitulatif en attente de confirmation, par chatId (aucune demande creee avant confirmation)
    private final Map<String, Draft> drafts = new ConcurrentHashMap<>();

    private record Draft(String clientId, Double amount, Integer durationMonths, LocalDateTime createdAt) {
    }

    public CreditMcpTools(CreditService creditService, TelegramLinkService telegramLinkService) {
        this.creditService = creditService;
        this.telegramLinkService = telegramLinkService;
    }

    @McpTool(name = "lierCompteTelegram",
            description = "Lie le compte Telegram de l'utilisateur a son compte E-Bank avec le code "
                    + "a 6 chiffres genere dans l'espace client Angular (message /lier CODE)")
    public String lierCompteTelegram(@McpToolParam(description = "Identifiant du chat Telegram") String chatId,
                                     @McpToolParam(description = "Code de liaison a 6 chiffres") String code) {
        try {
            String clientId = telegramLinkService.link(code, chatId);
            return "Liaison reussie : ce compte Telegram est maintenant lie au client E-Bank " + clientId + ".";
        } catch (InvalidLinkCodeException e) {
            return e.getMessage();
        }
    }

    @McpTool(name = "preparerDemandeCredit",
            description = "Prepare une demande de credit et retourne un RECAPITULATIF. "
                    + "Ne cree PAS la demande : il faut ensuite demander une confirmation explicite au client")
    public String preparerDemandeCredit(@McpToolParam(description = "Identifiant du chat Telegram") String chatId,
                                        @McpToolParam(description = "Montant demande en MAD (minimum 1000)") Double montant,
                                        @McpToolParam(description = "Duree du credit en mois (entre 6 et 360)") Integer dureeMois) {
        Optional<String> clientId = telegramLinkService.findClientIdByChatId(chatId);
        if (clientId.isEmpty()) {
            return notLinkedMessage();
        }
        if (montant == null || montant < 1000) {
            return "Montant invalide : le minimum est de 1000 MAD.";
        }
        if (dureeMois == null || dureeMois < 6 || dureeMois > 360) {
            return "Duree invalide : elle doit etre comprise entre 6 et 360 mois.";
        }
        drafts.put(chatId, new Draft(clientId.get(), montant, dureeMois, LocalDateTime.now()));
        return """
                RECAPITULATIF (demande NON encore deposee) :
                - Client : %s
                - Montant : %.0f MAD
                - Duree : %d mois
                Demandez au client de confirmer explicitement (oui / non) avant de deposer la demande.
                """.formatted(clientId.get(), montant, dureeMois);
    }

    @McpTool(name = "confirmerDemandeCredit",
            description = "Depose la demande de credit preparee, UNIQUEMENT apres une confirmation explicite "
                    + "du client (par exemple oui ou je confirme)")
    public String confirmerDemandeCredit(@McpToolParam(description = "Identifiant du chat Telegram") String chatId) {
        Draft draft = drafts.remove(chatId);
        if (draft == null) {
            return "Aucune demande a confirmer. Il faut d'abord preparer une demande (montant et duree).";
        }
        if (draft.createdAt().plusMinutes(DRAFT_VALIDITY_MINUTES).isBefore(LocalDateTime.now())) {
            return "Le recapitulatif a expire (15 minutes). Merci de refaire la demande.";
        }
        CreditRequest credit = creditService.create(draft.clientId(), draft.amount(),
                draft.durationMonths(), CreditChannel.TELEGRAM);
        return "Demande deposee. Reference : " + credit.getReference()
                + " - Statut : En attente de traitement par un conseiller.";
    }

    @McpTool(name = "annulerDemandeCredit",
            description = "Annule la demande de credit preparee si le client ne confirme pas")
    public String annulerDemandeCredit(@McpToolParam(description = "Identifiant du chat Telegram") String chatId) {
        return drafts.remove(chatId) != null
                ? "La demande a ete annulee, rien n'a ete depose."
                : "Aucune demande en cours de preparation.";
    }

    @McpTool(name = "mesDemandesCredit",
            description = "Retourne la liste des demandes de credit du client (suivi des demandes)")
    public String mesDemandesCredit(@McpToolParam(description = "Identifiant du chat Telegram") String chatId) {
        Optional<String> clientId = telegramLinkService.findClientIdByChatId(chatId);
        if (clientId.isEmpty()) {
            return notLinkedMessage();
        }
        List<CreditRequest> credits = creditService.findByClient(clientId.get());
        if (credits.isEmpty()) {
            return "Vous n'avez aucune demande de credit.";
        }
        StringBuilder sb = new StringBuilder("Demandes de credit de " + clientId.get() + " :\n");
        for (CreditRequest c : credits) {
            sb.append("- ").append(c.getReference())
                    .append(" | ").append(String.format("%.0f", c.getAmount())).append(" MAD sur ")
                    .append(c.getDurationMonths()).append(" mois | ").append(label(c.getStatus()))
                    .append(" | deposee le ").append(c.getCreatedAt().format(FORMAT)).append("\n");
        }
        return sb.toString();
    }

    @McpTool(name = "suiviDemandeCredit",
            description = "Retourne le statut et le motif de decision d'une demande de credit du client, par sa reference")
    public String suiviDemandeCredit(@McpToolParam(description = "Identifiant du chat Telegram") String chatId,
                                     @McpToolParam(description = "Reference de la demande, ex : CR-20261227-516820") String reference) {
        Optional<String> clientId = telegramLinkService.findClientIdByChatId(chatId);
        if (clientId.isEmpty()) {
            return notLinkedMessage();
        }
        try {
            CreditRequest c = creditService.findByReference(reference.trim().toUpperCase());
            // Un client ne voit que ses propres demandes
            if (!c.getClientId().equals(clientId.get())) {
                return "Aucune demande avec cette reference dans votre compte.";
            }
            String result = "Demande " + c.getReference() + " : " + label(c.getStatus())
                    + " (" + String.format("%.0f", c.getAmount()) + " MAD sur " + c.getDurationMonths() + " mois)";
            if (c.getStatus() != CreditStatus.EN_ATTENTE) {
                result += "\nDecision le " + c.getDecidedAt().format(FORMAT) + " - Motif : " + c.getDecisionReason();
            }
            return result;
        } catch (CreditNotFoundException e) {
            return "Aucune demande avec cette reference dans votre compte.";
        }
    }

    private String notLinkedMessage() {
        return "Ce compte Telegram n'est pas lie a un compte E-Bank. Connectez-vous a l'espace client, "
                + "onglet Telegram, generez un code puis envoyez ici : /lier CODE";
    }

    private String label(CreditStatus status) {
        return switch (status) {
            case EN_ATTENTE -> "En attente";
            case ACCEPTEE -> "Acceptee";
            case REFUSEE -> "Refusee";
        };
    }
}