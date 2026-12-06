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
            Tu reponds aux questions sur les clients et les comptes bancaires.
            Pour obtenir les donnees, utilise TOUJOURS les outils disponibles
            (liste des clients, recherche d'un client, comptes d'un client, etc.).
            Presente les resultats de facon claire, sous forme de liste ou de tableau.
            Si la question ne concerne pas la banque, ses clients ou ses comptes,
            reponds poliment que tu ne peux traiter que les questions bancaires.
            Reponds dans la langue de l'utilisateur.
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

    public String askAgent(String question, String conversationId) {
        return chatClient.prompt()
                .user(question)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }
}
