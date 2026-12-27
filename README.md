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

---

# Suite du projet : gestion des demandes de crédit

## 15. Objectif de la suite

Cette suite ajoute à E-Bank un processus complet de **demande de crédit** :

- un client dépose une demande depuis l'application **Angular** ou depuis **Telegram** (outil MCP avec récapitulatif et confirmation explicite) ;
- un **conseiller** accepte ou refuse la demande avec un motif obligatoire et suit l'activité dans un **tableau de bord** ;
- chaque création et chaque décision publie un événement dans **Kafka**, et `notification-service` crée une notification pour le client, **sans doublon** ;
- l'accès est sécurisé par **Keycloak** avec deux rôles : `CLIENT` et `CONSEILLER` ;
- **Extension choisie :** suivi des demandes de crédit via Telegram.

## 16. Architecture de la suite

```mermaid
flowchart LR
    A["Application Angular<br/>:4200"] -->|"connexion OIDC (PKCE)"| KC["Keycloak<br/>:8180<br/>realm ebank-realm"]
    A -->|"REST + token JWT"| GW["gateway-service<br/>:8888"]
    TG["Telegram"] --> CB["ebank-chatbot-service<br/>:8085<br/>Agent IA + bot Telegram"]
    CB --> LLM["LLM Groq<br/>GPT OSS 120B"]

    GW --> CS["credit-service<br/>:8086<br/>REST + serveur MCP"]
    GW --> NS["notification-service<br/>:8087"]
    GW --> CU["customer-service<br/>:8081"]
    GW --> EB["ebank-service<br/>:8082"]

    CB -->|"MCP"| CS
    CB -->|"MCP"| CU
    CB -->|"MCP"| EB

    CS -->|"credit-requests-created<br/>credit-requests-decided"| K[("Kafka<br/>:9092")]
    K -->|"credit-requests-decided"| NS

    CS --- DB1[("H2 credit-db")]
    NS --- DB2[("H2 notification-db")]

    CS -.->|"vérification JWT (JWKS)"| KC
    NS -.->|"vérification JWT (JWKS)"| KC
```

*Figure 16 : Architecture de la suite. Tous les micro-services s'enregistrent dans discovery-service (Eureka, port 8761).*

| Composant | Port | Rôle |
|---|---|---|
| `credit-service` | 8086 | Demandes de crédit (base H2 propre), décision, tableau de bord, liaison Telegram, producteur Kafka, serveur MCP |
| `notification-service` | 8087 | Consommateur Kafka, notifications des clients (base H2 propre) |
| `ebank-frontend` | 4200 | Application Angular : espace client et espace conseiller |
| Kafka (KRaft) | 9092 | Bus d'événements |
| Kafka UI | 8090 | Visualisation des topics et des messages |
| Keycloak | 8180 | Authentification et rôles |

**Nouvelles technologies :** Apache Kafka 3.9 (Spring for Apache Kafka), Keycloak 26 (Spring Security OAuth2 Resource Server), Angular 21 (composants standalone, signals, `keycloak-js`), Docker Compose.

## 17. credit-service

Une demande de crédit (`CreditRequest`) contient : une **référence unique** (`CR-AAAAMMJJ-XXXXXX`), l'identifiant du client, le montant, la durée en mois, le canal (`ANGULAR` ou `TELEGRAM`), le statut, les dates de dépôt et de décision, le motif et le conseiller qui a décidé.

- À la création, le statut est **`EN_ATTENTE`**.
- Le conseiller passe la demande à **`ACCEPTEE`** ou **`REFUSEE`** avec un **motif obligatoire**.
- Une demande déjà traitée ne peut pas être décidée une 2e fois (erreur **409 Conflict**).
- L'identifiant du client et celui du conseiller sont lus dans le **token Keycloak**, jamais dans le corps de la requête.

| Méthode | Endpoint (via la gateway `:8888`) | Rôle |
|---|---|---|
| POST | `/api/credits` | CLIENT : déposer une demande |
| GET | `/api/credits/mine` | CLIENT : ses propres demandes |
| GET | `/api/credits/{reference}` | CLIENT (la sienne uniquement) ou CONSEILLER |
| GET | `/api/credits?from=&to=` | CONSEILLER : toutes les demandes, filtre par période |
| PUT | `/api/credits/{reference}/accept` | CONSEILLER : accepter avec un motif |
| PUT | `/api/credits/{reference}/reject` | CONSEILLER : refuser avec un motif |
| GET | `/api/credits/dashboard?from=&to=` | CONSEILLER : tableau de bord |
| GET / POST / DELETE | `/api/telegram/me`, `/api/telegram/link-code` | CLIENT : liaison du compte Telegram |

