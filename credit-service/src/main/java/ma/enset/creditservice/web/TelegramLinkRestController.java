package ma.enset.creditservice.web;

import ma.enset.creditservice.dto.TelegramLinkStatusDTO;
import ma.enset.creditservice.services.TelegramLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

// CLIENT : liaison de son compte Telegram depuis Angular
@RestController
@RequestMapping("/api/telegram")
public class TelegramLinkRestController {

    private final TelegramLinkService telegramLinkService;

    public TelegramLinkRestController(TelegramLinkService telegramLinkService) {
        this.telegramLinkService = telegramLinkService;
    }

    @GetMapping("/me")
    public TelegramLinkStatusDTO status(Authentication auth) {
        return telegramLinkService.status(auth.getName());
    }

    @PostMapping("/link-code")
    public TelegramLinkStatusDTO generateCode(Authentication auth) {
        return telegramLinkService.generateCode(auth.getName());
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(Authentication auth) {
        telegramLinkService.unlink(auth.getName());
    }
}