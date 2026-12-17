# Projet de synthèse : E-Bank — Micro-services, Spring Cloud et Agentic AI

**Module :** Systèmes distribués — ENSET Mohammedia  
**Encadrant :** Pr. Mohamed YOUSSFI  
**Réalisé par :** Chaimaa ZANDAR — GLSID3
 
---

## 1. Objectif

Développer une application bancaire basée sur une architecture micro-services (Spring Boot, Spring Cloud) et l'enrichir d'un **agent IA** (Spring AI) capable d'interroger les micro-services grâce au protocole **MCP (Model Context Protocol)**, accessible par une API REST, par **Discord** et par **Telegram**.

## 2. Architecture

```
   Client REST / Postman        Discord / Telegram
            │                        │
   ┌────────▼─────────┐     ┌────────▼──────────────┐       ┌──────────────┐
   │ gateway-service  │     │ ebank-chatbot-service │──────▶│ LLM (Groq)   │
   │      :8888       │     │  :8085 (Agent IA)     │       │ GPT OSS 120B │
   └────────┬─────────┘     └───────┬───────┬───────┘       └──────────────┘
            │                       │ MCP   │ MCP (Streamable HTTP)
   ┌────────▼─────────┐  OpenFeign  │       │
   │ customer-service │◀────────────┼───┐   │
   │  :8081  (/mcp)   │◀────────────┘   │   │
   └──────────────────┘          ┌──────┴───▼───────┐
                                 │  ebank-service   │
                                 │  :8082  (/mcp)   │
                                 └──────────────────┘
              Tous les services s'enregistrent dans discovery-service :8761 (Eureka)
```

| Service | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Annuaire Eureka |
| `customer-service` | 8081 | Gestion des clients + serveur MCP |
| `ebank-service` | 8082 | Gestion des comptes, appel de customer-service par OpenFeign, Circuit Breaker Resilience4J + serveur MCP |
| `gateway-service` | 8888 | Spring Cloud Gateway (routes statiques et dynamiques) |
| `ebank-chatbot-service` | 8085 | Agent IA Spring AI + client MCP + bots Discord et Telegram |

**Technologies :** Java 21, Spring Boot 4.1, Spring Cloud 2025.1 (Gateway, Eureka, OpenFeign, Circuit Breaker Resilience4J), Spring AI 2.0 (modèle compatible OpenAI via Groq, MCP Server, MCP Client, Chat Memory), Spring Data JPA, H2, Springdoc OpenAPI (Swagger UI), JDA (Discord), TelegramBots.
 
---

# Partie 1 : Micro-services

## 3. Discovery Service (Eureka)

Chaque micro-service s'enregistre au démarrage dans l'annuaire Eureka, ce qui permet de les appeler par leur nom (`customer-service`, `ebank-service`…) sans connaître leur adresse.

![Figure 1](captures/1-eureka.png)  
*Figure 1 : Tableau de bord Eureka avec les micro-services enregistrés*

## 4. Customer-service

Gestion des clients (`Customer` : id, prénom, nom, email) avec Spring Data JPA et une base H2. API REST : `GET /api/customers`, `GET /api/customers/{id}`, `GET /api/customers/search?keyword=`, `POST /api/customers`.

![Figure 2](captures/2-swagger-customer.png)  
*Figure 2 : Documentation et test de l'API customer-service avec Swagger UI*

## 5. Ebank-service, OpenFeign et Circuit Breaker

Gestion des comptes bancaires (`BankAccount` : id, solde, devise, type, date de création, id du client). Le client de chaque compte n'est pas stocké dans cette base : il est récupéré auprès de `customer-service` grâce à l'interface **OpenFeign** `CustomerRestClient`.

```java
@FeignClient(name = "customer-service", fallback = CustomerRestClientFallback.class)
public interface CustomerRestClient {
    @GetMapping("/api/customers/{id}")
    Customer findCustomerById(@PathVariable("id") Long id);
}
```

![Figure 3](captures/3-swagger-ebank.png)  
*Figure 3 : Documentation et test de l'API ebank-service avec Swagger UI*

**Fault tolerance :** avec `spring.cloud.openfeign.circuitbreaker.enabled=true`, chaque appel Feign est protégé par un circuit breaker **Resilience4J**. Si `customer-service` est arrêté, la classe `CustomerRestClientFallback` renvoie un client « Non disponible » au lieu de faire échouer `ebank-service`.

![Figure 4](captures/2-circuit-breaker.png)  
*Figure 4 : Circuit Breaker Resilience4J — customer-service arrêté, les comptes sont affichés avec un client « Non disponible »*

## 6. Gateway

La Gateway est le point d'entrée unique (port 8888). Elle combine des **routes statiques** (`/api/customers/**` → `lb://customer-service`, `/api/accounts/**` → `lb://ebank-service`) et des **routes dynamiques** générées à partir d'Eureka (`/NOM-DU-SERVICE/**`).

![Figure 5](captures/gateway-customers.png)  
*Figure 5 : Liste des clients via la Gateway*

![Figure 6](captures/gateway-accounts.png)  
*Figure 6 : Comptes bancaires avec leurs clients récupérés par OpenFeign, via la Gateway*

## 7. Tests avec Postman

La collection `ebank.postman_collection.json` (à la racine du dépôt) regroupe les requêtes de test : clients, comptes, création, routes dynamiques et chatbot.

![Figure 7](captures/4-postman-create-customer.png)  
*Figure 7 : Création d'un client via la Gateway avec Postman*

![Figure 8](captures/5-postman-route-dynamique.png)  
*Figure 8 : Accès à customer-service par une route dynamique de la Gateway avec Postman*
 
---

# Partie 2 : Agentic AI avec Spring AI et MCP

