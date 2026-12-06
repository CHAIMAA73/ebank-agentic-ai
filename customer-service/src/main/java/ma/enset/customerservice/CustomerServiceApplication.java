package ma.enset.customerservice;

import ma.enset.customerservice.entities.Customer;
import ma.enset.customerservice.repositories.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner initCustomers(CustomerRepository customerRepository) {
        return args -> {
            List.of(
                    Customer.builder().firstName("Chaimaa").lastName("Zandar").email("chaimaa.zandar@gmail.com").build(),
                    Customer.builder().firstName("Mohamed").lastName("Alaoui").email("mohamed.alaoui@gmail.com").build(),
                    Customer.builder().firstName("Imane").lastName("Bennani").email("imane.bennani@gmail.com").build(),
                    Customer.builder().firstName("Youssef").lastName("Tazi").email("youssef.tazi@gmail.com").build()
            ).forEach(customerRepository::save);
            customerRepository.findAll().forEach(System.out::println);
        };
    }
}
