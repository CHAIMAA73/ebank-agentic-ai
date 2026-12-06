# Projet de synthèse : E-Bank — Micro-services, Spring Cloud et Agentic AI

**Module :** Systèmes distribués — ENSET Mohammedia  
**Encadrant :** Pr. Mohamed YOUSSFI  
**Réalisé par :** Chaimaa ZANDAR — GLSID3

---

## 1. Objectif

Développer une application bancaire basée sur une architecture micro-services (Spring Boot, Spring Cloud) et l'enrichir d'un **agent IA** (Spring AI) capable d'interroger les micro-services grâce au protocole **MCP (Model Context Protocol)**, accessible par une API REST et par **Telegram**.

## 2. Architecture

```
   Client REST / Postman          Telegram
            │                        │
   ┌────────▼─────────┐     ┌────────▼──────────────┐       ┌──────────┐
   │ gateway-service  │     │ ebank-chatbot-service │──────▶│ LLM      │
   │      :8888       │     │  :8085 (Agent IA)     │       │ OpenAI   │
   └────────┬─────────┘     └───────┬───────┬───────┘       └──────────┘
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
| `ebank-chatbot-service` | 8085 | Agent IA Spring AI (OpenAI) + client MCP + bot Telegram |

**Technologies :** Java 21, Spring Boot 4.1, Spring Cloud 2025.1 (Gateway, Eureka, OpenFeign, Circuit Breaker Resilience4J), Spring AI 2.0 (OpenAI, MCP Server, MCP Client, Chat Memory), Spring Data JPA, H2, Springdoc OpenAPI (Swagger UI), TelegramBots.

---

# Partie 1 : Micro-services

## 3. Discovery Service (Eureka)

Chaque micro-service s'enregistre au démarrage dans l'annuaire Eureka, ce qui permet de les appeler par leur nom (`customer-service`, `ebank-service`…) sans connaître leur adresse.

![Figure 1](captures/1-eureka.png)  
*Figure 1 : Micro-services enregistrés dans l'annuaire Eureka*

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

![Figure 4](captures/4-circuit-breaker.png)  
*Figure 4 : Circuit Breaker — customer-service arrêté, ebank-service répond avec le fallback*

## 6. Gateway

La Gateway est le point d'entrée unique (port 8888). Elle combine des **routes statiques** (`/api/customers/**` → `lb://customer-service`, `/api/accounts/**` → `lb://ebank-service`) et des **routes dynamiques** générées à partir d'Eureka (`/NOM-DU-SERVICE/**`).

![Figure 5](captures/5-gateway-customers.png)  
*Figure 5 : Liste des clients via la Gateway*

![Figure 6](captures/6-gateway-accounts.png)  
*Figure 6 : Comptes bancaires avec leurs clients récupérés par OpenFeign, via la Gateway*

![Figure 7](captures/7-gateway-dynamic.png)  
*Figure 7 : Accès à customer-service par une route dynamique de la Gateway*

## 7. Tests avec Postman

La collection `ebank.postman_collection.json` (à la racine du dépôt) regroupe les requêtes de test : clients, comptes, création, routes dynamiques et chatbot.

![Figure 8](captures/8-postman.png)  
*Figure 8 : Test des micro-services avec Postman*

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

L'endpoint `/mcp-tools` affiche les outils découverts par le client MCP.

![Figure 9](captures/9-mcp-tools.png)  
*Figure 9 : Outils MCP découverts par le client MCP du chatbot*

## 10. Agent IA

L'agent `EbankAgent` combine un **LLM** (OpenAI) pour le raisonnement, les **outils MCP** pour agir sur les micro-services et une **mémoire de conversation** (`MessageChatMemoryAdvisor`). Il suit le schéma ReAct : le LLM choisit l'outil à appeler, observe le résultat, puis formule la réponse.

**Test avec un client REST :** `GET http://localhost:8085/chat?query=...`

![Figure 10](captures/10-chatbot-clients.png)  
*Figure 10 : Le chatbot liste les clients en appelant l'outil MCP de customer-service*

![Figure 11](captures/11-chatbot-comptes.png)  
*Figure 11 : Le chatbot combine les deux serveurs MCP pour donner les comptes d'un client*

![Figure 12](captures/12-chatbot-hors-sujet.png)  
*Figure 12 : Le chatbot refuse une question hors du domaine bancaire*

## 11. Client Telegram

La classe `TelegramBot` (bibliothèque TelegramBots, long polling) transmet chaque message reçu à l'agent IA et renvoie sa réponse dans la conversation Telegram. Chaque discussion Telegram a sa propre mémoire de conversation.

---

## 12. Lancement

1. Variables d'environnement du chatbot (jamais dans le code) : `OPENAI_API_KEY`, et pour Telegram `TELEGRAM_BOT_TOKEN` avec `telegram.enabled=true`.
2. Ordre de démarrage : `discovery-service` → `customer-service` → `ebank-service` → `gateway-service` → `ebank-chatbot-service`.

## 13. Conclusion

Ce projet met en œuvre une architecture micro-services complète avec Spring Cloud (annuaire Eureka, Gateway, communication OpenFeign, tolérance aux pannes avec Resilience4J) et montre comment un agent IA construit avec Spring AI peut exploiter ces micro-services grâce au protocole MCP, depuis une API REST ou depuis Telegram.
