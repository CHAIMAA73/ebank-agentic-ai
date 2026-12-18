package ma.enset.notificationservice.web;

import ma.enset.notificationservice.entities.Notification;
import ma.enset.notificationservice.repositories.NotificationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationRestController {

    private final NotificationRepository repository;

    public NotificationRestController(NotificationRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Notification> all() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    // Notifications d'un client (temporaire : avec Keycloak, ce sera "mes notifications")
    @GetMapping("/client/{clientId}")
    public List<Notification> byClient(@PathVariable String clientId) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId);
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Notification> markAsRead(@PathVariable Long id) {
        return repository.findById(id)
                .map(n -> {
                    n.setRead(true);
                    return ResponseEntity.ok(repository.save(n));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}