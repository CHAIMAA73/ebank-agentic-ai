package ma.enset.ebankservice.web;

import ma.enset.ebankservice.enums.AccountType;

public record AccountRequest(double balance, String currency, AccountType type, Long customerId) {
}
