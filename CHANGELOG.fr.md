# Journal des modifications

[English version](CHANGELOG.md)

Le `pom.xml` indique 0.1.0. Aucune étiquette ni release n'a été publiée : tout ce qui suit est sur `main`, non publié.

## Non publié

- 2026-12-22 : l'argument `serviceName` de `restartDownstreamService` est borné : 63 caractères au plus, `^[a-z0-9][a-z0-9-]*$`. Les bornes figurent dans le schéma annoncé de l'outil et le serveur les vérifie. Les majuscules, les tirets bas, les points, une valeur vide et une valeur absente sont désormais refusés. Deux nouveaux cas d'intégration sur chaque transport (30 tests).
- 2026-12-18 : métadonnées de ressource protégée (RFC 9728). Une requête refusée reçoit `WWW-Authenticate: Bearer realm="mcp-keycloak-guard", resource_metadata="..."` et `/.well-known/oauth-protected-resource` est public. Nouvelle propriété `mcp-guard.public-url`. Lancé à la main, `mcp-attest` 1.3.1 ne signale plus son constat sur les métadonnées de ressource protégée ; il signale toujours l'argument `serviceName` non borné. Un nouveau cas d'intégration sur chaque transport (26 tests).
- 2026-12-17 : Spring Boot 3.3.5 vers 3.5.16, qui fait passer Spring Security de 6.3.4 à 6.5.11 et Nimbus JOSE + JWT de 9.37.3 à 9.37.4. Les tests d'intégration passent sur les deux transports ; le comportement d'audience et de tolérance d'horloge fixé par les tests n'a pas changé.
- 2026-12-16 : transport HTTP streamable sur `/mcp`, activé avec `spring.ai.mcp.server.protocol=STREAMABLE`. SSE reste le mode par défaut. Les 12 cas d'intégration tournent maintenant sur les deux transports (24 tests).
- 2026-12-16 : mises à jour de dépendances : Spring AI 1.0.0 vers 1.1.8 (qui fait passer le SDK Java MCP de 0.10.0 à 0.18.3), Testcontainers Keycloak 4.3.1 vers 4.4.1, Testcontainers 1.21.3 vers 1.21.4, et les actions de CI. Les 12 tests d'intégration passent. Les mises à jour majeures de Spring AI sont ignorées jusqu'à une migration vers Spring Boot 4.
- 2026-12-15 : documentation : [modèle de menace et liste de contrôle de durcissement](docs/threat-model.fr.md) et [compatibilité](docs/compatibility.fr.md), en français et en anglais.
- 2026-12-15 : sept nouveaux cas d'intégration (signature falsifiée, `alg: none`, HS256, autre realm, rôle inconnu, autre client du même realm, expiration). La suite passe de 5 à 12 tests. Deux d'entre eux consignent exprès le comportement actuel : l'audience n'est pas validée, et les jetons sont acceptés dans la tolérance d'horloge de 60 secondes.
- 2026-12-15 : les mots de passe de démonstration se terminent maintenant par `-only-for-local-demo` (realm de démonstration, realm de test, administrateur de démarrage de Keycloak). Les noms d'utilisateurs ne changent pas. Si vous vous connectez à la démonstration à la main, utilisez les nouvelles valeurs.
- 2026-12-15 : fichiers `SECURITY`, `CONTRIBUTING` et `CHANGELOG`, modèles d'issues et de pull requests GitHub.
- 2026-10-15 : la sonde de santé de Docker Compose teste maintenant la disponibilité de Keycloak sur le port de gestion 9000, et `--wait` peut être utilisé avant de lancer l'application.
- 2026-10-15 : les rôles des outils sont appliqués sur les appels SSE, avec le contexte de sécurité transmis au worker Reactor qui exécute l'outil.
- 2026-09-08 : première version : un serveur MCP Spring AI dont les outils sont protégés par les rôles de realm Keycloak.
