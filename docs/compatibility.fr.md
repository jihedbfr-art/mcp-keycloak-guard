# Compatibilité

[English version](compatibility.md)

Ce avec quoi `mcp-keycloak-guard` 0.1.0 est construit et testé, d'après `pom.xml`, l'arbre de dépendances résolu et les tests, le 15 décembre 2026. Ce qui n'est pas listé comme testé ne l'a pas été.

## Testé

| Composant | Version | Origine |
|---|---|---|
| Java | 17 (Temurin en CI, 17.0.11 en local) | `java.version` dans `pom.xml`, `ci.yml` |
| Spring Boot | 3.3.5 | parent de `pom.xml` |
| Spring Security | 6.3.4 (serveur de ressources, JOSE) | résolu par Spring Boot 3.3.5 |
| Nimbus JOSE + JWT | 9.37.3 | résolu par Spring Security |
| Spring AI | 1.0.0, starter `spring-ai-starter-mcp-server-webmvc` | `spring-ai-bom` dans `pom.xml` |
| SDK Java MCP | 0.10.0 (`io.modelcontextprotocol.sdk:mcp`) | résolu par Spring AI 1.0.0 |
| Révision du protocole MCP | `2024-11-05` est la chaîne de révision trouvée dans la classe de schéma du SDK | lue dans le jar ; non vérifiée avec des clients d'autres révisions |
| Transport | SSE : `/sse` et `/mcp/message` ; serveur de type `SYNC` | `application.yml`, README |
| Keycloak (tests d'intégration) | `quay.io/keycloak/keycloak:26.7.1` | valeur par défaut de `GuardedToolsIT`, lue dans la propriété système `keycloak.container.image` |
| Keycloak (démonstration locale) | `quay.io/keycloak/keycloak:26.0` | `docker/docker-compose.yml` |
| `spring-keycloak-toolkit` | v0.1.1, via JitPack | `pom.xml` |
| Testcontainers Keycloak | 4.3.1 | `pom.xml` |

Les tests d'intégration demandent un démon Docker actif. `mvn -B verify` dure environ 65 secondes de plus que les autres tests, parce qu'un test attend l'expiration d'un jeton puis la fin de la tolérance d'horloge.

## Non testé

- Les autres versions de Keycloak que les deux ci-dessus.
- Spring Boot, Spring Security ou Spring AI dans d'autres versions que celles ci-dessus, y compris Spring Boot 4 et les versions plus récentes de Spring AI.
- Les transports HTTP streamable ou stdio. Cette version de Spring AI expose SSE ; un POST direct sur `/mcp` renvoie 404.
- D'autres fournisseurs d'identité. Seuls les rôles de realm Keycloak sont convertis.
- Windows, macOS ou Java 21 comme environnement d'exécution. La CI tourne sous Ubuntu avec Java 17.

## Changer une version

Mettre à jour un composant à la fois et lancer `mvn -B verify`. Un test de frontière qui échoue est le signal de lire les notes de version avant de livrer : les tests de `GuardedToolsIT` couvrent les jetons refusés, les contrôles de rôles et les deux comportements décrits dans le [modèle de menace](threat-model.fr.md).
