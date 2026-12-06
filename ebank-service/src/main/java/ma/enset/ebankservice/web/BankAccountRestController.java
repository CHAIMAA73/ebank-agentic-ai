package ma.enset.ebankservice.web;

import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.services.BankAccountService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class BankAccountRestController {

    private final BankAccountService bankAccountService;

    public BankAccountRestController(BankAccountService bankAccountService) {
        this.bankAccountService = bankAccountService;
    }

    @GetMapping
    public List<BankAccount> accounts() {
        return bankAccountService.findAll();
    }

    @GetMapping("/{id}")
    public BankAccount account(@PathVariable String id) {
        return bankAccountService.findById(id);
    }

    @GetMapping("/customer/{customerId}")
    public List<BankAccount> accountsOfCustomer(@PathVariable Long customerId) {
        return bankAccountService.findByCustomer(customerId);
    }

    @PostMapping
    public BankAccount create(@RequestBody AccountRequest request) {
        return bankAccountService.create(request.balance(), request.currency(),
                request.type(), request.customerId());
    }
}
