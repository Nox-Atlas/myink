<img src="docs/icon.svg" alt="" width="96">

# MyInk

[English](README.md)

Une appli de prise de notes pour tablettes Android avec stylet : encre sensible à la pression, annotation de PDF, formulaires, tâches. Sans publicité, sans compte obligatoire, et les carnets restent sur la tablette.

| | |
|---|---|
| ![Éditeur, thème clair](docs/screenshots/editeur-clair.png) | ![Éditeur, thème sombre](docs/screenshots/editeur-sombre.png) |

## Fonctions

- **Stylos** : sept types, stylos favoris, sensibilité à la pression réglable, grain du crayon.
- **Carnets** : pages ou canevas infini, formes, tableaux, notes adhésives, règle, lasso, pointeur laser, pages formulaires.
- **PDF** : import et annotation ; export en PDF, en PNG et vers un dossier Obsidian.
- **Organisation** : dossiers, étiquettes, graphe des notes liées, tâches avec rappels (Todoist facultatif), minuteur de concentration.
- **Facultatif, désactivé par défaut** : synchronisation Google Drive, reconnaissance et recherche d'écriture, résumés par IA sur la tablette ou avec ta propre clé Claude ou Gemini.

## Installation

Android 10 ou plus récent, tablette ARM.

- **Avec F-Droid** (propose les mises à jour automatiquement) : ajoute ce dépôt, partagé avec Séance et Nexora :
  `https://nox-atlas.github.io/seance/fdroid/repo?fingerprint=9A15E0437E1156695D478CC96E68B553828CAB6632FB873A2C129A531F002107`
- **Manuellement** : télécharge l'APK de la [dernière version](https://github.com/nox-atlas/myink/releases/latest).

Installe toujours par-dessus la version actuelle : désinstaller efface les notes de la tablette.

Empreinte SHA-256 du certificat de l'appli :

```
0f30ec66cb0b8b741c8f57c6c03949b83266e1e40c5ca93189a3a84f2204be1a
```

## Composants Google

La reconnaissance d'écriture utilise ML Kit et la synchronisation Drive utilise les services Google Play. Les deux sont propriétaires : MyInk n'est donc pas dans le catalogue officiel de F-Droid. Tout le reste fonctionne sans eux.

Détails : [confidentialité](PRIVACY.fr.md).

## Limites connues

- Testée sur une seule tablette (Samsung SM-X520, Android 17).
- Exporte ce qui est important : une synchronisation n'est pas une sauvegarde garantie.

## Compilation

Il faut le JDK 17 et le SDK Android 35.

```
./gradlew testReleaseUnitTest assembleRelease
```

Sans fichier `keystore.properties`, l'APK sort non signé. Dans une version que tu signes toi-même, Drive ne marche qu'après avoir créé un client OAuth Android dans ton propre projet Google Cloud (nom du package, SHA-1 de ta clé, API Drive activée). Aucun secret ne va dans le code.

## Licence et crédits

[GPL-3.0](LICENSE). MyInk est une version modifiée d'[Openink](https://github.com/Parth-Kinkar/openink) 2.7.2 de Parth Kinkar, modifiée depuis décembre 2026 ; voir le [journal des versions](CHANGELOG.md). Elle n'est pas affiliée à Openink, Google, Obsidian, Todoist ou Anthropic.
