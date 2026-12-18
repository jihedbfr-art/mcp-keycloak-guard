# mcp-keycloak-guard

[Read in English](README.md)

Serveur MCP de démonstration qui contrôle l'accès à chaque outil selon les rôles Keycloak de l'appelant.

## Problème traité

Un jeton valide identifie l'appelant. Il ne suffit pas à déterminer quels outils il peut exécuter. Ce projet associe le serveur MCP de Spring AI au serveur de ressources OAuth2 de Spring Security. Les rôles du jeton Keycloak deviennent des autorisations Spring ; chaque méthode exposée comme outil porte sa propre règle `@PreAuthorize`.

Le rôle `mcp-reader` donne accès à l'outil de lecture. L'outil d'administration exige `mcp-admin`. Le test d'intégration couvre le trajet SSE/MCP complet : une connexion sans jeton ou avec un jeton invalide reçoit HTTP 401, le lecteur obtient une erreur MCP sur l'outil d'administration et l'administrateur peut l'appeler. Un utilisateur de test sans rôle MCP est refusé sur les deux outils.

## Essai local

Docker, Java 17 et Maven sont nécessaires. Depuis la racine du dépôt :

```bash
docker compose -f docker/docker-compose.yml up -d
mvn spring-boot:run
```

Par défaut, le serveur parle **SSE** : connexion sur `/sse`, messages JSON-RPC sur `/mcp/message`. Le client MCP doit envoyer son jeton sur les deux requêtes. Un POST direct sur `/mcp` renvoie 404 dans ce mode.

Une requête refusée reçoit maintenant `WWW-Authenticate: Bearer realm="mcp-keycloak-guard", resource_metadata="<url>"`, et `/.well-known/oauth-protected-resource` (sans jeton) renvoie la ressource et le realm Keycloak émetteur des jetons, comme le décrit la RFC 9728. Régler `mcp-guard.public-url` sur l'URL utilisée par les clients ; par défaut `http://localhost:<port>`.

Pour servir du **HTTP streamable** à la place (un seul point d'entrée, `/mcp`), définir `spring.ai.mcp.server.protocol=STREAMABLE`, ou la variable d'environnement `SPRING_AI_MCP_SERVER_PROTOCOL=STREAMABLE`. Les deux transports s'excluent : un mode par exécution. Les mêmes 12 cas d'intégration tournent sur les deux.

Pour reproduire le parcours lecteur/administrateur automatisé avec Docker actif :

```bash
mvn verify
```

Le test obtient les jetons de son domaine Keycloak, ouvre les connexions SSE authentifiées et appelle les deux outils avec un client MCP. Il essaie de nouveau le jeton lecteur après l'appel administrateur, puis lance deux clients simultanés pour détecter une fuite de contexte. Ce dernier contrôle ne constitue pas un test de charge.

## Organisation

- [`SecurityConfig`](src/main/java/dev/jihed/mcpguard/config/SecurityConfig.java) exige un JWT valide pour les requêtes autres que les contrôles de santé.
- [`GuardedTools`](src/main/java/dev/jihed/mcpguard/tools/GuardedTools.java) applique une règle de rôle à chacun des deux outils de démonstration.
- [`SecurityContextPropagationConfig`](src/main/java/dev/jihed/mcpguard/config/SecurityContextPropagationConfig.java) transmet le contexte de sécurité de la requête au worker Reactor qui exécute l'outil.
- [`spring-keycloak-toolkit`](https://github.com/jihedbfr-art/spring-keycloak-toolkit) convertit les rôles du domaine Keycloak en autorisations Spring Security.
- Le transport MCP est fourni par `spring-ai-starter-mcp-server-webmvc` sur `/sse` et `/mcp/message`.

## Limites

Le projet ne gère pas l'échange de jetons OAuth2 pour la délégation d'un agent au nom d'un utilisateur. Le domaine de démonstration fourni pour l'application a deux rôles et deux utilisateurs ; le domaine réservé aux tests ajoute un utilisateur sans rôle MCP. Aucun des deux n'est une configuration de production.

Le test `GuardedToolsIT` utilise Keycloak avec Testcontainers et un client MCP SSE. Il nécessite un moteur Docker actif. Le refus d'un outil est transmis comme erreur MCP, pas comme HTTP 403 ; la connexion non authentifiée reçoit HTTP 401.

Le [modèle de menace](docs/threat-model.fr.md) liste ce que les tests démontrent, deux comportements qu'ils figent exprès (l'audience n'est pas validée, les jetons survivent à leur expiration de la tolérance d'horloge) et une liste de contrôle de durcissement. Les versions testées sont dans la [compatibilité](docs/compatibility.fr.md).

## Suite envisagée

- Étendre le contrôle de concurrence au-delà de deux clients et vérifier les transports futurs.
- Ajouter un second jeu d'outils indépendant pour tester le même modèle d'accès.
- Étudier les portées OAuth2 par outil et la délégation par échange de jetons.

## Licence

MIT — voir [LICENSE](LICENSE).
