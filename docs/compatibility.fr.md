# Compatibilité

[English version](compatibility.md)

Ce avec quoi `mcp-keycloak-guard` 0.1.0 est construit et testé, d'après `pom.xml`, l'arbre de dépendances résolu et les tests, le 15 décembre 2026. Ce qui n'est pas listé comme testé ne l'a pas été.

## Testé

| Composant | Version | Origine |
|---|---|---|
| Java | 17 (Temurin en CI, 17.0.11 en local) | `java.version` dans `pom.xml`, `ci.yml` |
| Spring Boot | 3.5.16 | parent de `pom.xml` |
| Spring Security | 6.5.11 (serveur de ressources, JOSE) | résolu par Spring Boot 3.5.16 |
| Nimbus JOSE + JWT | 9.37.4 | résolu par Spring Security |
| Spring AI | 1.1.8, starter `spring-ai-starter-mcp-server-webmvc` | `spring-ai-bom` dans `pom.xml` |
| SDK Java MCP | 0.18.3 (`io.modelcontextprotocol.sdk:mcp`, avec `mcp-core` et `mcp-spring-webmvc`) | résolu par Spring AI 1.1.8 |
| Révision du protocole MCP | `2025-11-25` est la dernière chaîne de révision de la classe de schéma du SDK ; les classes du transport SSE renvoient encore à `2024-11-05` | lue dans le jar ; non vérifiée avec des clients d'aucune révision |
| Transport | SSE par défaut : `/sse` et `/mcp/message` ; HTTP streamable sur `/mcp` avec `spring.ai.mcp.server.protocol=STREAMABLE` ; serveur de type `SYNC` | `application.yml`, README |
| Keycloak (tests d'intégration) | `quay.io/keycloak/keycloak:26.7.1` | valeur par défaut de `GuardedToolsIT`, lue dans la propriété système `keycloak.container.image` |
| Keycloak (démonstration locale) | `quay.io/keycloak/keycloak:26.0` | `docker/docker-compose.yml` |
| `spring-keycloak-toolkit` | v0.1.1, via JitPack | `pom.xml` |
| Testcontainers Keycloak | 4.4.1 | `pom.xml` |

Les tests d'intégration demandent un démon Docker actif. `mvn -B verify` dure environ 65 secondes de plus que les autres tests, parce qu'un test attend l'expiration d'un jeton puis la fin de la tolérance d'horloge.

## Non testé

- Les autres versions de Keycloak que les deux ci-dessus.
- Spring Boot, Spring Security ou Spring AI dans d'autres versions que celles ci-dessus, y compris Spring Boot 4 et Spring AI 2.x. La mise à jour Dependabot vers Spring AI 2.1.0 a fait échouer les 12 tests d'intégration sous Spring Boot 3.3.5 (`NoClassDefFoundError` sur une annotation Jackson) ; je l'interprète comme une exigence de Boot 4, sans avoir lu les notes de version.
- Le transport stdio, et les clients MCP autres que le client du SDK et l'outil lancé à la main (`mcp-attest` 1.3.1, mode streamable, décisions par rôle d'outil seulement ; il n'a pas exercé l'audience, l'expiration ni l'émetteur).
- D'autres fournisseurs d'identité. Seuls les rôles de realm Keycloak sont convertis.
- Windows, macOS ou Java 21 comme environnement d'exécution. La CI tourne sous Ubuntu avec Java 17.

## Changer une version

Mettre à jour un composant à la fois et lancer `mvn -B verify`. Un test de frontière qui échoue est le signal de lire les notes de version avant de livrer : les tests de `GuardedToolsIT` couvrent les jetons refusés, les contrôles de rôles et les deux comportements décrits dans le [modèle de menace](threat-model.fr.md).
