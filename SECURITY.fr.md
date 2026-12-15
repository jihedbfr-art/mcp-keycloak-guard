# Politique de sécurité

[English version](SECURITY.md)

## Versions prises en charge

Uniquement la branche `main` actuelle. Le `pom.xml` indique 0.1.0 ; aucune étiquette ni release n'a encore été publiée, il n'y a donc pas de ligne plus ancienne prise en charge.

## Signaler une vulnérabilité

Écrivez à `contact@winnemchi.tn` avec l'objet `mcp-keycloak-guard security`. Merci de ne pas ouvrir d'issue publique pour ce qui est exploitable.

Dans un signalement, il est utile d'indiquer le commit ou la version, ce que vous avez fait, ce que vous attendiez et ce qui s'est passé, ainsi qu'un moyen de reproduire. Utilisez des jetons de test et un realm jetable. N'envoyez jamais de vrai jeton, mot de passe ou clé.

C'est un projet tenu par une seule personne. Je vise un accusé de réception sous sept jours et une réponse sur ce que je compte faire. Je ne peux pas promettre de date de correction, et il n'y a pas de prime. Si un correctif se justifie, nous conviendrons d'une date de divulgation et je vous citerai si vous le souhaitez.

## Ce qui entre dans le périmètre

Dans le périmètre : le code de ce dépôt, sa configuration, et tout passage de la documentation qui mènerait à une configuration plus faible que ce que le texte affirme.

Déjà documenté, et pas une vulnérabilité en soi : les lacunes du [modèle de menace](docs/threat-model.fr.md), comme l'audience non validée et les jetons acceptés dans la tolérance d'horloge. Une proposition concrète pour en fermer une est la bienvenue sous forme de pull request ou d'issue ordinaire.

Hors périmètre : le realm de démonstration et ses utilisateurs. Leurs mots de passe portent le suffixe `-only-for-local-demo` et ne servent qu'aux essais locaux et aux tests. Les problèmes de Keycloak, de Spring ou du SDK MCP eux-mêmes relèvent de ces projets.
