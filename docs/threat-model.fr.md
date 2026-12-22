# Modèle de menace et durcissement

[English version](threat-model.md)

Cette page dit ce que `mcp-keycloak-guard` protège, ce qu'il croit sur parole, ce que les tests d'intégration démontrent et ce qu'il ne couvre pas. Elle décrit la version 0.1.0 telle que lue dans le code et les tests le 15 décembre 2026. Ce n'est ni un audit de sécurité ni une certification.

## Ce qui est protégé

Deux outils de démonstration : `getServerStatus` (rôle de realm `mcp-reader`) et `restartDownstreamService` (rôle de realm `mcp-admin`). L'idée : un jeton valide ne suffit pas, chaque appel d'outil est vérifié d'après les rôles de l'appelant.

## Qui intervient

- **Client MCP** (un agent ou une application) : détient un jeton porteur et l'envoie sur la connexion SSE (`/sse`) et sur chaque requête de message (`/mcp/message`).
- **Keycloak** : émet les jetons. Le serveur fait confiance aux clés de signature publiées par le realm désigné dans `issuer-uri`.
- **Ce serveur** : valide le jeton, convertit les rôles et exécute `@PreAuthorize` sur chaque méthode d'outil.

## Ce qui est cru sur parole

| Ce qui est cru | Pourquoi c'est important |
|---|---|
| Le realm derrière `issuer-uri` | Quiconque peut émettre dans ce realm un jeton portant un rôle `mcp-*` peut appeler les outils. L'administration du realm fait partie de la frontière de confiance. |
| `realm_access.roles` dans le jeton | Seul claim utilisé pour l'autorisation. Les rôles de client (`resource_access`) ne sont pas lus, car `jihedailabs.keycloak.resource-id` n'est pas défini. |
| TLS entre client et serveur, et entre serveur et Keycloak | La démonstration utilise du HTTP simple et un realm avec `sslRequired: none`. Voir la liste de contrôle ci-dessous. |

## Ce que les tests démontrent

Les tests d'intégration tournent contre un vrai Keycloak (`GuardedToolsIT`). Chaque ligne est un test.

| Cas | Résultat |
|---|---|
| Aucun jeton, ou la chaîne `invalid-token` | 401 sur `/sse` |
| Claims admin signés avec une autre clé RSA, en reprenant un identifiant de clé réel | 401 |
| Jeton non signé (`alg: none`) | 401 |
| Jeton HS256 | 401 |
| Jeton valide d'un autre realm, l'utilisateur y détient `mcp-admin` | 401 |
| Jeton de lecteur | outil de statut autorisé, outil admin refusé (erreur d'outil MCP) |
| Jeton d'admin | les deux outils autorisés |
| Utilisateur sans rôle MCP, ou avec un seul rôle inconnu | les deux outils refusés |
| Jeton admin, `serviceName` absent, vide, trop long ou avec d'autres caractères | refusé (erreur d'outil MCP) |
| Appel admin, puis nouvel appel avec le jeton du lecteur | le lecteur reste refusé (pas de fuite de contexte) |
| Clients lecteur et admin en même temps | chacun garde ses propres rôles |

Ce sont des contrôles sur quelques requêtes, pas un test de charge ni une preuve qu'aucun contournement n'existe.

## Lacunes connues, montrées par des tests

Deux comportements sont figés par des tests qui disent décrire l'état actuel, sans l'approuver.

1. **L'audience n'est pas validée.** Le serveur de ressources contrôle la signature, l'émetteur et l'expiration. Un jeton émis pour un autre client du même realm (`other-client` dans le realm de test) ouvre une session et peut appeler les outils que permettent les rôles de son utilisateur. Si plusieurs applications partagent un realm, le jeton de chacune porte ici les mêmes rôles `mcp-*`. Pour fermer cette porte : ajouter un mappeur d'audience dans Keycloak, puis un validateur d'audience dans le `JwtDecoder`. Le jour où il existe, le test `tokenIssuedForAnotherClientOfTheSameRealmIsCurrentlyAccepted` devra attendre un 401. Ce n'est pas implémenté.
2. **Les jetons survivent à leur expiration, de la tolérance d'horloge.** La tolérance par défaut de Spring Security est de 60 secondes. Dans le test, un jeton d'une seconde fonctionne encore quelques secondes après son expiration et il est refusé au bout de 65 secondes. Réduire la tolérance revient à celui qui déploie ; ce n'est pas modifié ici.

## Non couvert

- **Jetons volés.** Un jeton porteur sert à quiconque le détient, jusqu'à son expiration. Il n'y a ni liaison à l'émetteur (DPoP, TLS mutuel) ni introspection : révoquer une session dans Keycloak n'arrête pas un jeton déjà émis avant son expiration.
- **Délégation.** Un agent qui agit au nom d'un utilisateur (échange de jetons OAuth 2.0, RFC 8693) n'est pas implémenté ; voir la feuille de route du README.
- **Arguments des outils.** `serviceName` est limité à 63 caractères respectant `^[a-z0-9][a-z0-9-]*$`, vérifiés par le serveur. C'est un contrôle de format, pas une liste d'autorisation : il ne dit pas si l'appelant a le droit de redémarrer ce service précis. Spring AI n'applique pas le schéma : un outil que vous ajoutez doit valider ses propres arguments.
- **Piste d'audit.** Le serveur n'écrit pas de journal des décisions d'autorisation.
- **Liste des outils.** Savoir si un lecteur voit le nom de l'outil admin dans la liste n'a pas été testé.
- **Conversion des noms de rôles.** Le convertisseur met les noms en majuscules : deux rôles qui ne diffèrent que par la casse donnent la même autorité. Cela vient de la lecture du code du convertisseur de `spring-keycloak-toolkit` 0.1.1 et n'a pas été testé.
- **La protection CSRF est désactivée.** C'est voulu pour un serveur qui n'accepte que des jetons porteurs et ne pose pas de cookie. Cela devient un problème si des sessions par cookie sont un jour ajoutées.
- **Points d'accès ouverts.** `/actuator/health` et `/actuator/info` sont ouverts sans jeton, volontairement, pour les sondes. Il en va de même pour `/.well-known/oauth-protected-resource` (RFC 9728), qui ne fait que nommer la ressource et le realm Keycloak émetteur des jetons. Le nom de la ressource vient de `mcp-guard.public-url`, pas de la requête : un en-tête `Host` falsifié ne peut pas le changer ; à régler sur l'URL réellement utilisée par les clients.

## Liste de contrôle avant un vrai déploiement

- Placer TLS devant le serveur (reverse proxy ou ingress) et mettre `sslRequired` à `external` ou `all` sur le realm Keycloak.
- Remplacer le realm de démonstration, ses utilisateurs et ses mots de passe. Les fichiers sous `docker/` et `src/test/resources/` servent aux essais locaux.
- Donner à chaque client sa propre audience et la valider ; si ce n'est pas possible, garder les rôles MCP sur un realm qui ne sert que des serveurs MCP.
- Raccourcir la durée de vie du jeton d'accès dans Keycloak ; décider de la tolérance d'horloge.
- N'exposer `/actuator` que pour ce dont les sondes ont besoin.
- Épingler l'image Keycloak à une étiquette que vous avez testée, et tenir à jour Spring Boot, Spring AI et le SDK MCP ; voir la [compatibilité](compatibility.fr.md).
- Ne pas journaliser les en-têtes `Authorization`.
- Traiter les arguments des outils comme une entrée non fiable.
