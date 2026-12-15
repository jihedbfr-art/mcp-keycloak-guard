# Contribuer

[English version](CONTRIBUTING.md)

Merci de votre intérêt. C'est un petit projet de référence avec un seul mainteneur : un changement court et ciblé se relit plus facilement qu'un gros.

## Le lancer

Il faut JDK 17, Maven et un démon Docker actif.

```bash
mvn -B verify
```

Les tests d'intégration démarrent un vrai Keycloak avec Testcontainers. Comptez deux à trois minutes : un test attend environ 65 secondes l'expiration d'un jeton et de la tolérance d'horloge.

Pour essayer le serveur à la main, suivez [Essai local](README.fr.md#essai-local).

## Ce qui aide le plus

- Un test pour un cas que la suite ne couvre pas. Les frontières des jetons et des rôles sont le cœur du projet.
- Un compte rendu indiquant que le projet se construit et passe sur une version classée « non testée » dans la [compatibilité](docs/compatibility.fr.md), avec les versions utilisées.
- Une correction de la documentation, en français et en anglais.

Ouvrez d'abord une issue pour tout ce qui change le comportement : un nouveau fournisseur d'identité, l'échange de jetons (RFC 8693), la validation d'audience, ou une autre valeur par défaut. La [feuille de route](README.fr.md#suite-envisagée) dit ce qui est prévu.

## Règles pour une pull request

- Un sujet par pull request. Un changement du workflow de CI reste dans sa propre pull request, séparée du code ou du contenu.
- Ajoutez ou mettez à jour les tests de tout comportement touché. N'affaiblissez, ne désactivez et ne supprimez aucun test pour faire passer un changement. Deux tests sont des tests de caractérisation (audience et expiration) : si vous changez ce comportement exprès, changez le test et dites pourquoi.
- La documentation existe en anglais et en français, avec la même structure. Mettez les deux fichiers à jour, ou dites dans la pull request que le français demande une seconde relecture.
- Aucun vrai secret, jeton ou adresse. Les valeurs de démonstration gardent le suffixe `-only-for-local-demo`.
- Les messages de commit suivent le style existant : `fix:`, `feat:`, `test:`, `docs:`, `chore:`.
- En contribuant, vous acceptez que votre changement soit publié sous [licence MIT](LICENSE).

## À quoi vous attendre

Je vise une réponse sous une semaine, parfois plus. Une pull request fermée n'est pas un jugement sur vous ; la raison figurera dans le commentaire.
