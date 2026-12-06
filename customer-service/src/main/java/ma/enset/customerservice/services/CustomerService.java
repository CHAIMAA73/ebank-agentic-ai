package ma.enset.customerservice.services;

import ma.enset.customerservice.entities.Customer;
import ma.enset.customerservice.repositories.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public List<Customer> findAll() {
        return customerRepository.findAll();
    }

    public Customer findById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client introuvable : " + id));
    }

    public List<Customer> searchByLastName(String keyword) {
        return customerRepository.findByLastNameContainingIgnoreCase(keyword);
    }

    public Customer save(Customer customer) {
        customer.setId(null);
        return customerRepository.save(customer);
    }
}
