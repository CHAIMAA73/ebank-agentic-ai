package ma.enset.customerservice.mcp;

import ma.enset.customerservice.entities.Customer;
import ma.enset.customerservice.services.CustomerService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

// Outils exposes aux agents IA via le serveur MCP (http://localhost:8081/mcp)
@Component
public class CustomerMcpTools {

    private final CustomerService customerService;

    public CustomerMcpTools(CustomerService customerService) {
        this.customerService = customerService;
    }

    @McpTool(name = "listCustomers", description = "Retourne la liste de tous les clients de la banque")
    public List<Customer> listCustomers() {
        return customerService.findAll();
    }

    @McpTool(name = "getCustomerById", description = "Retourne un client a partir de son identifiant")
    public Customer getCustomerById(@McpToolParam(description = "Identifiant du client") Long id) {
        return customerService.findById(id);
    }

    @McpTool(name = "searchCustomers", description = "Recherche les clients dont le nom de famille contient un mot cle")
    public List<Customer> searchCustomers(@McpToolParam(description = "Mot cle a chercher dans le nom") String keyword) {
        return customerService.searchByLastName(keyword);
    }

    @McpTool(name = "createCustomer", description = "Cree un nouveau client (prenom, nom, email)")
    public Customer createCustomer(@McpToolParam(description = "Prenom du client") String firstName,
                                   @McpToolParam(description = "Nom du client") String lastName,
                                   @McpToolParam(description = "Email du client") String email) {
        return customerService.save(Customer.builder()
                .firstName(firstName).lastName(lastName).email(email).build());
    }
}
