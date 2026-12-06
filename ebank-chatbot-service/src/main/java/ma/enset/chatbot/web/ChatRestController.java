package ma.enset.chatbot.web;

import ma.enset.chatbot.agents.EbankAgent;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
public class ChatRestController {

    private final EbankAgent ebankAgent;
    private final ToolCallbackProvider mcpTools;

    public ChatRestController(EbankAgent ebankAgent, ToolCallbackProvider mcpTools) {
        this.ebankAgent = ebankAgent;
        this.mcpTools = mcpTools;
    }

    // Exemple : http://localhost:8085/chat?query=Quels sont les clients ?
    @GetMapping(value = "/chat", produces = MediaType.TEXT_PLAIN_VALUE)
    public String chat(@RequestParam String query,
                       @RequestParam(defaultValue = "rest-client") String conversationId) {
        return ebankAgent.askAgent(query, conversationId);
    }

    // Test du client MCP : outils decouverts sur les serveurs MCP des micro-services
    @GetMapping("/mcp-tools")
    public List<Map<String, String>> mcpTools() {
        return Arrays.stream(mcpTools.getToolCallbacks())
                .map(tool -> Map.of(
                        "name", tool.getToolDefinition().name(),
                        "description", tool.getToolDefinition().description()))
                .toList();
    }
}
