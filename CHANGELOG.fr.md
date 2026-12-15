# Journal des modifications

[English version](CHANGELOG.md)

Le `pom.xml` indique 0.1.0. Aucune étiquette ni release n'a été publiée : tout ce qui suit est sur `main`, non publié.

## Non publié

- 2026-12-15 : documentation : [modèle de menace et liste de contrôle de durcissement](docs/threat-model.fr.md) et [compatibilité](docs/compatibility.fr.md), en français et en anglais.
- 2026-12-15 : sept nouveaux cas d'intégration (signature falsifiée, `alg: none`, HS256, autre realm, rôle inconnu, autre client du même realm, expiration). La suite passe de 5 à 12 tests. Deux d'entre eux consignent exprès le comportement actuel : l'audience n'est pas validée, et les jetons sont acceptés dans la tolérance d'horloge de 60 secondes.
- 2026-12-15 : les mots de passe de démonstration se terminent maintenant par `-only-for-local-demo` (realm de démonstration, realm de test, administrateur de démarrage de Keycloak). Les noms d'utilisateurs ne changent pas. Si vous vous connectez à la démonstration à la main, utilisez les nouvelles valeurs.
- 2026-12-15 : fichiers `SECURITY`, `CONTRIBUTING` et `CHANGELOG`, modèles d'issues et de pull requests GitHub.
- 2026-10-15 : la sonde de santé de Docker Compose teste maintenant la disponibilité de Keycloak sur le port de gestion 9000, et `--wait` peut être utilisé avant de lancer l'application.
- 2026-10-15 : les rôles des outils sont appliqués sur les appels SSE, avec le contexte de sécurité transmis au worker Reactor qui exécute l'outil.
- 2026-09-08 : première version : un serveur MCP Spring AI dont les outils sont protégés par les rôles de realm Keycloak.
