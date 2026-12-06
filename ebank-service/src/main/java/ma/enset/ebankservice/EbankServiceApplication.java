package ma.enset.ebankservice;

import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.enums.AccountType;
import ma.enset.ebankservice.repositories.BankAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;
import java.util.UUID;

@SpringBootApplication
@EnableFeignClients
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    // 2 comptes (courant + epargne) pour chacun des 4 clients de customer-service
    @Bean
    CommandLineRunner initAccounts(BankAccountRepository bankAccountRepository) {
        return args -> {
            for (long customerId = 1; customerId <= 4; customerId++) {
                bankAccountRepository.save(BankAccount.builder()
                        .accountId(UUID.randomUUID().toString())
                        .balance(Math.round(1000 + Math.random() * 90000))
                        .currency("MAD")
                        .type(AccountType.CURRENT_ACCOUNT)
                        .createdAt(LocalDate.now())
                        .customerId(customerId)
                        .build());
                bankAccountRepository.save(BankAccount.builder()
                        .accountId(UUID.randomUUID().toString())
                        .balance(Math.round(5000 + Math.random() * 150000))
                        .currency("MAD")
                        .type(AccountType.SAVING_ACCOUNT)
                        .createdAt(LocalDate.now())
                        .customerId(customerId)
                        .build());
            }
            bankAccountRepository.findAll().forEach(a ->
                    System.out.println(a.getAccountId() + " | " + a.getType() + " | " + a.getBalance() + " " + a.getCurrency() + " | client " + a.getCustomerId()));
        };
    }
}