![Figure 17](captures/suite-01-depot-credit.png)  
*Figure 17 : Dépôt d'une demande de crédit : référence unique et statut EN_ATTENTE*

![Figure 18](captures/suite-02-acceptation.png)  
*Figure 18 : Acceptation de la demande avec un motif*

![Figure 19](captures/suite-03-deja-traitee.png)  
*Figure 19 : Une demande déjà traitée ne peut pas être décidée à nouveau (409 Conflict)*

## 18. Événements Kafka

`credit-service` publie un événement **après l'enregistrement en base** (`@TransactionalEventListener(phase = AFTER_COMMIT)`) : un événement n'est jamais envoyé pour une demande qui n'a pas été enregistrée.

| Topic | Événement | Moment |
|---|---|---|
| `credit-requests-created` | `CREDIT_CREATED` | Dépôt d'une demande (Angular ou Telegram) |
| `credit-requests-decided` | `CREDIT_DECIDED` | Acceptation ou refus par un conseiller |

- Les topics ont 3 partitions. La **clé Kafka est la référence de la demande** : tous les événements d'une même demande vont dans la même partition et restent dans l'ordre.
- La valeur est un JSON : `eventId` (UUID unique), `eventType`, `reference`, `clientId`, `amount`, `durationMonths`, `channel`, `status`, `decisionReason`, `decidedBy`, `occurredAt`.

![Figure 20](captures/suite-04-kafka-ui.png)  
*Figure 20 : Kafka UI : le cluster ebank*

![Figure 21](captures/suite-05-kafka-topics.png)  
*Figure 21 : Les topics credit-requests-created et credit-requests-decided*

![Figure 22](captures/suite-06-kafka-message.png)  
*Figure 22 : Un événement de crédit dans Kafka (clé = référence, valeur = JSON)*

## 19. notification-service et idempotence

`notification-service` consomme le topic `credit-requests-decided` (groupe `notification-service`) et crée une notification pour le client, avec la décision et le motif.

**Sans doublon :** l'`eventId` de chaque événement est enregistré avec une contrainte d'unicité. Si le même événement est reçu une 2e fois (rejeu, redémarrage du consommateur…), il est ignoré. Les messages vides ou illisibles sont ignorés sans bloquer le consommateur.

![Figure 23](captures/suite-07-notification-creee.png)  
*Figure 23 : Notification créée pour le client après la décision*

![Figure 24](captures/suite-08-rejeu-evenement.png)  
*Figure 24 : Rejeu du même événement dans Kafka*

![Figure 25](captures/suite-09-doublon-console.png)  
*Figure 25 : L'événement déjà traité est ignoré (doublon)*

![Figure 26](captures/suite-10-une-seule-notification.png)  
*Figure 26 : Le client n'a toujours qu'une seule notification*

## 20. Sécurité avec Keycloak

Le realm `ebank-realm` est importé automatiquement au démarrage de Keycloak (fichier `keycloak/ebank-realm-realm.json`). Il contient les rôles `CLIENT` et `CONSEILLER`, le client public `ebank-frontend` (PKCE) et les comptes de démonstration.

`credit-service` et `notification-service` sont des **resource servers OAuth2** : ils vérifient la signature des tokens JWT avec les clés publiques de Keycloak. Les rôles sont lus dans `realm_access.roles`, et l'utilisateur dans `preferred_username`.

| Rôle | Droits |
|---|---|
| `CLIENT` | Déposer une demande, voir **uniquement ses** demandes et notifications, lier son compte Telegram |
| `CONSEILLER` | Voir toutes les demandes, accepter ou refuser avec un motif, tableau de bord |

![Figure 27](captures/suite-11-keycloak-users.png)  
*Figure 27 : Comptes de démonstration dans le realm ebank-realm*

![Figure 28](captures/suite-12-keycloak-roles.png)  
*Figure 28 : Rôles CLIENT et CONSEILLER*

![Figure 29](captures/suite-13-token-client1.png)  
*Figure 29 : Obtention d'un token pour client1*

![Figure 30](captures/suite-14-depot-client1.png)  
*Figure 30 : Dépôt avec le token de client1 : le clientId vient du token*

![Figure 31](captures/suite-15-client-interdit.png)  
*Figure 31 : Un client ne peut pas voir toutes les demandes (403 Forbidden)*

