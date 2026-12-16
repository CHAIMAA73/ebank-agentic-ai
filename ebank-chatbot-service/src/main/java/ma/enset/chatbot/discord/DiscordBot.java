package ma.enset.chatbot.discord;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import ma.enset.chatbot.agents.EbankAgent;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.EnumSet;

// Client Discord du chatbot : actif seulement si discord.enabled=true
@Component
@ConditionalOnProperty(name = "discord.enabled", havingValue = "true")
public class DiscordBot extends ListenerAdapter {

    // Discord limite un message a 2000 caracteres
    private static final int MAX_LENGTH = 1900;

    private final EbankAgent ebankAgent;
    private final String botToken;
    private JDA jda;

    public DiscordBot(EbankAgent ebankAgent, @Value("${discord.bot-token}") String botToken) {
        this.ebankAgent = ebankAgent;
        // trim() supprime les espaces eventuels avant et apres le token
        this.botToken = botToken.trim();
    }

    @PostConstruct
    public void start() {
        jda = JDABuilder.createLight(botToken, EnumSet.of(
                        GatewayIntent.GUILD_MESSAGES,
                        GatewayIntent.DIRECT_MESSAGES,
                        GatewayIntent.MESSAGE_CONTENT))
                .addEventListeners(this)
                .build();
        System.out.println("Bot Discord demarre");
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        // Le bot ignore ses propres messages et ceux des autres bots
        if (event.getAuthor().isBot()) {
            return;
        }
        String question = event.getMessage().getContentDisplay();
        if (question.isBlank()) {
            return;
        }
        // Une memoire de conversation par salon Discord
        String conversationId = "discord-" + event.getChannel().getId();

        event.getChannel().sendTyping().queue();
        String answer;
        try {
            answer = ebankAgent.askAgent(question, conversationId);
        } catch (Exception e) {
            answer = "Desole, une erreur est survenue : " + e.getMessage();
        }

        // Envoi de la reponse en plusieurs messages si elle est trop longue
        for (int start = 0; start < answer.length(); start += MAX_LENGTH) {
            String part = answer.substring(start, Math.min(answer.length(), start + MAX_LENGTH));
            event.getChannel().sendMessage(part).queue();
        }
    }

    @PreDestroy
    public void stop() {
        if (jda != null) {
            jda.shutdown();
        }
    }
}