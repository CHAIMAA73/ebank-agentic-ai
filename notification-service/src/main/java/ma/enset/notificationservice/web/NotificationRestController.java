package ma.enset.notificationservice.web;

import ma.enset.notificationservice.entities.Notification;
import ma.enset.notificationservice.repositories.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationRestController {

    private final NotificationRepository repository;

    public NotificationRestController(NotificationRepository repository) {
        this.repository = repository;
    }

    // CONSEILLER : toutes les notifications
    @GetMapping
    public List<Notification> all() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    // CLIENT : uniquement ses notifications (identite lue dans le token)
    @GetMapping("/mine")
    public List<Notification> mine(Authentication auth) {
        return repository.findByClientIdOrderByCreatedAtDesc(auth.getName());
    }

    // CLIENT : marquer une de SES notifications comme lue
    @PutMapping("/{id}/read")
    public Notification markAsRead(@PathVariable Long id, Authentication auth) {
        Notification notification = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification introuvable"));
        if (!notification.getClientId().equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette notification appartient a un autre client");
        }
        notification.setRead(true);
        return repository.save(notification);
    }
}