![Figure 32](captures/suite-16-decision-conseiller.png)  
*Figure 32 : Décision par conseiller1 : decidedBy vient du token*

![Figure 33](captures/suite-17-mes-notifications.png)  
*Figure 33 : Un client ne voit que ses propres notifications*

## 21. Application Angular

L'application Angular (`ebank-frontend`) redirige vers la page de connexion Keycloak (`keycloak-js`, flux Authorization Code + PKCE). Un intercepteur ajoute le token à chaque appel vers la gateway et le renouvelle avant son expiration. Chaque rôle a son **propre espace**, protégé par un guard :

- **`/client`** : Nouvelle demande, Mes demandes, Mes notifications, Telegram ;
- **`/conseiller`** : Demandes de crédit, Tableau de bord.

![Figure 34](captures/suite-18-login-keycloak.png)  
*Figure 34 : Page de connexion Keycloak*

![Figure 35](captures/suite-19-espace-client.png)  
*Figure 35 : Espace client après la connexion de client1*

![Figure 36](captures/suite-20-espace-conseiller.png)  
*Figure 36 : Espace conseiller après la connexion de conseiller1*

### 21.1. Espace client

![Figure 37](captures/suite-21-angular-depot.png)  
*Figure 37 : Dépôt d'une demande depuis Angular : la référence est affichée*

![Figure 38](captures/suite-22-angular-mes-demandes.png)  
*Figure 38 : Mes demandes : statut, canal et motif*

![Figure 39](captures/suite-23-angular-notifications.png)  
*Figure 39 : Mes notifications*

### 21.2. Espace conseiller et tableau de bord

Le conseiller voit les demandes (en attente ou toutes), filtrées par période. Il ouvre une demande, saisit un **motif obligatoire**, puis l'accepte ou la refuse. Le tableau de bord affiche le nombre de demandes **en attente, acceptées et refusées**, le total et le **délai moyen de décision**, sur la période choisie.

![Figure 40](captures/suite-24-angular-traitement.png)  
*Figure 40 : Traitement d'une demande avec un motif*

![Figure 41](captures/suite-25-angular-toutes-demandes.png)  
*Figure 41 : Toutes les demandes avec leur statut*

![Figure 42](captures/suite-26-dashboard.png)  
*Figure 42 : Tableau de bord du conseiller*

![Figure 43](captures/suite-27-notification-refus.png)  
*Figure 43 : Le client reçoit la notification du refus avec le motif*

## 22. Dépôt et suivi depuis Telegram

### 22.1. Liaison du compte Telegram

1. Dans l'espace client, onglet **Telegram**, le client génère un **code à 6 chiffres**, à usage unique et valable 10 minutes.
2. Il envoie `/lier CODE` au bot Telegram.
3. L'outil MCP `lierCompteTelegram` enregistre le lien entre le **chatId Telegram** et le compte E-Bank.

Le bot identifie ensuite le client par son chatId, qui est fourni par Telegram et non saisi par l'utilisateur.

![Figure 44](captures/suite-28-angular-code-telegram.png)  
*Figure 44 : Génération du code de liaison dans Angular*

![Figure 45](captures/suite-29-telegram-liaison.png)  
*Figure 45 : Liaison du compte depuis Telegram*

![Figure 46](captures/suite-30-angular-telegram-lie.png)  
*Figure 46 : Le compte Telegram est lié*

### 22.2. Outils MCP de credit-service

`credit-service` est un serveur MCP (`/mcp`, Streamable HTTP) auquel le chatbot est connecté :

| Outil MCP | Rôle |
|---|---|
| `lierCompteTelegram` | Lie le compte Telegram avec le code généré dans Angular |
| `preparerDemandeCredit` | Vérifie le montant et la durée et retourne un **récapitulatif**, sans rien créer |
| `confirmerDemandeCredit` | Dépose la demande (canal `TELEGRAM`) **seulement** si un récapitulatif a été préparé |
| `annulerDemandeCredit` | Annule le récapitulatif |
| `mesDemandesCredit` | Extension : liste des demandes du client |
| `suiviDemandeCredit` | Extension : statut, date de décision et motif d'une demande |

**Confirmation explicite :** l'agent doit montrer le récapitulatif et attendre un « oui » dans un message suivant avant d'appeler `confirmerDemandeCredit`. Cette règle est aussi garantie **côté serveur** : sans récapitulatif préparé (et encore valable 15 minutes), `confirmerDemandeCredit` refuse de créer la demande. Une demande déposée depuis Telegram suit ensuite le même cycle qu'une demande Angular (Kafka, décision, notification).

