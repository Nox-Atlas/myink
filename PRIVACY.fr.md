# Confidentialité de MyInk

Mise à jour : 27 décembre 2026

[English](PRIVACY.md)

MyInk est une appli de prise de notes pour tablettes Android. Son développeur n'a aucun serveur et ne reçoit aucune donnée de l'appli. Elle ne contient ni publicité, ni statistiques, ni traçage, ni rapport de plantage qui lui soit propre.

## Tes notes

Les notes, tâches, PDF importés, images et réglages sont dans le stockage privé de l'appli. Ils n'en sortent que dans ces cas :

- **Tu exportes, partages ou copies.** Le contenu va là où tu l'envoies.
- **Tu exportes vers Obsidian.** Le PDF et une note avec le texte reconnu vont dans le dossier choisi. Si une autre appli synchronise ce dossier, sa politique s'applique.
- **Tu actives Google Drive ou Todoist**, ou tu utilises l'IA en ligne avec ta propre clé (voir plus bas).
- **Tu ouvres un lien** : l'adresse va au navigateur ou à l'appli de courrier.
- **La sauvegarde Android est active** : Android peut inclure des données de l'appli dans ton compte Google. Cela se règle dans les paramètres de l'appareil.

Le presse-papiers de l'appli garde tes 20 dernières copies, sur cet appareil seulement.

## Google Drive (facultatif, désactivé par défaut)

- MyInk demande seulement l'autorisation `drive.file` : elle ne voit que les fichiers qu'elle a créés.
- Elle enregistre les carnets, leurs fichiers importés, une copie PDF, la liste de tâches et les termes masqués du graphe dans un dossier « MyInk » de **ton** Drive, et les relit pour synchroniser tes appareils.
- L'appareil retient l'adresse du compte connecté et la liste des fichiers synchronisés.
- Les données circulent directement entre l'appareil et Google. Elles ne sont ni vendues, ni partagées, ni utilisées pour la publicité ou l'entraînement de modèles.

Réglages → Google Drive → Déconnecter retire l'accès. Les notes restent sur l'appareil et dans ton Drive ; supprime le dossier pour effacer ces copies.

L'usage des informations reçues des API Google respecte les [règles de Google sur les données utilisateur](https://developers.google.com/terms/api-services-user-data-policy), y compris l'usage limité.

## Reconnaissance d'écriture (facultatif, désactivé par défaut)

Google ML Kit lit l'écriture et les PDF importés sur l'appareil : ni l'écriture, ni les pages, ni le texte reconnu ne sont envoyés. L'index de recherche reste sur l'appareil. Quand la fonction est active, les modèles sont téléchargés depuis Google, et ML Kit envoie à Google des données d'usage et de diagnostic sur lui-même (appareil, appli, identifiants, performances, erreurs) : [détail publié par Google](https://developers.google.com/ml-kit/android-data-disclosure).

## IA (facultatif)

- **Sur la tablette** : les modèles viennent de Hugging Face quand tu les télécharges ; ce site voit ton adresse IP. Les résumés se font ensuite hors ligne.
- **Avec ta clé Claude ou Gemini** : la clé est chiffrée sur l'appareil. Seul ce que tu demandes de résumer ou d'expliquer est envoyé, avec une image de la page si tu actives cette option, directement à [Anthropic](https://www.anthropic.com/legal/privacy) ou [Google](https://policies.google.com/privacy), selon leurs conditions.

## Todoist (facultatif)

Avec ton propre jeton, chiffré sur l'appareil, les tâches sont synchronisées directement avec Todoist : titres, notes, dates, répétitions, état, sous-tâches, noms des listes, et nom du carnet et de la page liés. Voir la [politique de Todoist](https://www.todoist.com/privacy). Déconnecter supprime le jeton.

## Sons de concentration

Les sons de nature sont téléchargés à ta demande depuis les versions GitHub du projet d'origine, Openink ; GitHub voit ton adresse IP. Les sons que tu ajoutes restent sur l'appareil.

## Autorisations

Internet et état du réseau (fonctions ci-dessus), notifications (téléchargements, rappels, minuteur), alarmes exactes (rappels à l'heure), démarrage et travail en arrière-plan (synchronisation, rappels, téléchargements, sons). Aucune autorisation d'accès au stockage : les fichiers sont choisis avec le sélecteur d'Android.

## Effacer tes données

Désinstaller MyInk efface tout ce qui est sur l'appareil.

## Contact

https://github.com/nox-atlas/myink/issues
