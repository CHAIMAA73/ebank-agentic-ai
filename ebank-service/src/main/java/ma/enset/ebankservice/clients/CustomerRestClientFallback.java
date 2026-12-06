package ma.enset.ebankservice.clients;

import ma.enset.ebankservice.model.Customer;
import org.springframework.stereotype.Component;

import java.util.List;

// Fault tolerance : reponse par defaut quand customer-service est indisponible
@Component
public class CustomerRestClientFallback implements CustomerRestClient {

    @Override
    public Customer findCustomerById(Long id) {
        return Customer.builder()
                .id(id)
                .firstName("Non disponible")
                .lastName("Non disponible")
                .email("Non disponible")
                .build();
    }

    @Override
    public List<Customer> findAllCustomers() {
        return List.of();
    }
}
