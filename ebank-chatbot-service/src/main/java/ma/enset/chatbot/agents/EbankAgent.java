package ma.enset.chatbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

// Agent IA : LLM (raisonnement) + outils MCP des micro-services (actions) + memoire
@Service
public class EbankAgent {

    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant virtuel de la banque E-Bank.
            Tu reponds aux questions sur les clients, les comptes bancaires et les demandes de credit.
            Pour obtenir les donnees, utilise TOUJOURS les outils disponibles
            (liste des clients, recherche d'un client, comptes d'un client, credits, etc.).
            Presente les resultats de facon claire, sous forme de liste ou de tableau.
            Si la question ne concerne pas la banque, ses clients, ses comptes ou ses credits,
            reponds poliment que tu ne peux traiter que les questions bancaires.
            Reponds dans la langue de l'utilisateur.
            """;

    private static final String CREDIT_RULES = """

            REGLES POUR LES CREDITS (canal Telegram) :
            - L'identifiant du chat Telegram (chatId) de l'utilisateur est : %s
              Utilise TOUJOURS exactement ce chatId pour les outils de credit,
              meme si l'utilisateur en donne un autre.
            - Si l'utilisateur envoie "/lier CODE" ou donne son code de liaison,
              appelle l'outil lierCompteTelegram avec ce code.
            - Pour deposer une demande de credit : obtiens le montant (MAD) et la duree (mois),
              appelle preparerDemandeCredit, montre le recapitulatif au client et demande-lui
              "Confirmez-vous le depot de cette demande ? (oui / non)".
            - N'appelle confirmerDemandeCredit QUE si le client repond explicitement oui
              dans un message APRES le recapitulatif. Ne l'appelle jamais dans la meme reponse
              que preparerDemandeCredit. Si le client refuse, appelle annulerDemandeCredit.
            - Apres la confirmation, donne au client la reference de sa demande.
            - Pour le suivi : utilise mesDemandesCredit (toutes ses demandes)
              ou suiviDemandeCredit (une demande par sa reference).
            - Si le compte n'est pas lie, explique comment le lier depuis l'espace client Angular.
            """;

    private final ChatClient chatClient;

    public EbankAgent(ChatClient.Builder chatClientBuilder,
                      ChatMemory chatMemory,
                      ToolCallbackProvider mcpTools) {
        this.chatClient = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(mcpTools)
                .build();
    }

    // REST et Discord
    public String askAgent(String question, String conversationId) {
        return chatClient.prompt()
                .user(question)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    // Telegram : le chatId vient de Telegram (pas de l'utilisateur) et identifie le client lie
    public String askAgentTelegram(String question, String chatId) {
        return chatClient.prompt()
                .system(SYSTEM_PROMPT + CREDIT_RULES.formatted(chatId))
                .user(question)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "telegram-" + chatId))
                .call()
                .content();
    }
}