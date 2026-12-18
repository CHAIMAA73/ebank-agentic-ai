package ma.enset.creditservice.repositories;

import ma.enset.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {

    Optional<CreditRequest> findByReference(String reference);

    List<CreditRequest> findByClientIdOrderByCreatedAtDesc(String clientId);

    List<CreditRequest> findAllByOrderByCreatedAtDesc();

    List<CreditRequest> findByCreatedAtBetween(LocalDateTime from, LocalDateTime to);
}