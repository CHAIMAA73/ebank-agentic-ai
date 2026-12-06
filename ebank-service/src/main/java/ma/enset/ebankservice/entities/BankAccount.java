package ma.enset.ebankservice.entities;

import jakarta.persistence.*;
import lombok.*;
import ma.enset.ebankservice.enums.AccountType;
import ma.enset.ebankservice.model.Customer;

import java.time.LocalDate;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BankAccount {
    @Id
    private String accountId;
    private double balance;
    private String currency;
    @Enumerated(EnumType.STRING)
    private AccountType type;
    private LocalDate createdAt;
    private Long customerId;

    // Rempli a la demande via OpenFeign
    @Transient
    private Customer customer;
}
