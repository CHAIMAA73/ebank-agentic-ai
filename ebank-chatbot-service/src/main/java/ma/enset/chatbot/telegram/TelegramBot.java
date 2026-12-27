package ma.enset.chatbot.telegram;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import ma.enset.chatbot.agents.EbankAgent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.generics.TelegramClient;

// Client Telegram du chatbot : actif seulement si telegram.enabled=true
@Component
@ConditionalOnProperty(name = "telegram.enabled", havingValue = "true")
public class TelegramBot implements LongPollingSingleThreadUpdateConsumer {

    private final EbankAgent ebankAgent;
    private final String botToken;
    private TelegramBotsLongPollingApplication botsApplication;
    private TelegramClient telegramClient;

    public TelegramBot(EbankAgent ebankAgent, @Value("${telegram.bot-token}") String botToken) {
        this.ebankAgent = ebankAgent;
        // trim() supprime les espaces eventuels avant et apres le token
        this.botToken = botToken.trim();
    }

    @PostConstruct
    public void start() throws Exception {
        telegramClient = new OkHttpTelegramClient(botToken);
        botsApplication = new TelegramBotsLongPollingApplication();
        botsApplication.registerBot(botToken, this);
        System.out.println("Bot Telegram demarre");
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        // Le chatId est fourni par Telegram : il identifie le compte lie a E-Bank
        String chatId = update.getMessage().getChatId().toString();
        String question = update.getMessage().getText();
        String answer;
        try {
            answer = ebankAgent.askAgentTelegram(question, chatId);
        } catch (Exception e) {
            answer = "Desole, une erreur est survenue : " + e.getMessage();
        }
        // Telegram limite un message a 4096 caracteres
        if (answer.length() > 4000) {
            answer = answer.substring(0, 4000) + "...";
        }
        try {
            telegramClient.execute(SendMessage.builder().chatId(chatId).text(answer).build());
        } catch (Exception e) {
            System.err.println("Erreur d'envoi Telegram : " + e.getMessage());
        }
    }

    @PreDestroy
    public void stop() throws Exception {
        if (botsApplication != null) {
            botsApplication.close();
        }
    }
}