## 8. Exposition des micro-services via MCP

`customer-service` et `ebank-service` sont des **serveurs MCP** (`spring-ai-starter-mcp-server-webmvc`, protocole Streamable HTTP, endpoint `/mcp`). Leurs fonctionnalités sont exposées comme des outils grâce à l'annotation `@McpTool` :

| Serveur MCP | Outils |
|---|---|
| customer-service | `listCustomers`, `getCustomerById`, `searchCustomers`, `createCustomer` |
| ebank-service | `listAccounts`, `getAccountById`, `getCustomerAccounts`, `createAccount` |

## 9. Client MCP

`ebank-chatbot-service` est un **client MCP** connecté aux deux serveurs :

```properties
spring.ai.mcp.client.streamable-http.connections.customer-service.url=http://localhost:8081/mcp
spring.ai.mcp.client.streamable-http.connections.ebank-service.url=http://localhost:8082/mcp
```

L'endpoint `GET /mcp-tools` du chatbot affiche les outils découverts par le client MCP sur les deux serveurs.

![Figure 9](captures/6-mcp-tools.png)  
*Figure 9 : Les 8 outils MCP découverts par le client MCP du chatbot sur les deux micro-services*

## 10. Agent IA

L'agent `EbankAgent` combine un **LLM** pour le raisonnement, les **outils MCP** pour agir sur les micro-services et une **mémoire de conversation** (`MessageChatMemoryAdvisor`). Il suit le schéma ReAct : le LLM choisit l'outil à appeler, observe le résultat, puis formule la réponse.

**Modèle utilisé :** le chatbot utilise le starter OpenAI de Spring AI, connecté à l'API **Groq** (compatible OpenAI) avec le modèle `openai/gpt-oss-120b` :

```properties
spring.ai.openai.api-key=${GROQ_API_KEY}
spring.ai.openai.base-url=https://api.groq.com/openai/v1
spring.ai.openai.chat.options.model=openai/gpt-oss-120b
spring.ai.openai.chat.options.replay-reasoning-content=false
```

La dernière propriété (disponible à partir de Spring AI 2.0.2) empêche de renvoyer à Groq le raisonnement du modèle, que l'API Groq refuse.
 
---

# Partie 3 : Clients du chatbot

L'agent IA est accessible par plusieurs clients, qui partagent le même `EbankAgent`.

## 11. Client REST

Le contrôleur `ChatRestController` expose l'agent en HTTP :

| Endpoint | Rôle |
|---|---|
| `GET /chat?query=...&conversationId=...` | Pose une question à l'agent (réponse en texte) |
| `GET /mcp-tools` | Liste les outils MCP découverts par le client MCP |

Pour la liste des clients, l'agent appelle l'outil MCP `listCustomers` de customer-service :

![Figure 10](captures/7-chatbot-clients.png)  
*Figure 10 : Le chatbot répond à une question sur les clients en appelant l'outil MCP listCustomers*

Pour les comptes d'un client, il combine `searchCustomers` (customer-service) et `getCustomerAccounts` (ebank-service) :

![Figure 11](captures/8-chatbot-comptes.png)  
*Figure 11 : Le chatbot combine les outils MCP des deux micro-services pour afficher les comptes d'un client*

## 12. Client Discord

La classe `DiscordBot` (bibliothèque **JDA**) se connecte à Discord avec le token du bot. Chaque message reçu dans un salon est transmis à l'agent IA, et sa réponse est renvoyée dans le même salon (découpée en plusieurs messages si elle dépasse la limite de Discord). Chaque salon a sa propre mémoire de conversation.

Configuration côté Discord : création d'une application sur le portail développeur, activation de l'intent **Message Content**, puis invitation du bot dans le serveur de test avec les permissions d'envoi et de lecture des messages.

![Figure 12](captures/9-discord-clients.png)  
*Figure 12 : Le chatbot E-Bank répond sur Discord à une question sur la liste des clients*

![Figure 13](captures/10-discord-comptes.png)  
*Figure 13 : Le chatbot E-Bank affiche sur Discord les comptes d'un client*

## 13. Client Telegram

La classe `TelegramBot` (bibliothèque **TelegramBots**, mode long polling) transmet chaque message reçu à l'agent IA et renvoie sa réponse dans la conversation Telegram. Chaque discussion Telegram a sa propre mémoire de conversation. Le bot a été créé avec **@BotFather**, qui fournit le token utilisé par l'application.

![Figure 14](captures/11-telegram-clients.png)  
*Figure 14 : Le chatbot E-Bank répond sur Telegram à une question sur la liste des clients*

![Figure 15](captures/12-telegram-comptes.png)  
*Figure 15 : Le chatbot E-Bank affiche sur Telegram les comptes d'un client*
 
---

## 14. Lancement

1. **Variables d'environnement** du chatbot (dans la configuration d'exécution, jamais dans le code) :

| Variable | Rôle |
|---|---|
| `GROQ_API_KEY` | Clé de l'API Groq (LLM) |
| `DISCORD_ENABLED` | `true` pour activer le bot Discord |
| `DISCORD_BOT_TOKEN` | Token du bot Discord |
| `TELEGRAM_ENABLED` / `TELEGRAM_BOT_TOKEN` | Activation et token du bot Telegram |

2. **Ordre de démarrage :** `discovery-service` → `customer-service` → `ebank-service` → `gateway-service` → `ebank-chatbot-service`.

## 15. Conclusion

Ce projet met en œuvre une architecture micro-services complète avec Spring Cloud (annuaire Eureka, Gateway, communication OpenFeign, tolérance aux pannes avec Resilience4J) et montre comment un agent IA construit avec Spring AI peut exploiter ces micro-services grâce au protocole MCP, depuis une API REST, Discord ou Telegram.
 