![Figure 47](captures/suite-31-telegram-depot-confirmation.png)  
*Figure 47 : Dépôt depuis Telegram : récapitulatif, confirmation « oui », puis référence*

![Figure 48](captures/suite-32-telegram-annulation.png)  
*Figure 48 : Réponse « non » : la demande est annulée, rien n'est déposé*

![Figure 49](captures/suite-33-angular-demande-telegram.png)  
*Figure 49 : La demande Telegram apparaît dans Angular (canal TELEGRAM), la demande annulée n'existe pas*

### 22.3. Extension : suivi des demandes via Telegram

![Figure 50](captures/suite-34-telegram-suivi.png)  
*Figure 50 : Suivi des demandes et d'une demande précise depuis Telegram, avec la décision et le motif*

## 23. Lancement de la suite

1. **Kafka, Kafka UI et Keycloak** (Docker Desktop doit être démarré), à la racine du dépôt :
   ```
   docker compose up -d
   ```
    - Kafka UI : http://localhost:8090
    - Console Keycloak : http://localhost:8180 (admin / admin), realm `ebank-realm`

2. **Micro-services**, dans cet ordre : `discovery-service` → `customer-service` → `ebank-service` → `credit-service` → `notification-service` → `gateway-service` → `ebank-chatbot-service`. Pour le bot Telegram, définir `TELEGRAM_ENABLED=true`, `TELEGRAM_BOT_TOKEN` et `GROQ_API_KEY` dans la configuration d'exécution (jamais dans le code).

3. **Application Angular** :
   ```
   cd ebank-frontend
   npm install
   ng serve
   ```
   Puis ouvrir http://localhost:4200.

## 24. Comptes de démonstration

| Utilisateur | Mot de passe | Rôle | Nom |
|---|---|---|---|
| `client1` | `1234` | CLIENT | Chaimaa Zandar |
| `client2` | `1234` | CLIENT | Mohamed Alaoui |
| `conseiller1` | `1234` | CONSEILLER | Imane Bennani |

Ces comptes sont créés automatiquement à l'import du realm et servent uniquement aux tests en local.

## 25. Scénarios de test

| # | Scénario | Résultat attendu | Figure |
|---|---|---|---|
| 1 | client1 dépose 75 000 MAD sur 36 mois depuis Angular | Référence affichée, statut En attente, événement dans `credit-requests-created` | 37, 20–22 |
| 2 | conseiller1 refuse la demande avec un motif | Statut Refusée, événement dans `credit-requests-decided` | 40, 41 |
| 3 | client1 ouvre Mes notifications | Notification du refus avec le motif | 43 |
| 4 | Le même événement de décision est rejoué dans Kafka | Ignoré (doublon), toujours une seule notification | 24–26 |
| 5 | Décider une demande déjà traitée | 409 Conflict | 19 |
| 6 | client1 appelle `GET /api/credits` | 403 Forbidden | 31 |
| 7 | Un client consulte ses notifications | Seulement les siennes | 33 |
| 8 | conseiller1 consulte le tableau de bord | Compteurs par statut et délai moyen, filtrables par période | 42 |
| 9 | client1 lie son compte Telegram avec `/lier CODE` | Liaison réussie, visible dans Angular | 44–46 |
| 10 | « Je veux un crédit de 120000 MAD sur 48 mois » puis « oui » sur Telegram | Récapitulatif, puis demande créée avec canal TELEGRAM | 47, 49 |
| 11 | Nouvelle demande sur Telegram puis « non » | Annulée, aucune demande créée | 48, 49 |
| 12 | conseiller1 accepte la demande Telegram, puis le client demande le suivi sur Telegram | Statut Acceptée, date et motif | 50 |

## 26. Conclusion

La première partie du projet met en œuvre une architecture micro-services complète avec Spring Cloud (annuaire Eureka, Gateway, communication OpenFeign, tolérance aux pannes avec Resilience4J). Elle montre aussi comment un agent IA construit avec Spring AI peut exploiter ces micro-services grâce au protocole MCP, depuis une API REST, Discord ou Telegram.

La suite ajoute un processus métier complet de demande de crédit : une architecture orientée événements avec Kafka (événements ordonnés par référence, notifications sans doublon), une sécurité par rôles avec Keycloak, une application Angular avec un espace isolé par rôle, et un dépôt de demandes depuis Telegram par des outils MCP avec confirmation explicite et suivi des demandes.