package ma.enset.ebankservice.services;

import ma.enset.ebankservice.clients.CustomerRestClient;
import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.enums.AccountType;
import ma.enset.ebankservice.repositories.BankAccountRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class BankAccountService {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerRestClient customerRestClient;

    public BankAccountService(BankAccountRepository bankAccountRepository,
                              CustomerRestClient customerRestClient) {
        this.bankAccountRepository = bankAccountRepository;
        this.customerRestClient = customerRestClient;
    }

    public List<BankAccount> findAll() {
        List<BankAccount> accounts = bankAccountRepository.findAll();
        accounts.forEach(this::loadCustomer);
        return accounts;
    }

    public BankAccount findById(String accountId) {
        BankAccount account = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Compte introuvable : " + accountId));
        loadCustomer(account);
        return account;
    }

    public List<BankAccount> findByCustomer(Long customerId) {
        List<BankAccount> accounts = bankAccountRepository.findByCustomerId(customerId);
        accounts.forEach(this::loadCustomer);
        return accounts;
    }

    public BankAccount create(double balance, String currency, AccountType type, Long customerId) {
        BankAccount account = BankAccount.builder()
                .accountId(UUID.randomUUID().toString())
                .balance(balance)
                .currency(currency)
                .type(type)
                .createdAt(LocalDate.now())
                .customerId(customerId)
                .build();
        bankAccountRepository.save(account);
        loadCustomer(account);
        return account;
    }

    // Appel de customer-service via OpenFeign (avec circuit breaker)
    private void loadCustomer(BankAccount account) {
        account.setCustomer(customerRestClient.findCustomerById(account.getCustomerId()));
    }
}
