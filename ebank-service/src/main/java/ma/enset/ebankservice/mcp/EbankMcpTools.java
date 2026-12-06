package ma.enset.ebankservice.mcp;

import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.enums.AccountType;
import ma.enset.ebankservice.services.BankAccountService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

// Outils exposes aux agents IA via le serveur MCP (http://localhost:8082/mcp)
@Component
public class EbankMcpTools {

    private final BankAccountService bankAccountService;

    public EbankMcpTools(BankAccountService bankAccountService) {
        this.bankAccountService = bankAccountService;
    }

    @McpTool(name = "listAccounts", description = "Retourne la liste de tous les comptes bancaires avec leur client")
    public List<BankAccount> listAccounts() {
        return bankAccountService.findAll();
    }

    @McpTool(name = "getAccountById", description = "Retourne un compte bancaire a partir de son identifiant")
    public BankAccount getAccountById(@McpToolParam(description = "Identifiant du compte") String accountId) {
        return bankAccountService.findById(accountId);
    }

    @McpTool(name = "getCustomerAccounts", description = "Retourne les comptes bancaires d'un client a partir de l'identifiant du client")
    public List<BankAccount> getCustomerAccounts(@McpToolParam(description = "Identifiant du client") Long customerId) {
        return bankAccountService.findByCustomer(customerId);
    }

    @McpTool(name = "createAccount", description = "Cree un nouveau compte bancaire pour un client")
    public BankAccount createAccount(@McpToolParam(description = "Solde initial") double balance,
                                     @McpToolParam(description = "Devise, par exemple MAD") String currency,
                                     @McpToolParam(description = "Type : CURRENT_ACCOUNT ou SAVING_ACCOUNT") AccountType type,
                                     @McpToolParam(description = "Identifiant du client") Long customerId) {
        return bankAccountService.create(balance, currency, type, customerId);
    }
}
