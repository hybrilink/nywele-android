# Nywele et Nywele Pro : applications Android natives

Ce dossier contient deux projets Android Studio prêts à compiler :

| Projet | Application | Nom de package |
|---|---|---|
| `Nywele-Android` | Nywele (clients) | `com.hybrilink.nywele` |
| `NywelePro-Android` | Nywele Pro (coiffeurs) | `com.hybrilink.nywele.pro` |

L'interface est **dans l'application elle-même** : aucun hébergement web n'est nécessaire. Internet sert seulement aux données (Supabase), aux cartes et aux paiements.

## Ce que l'application fait en natif

- **Position :** utilise la vraie demande d'autorisation Android et le GPS du téléphone.
- **Photos :** ouvre l'appareil photo ou la galerie Android pour les réalisations, le selfie, la carte d'électeur et le tarif. Les vidéos sont aussi prises en charge.
- **Notifications Android :**
  - Nywele Pro affiche « Nouvelle commande » quand l'application est en arrière-plan.
  - Nywele affiche « Votre coiffeur est arrivé » et signale les nouveaux messages.
- **Appels, WhatsApp, e-mails et liens :** ils s'ouvrent dans l'application du téléphone qui convient.
- **Bouton retour :** il ferme d'abord la fenêtre ouverte. Sur l'écran principal, l'application passe en arrière-plan au lieu de se fermer, pour que le coiffeur continue de recevoir les commandes.
- **Démarrage :** écran de démarrage avec le logo, icône adaptative ronde ou carrée selon le téléphone, et icône monochrome pour Android 13 et plus.

## 1. Installer Android Studio (une seule fois)

1. Téléchargez Android Studio sur **developer.android.com/studio** et installez-le avec les options par défaut.
2. Au premier lancement, laissez-le télécharger le SDK Android. Prévoyez environ 3 Go et une bonne connexion.

## 2. Ouvrir un projet

1. Décompressez `Nywele-Android.zip`.
2. Dans Android Studio, choisissez **File → Open**, puis sélectionnez le dossier `Nywele-Android`.
3. Attendez la fin de **Gradle Sync** (barre en bas). La première fois, Android Studio télécharge les bibliothèques, ce qui peut prendre plusieurs minutes.
4. Si Android Studio propose « Upgrade Android Gradle Plugin », vous pouvez refuser : le projet fonctionne tel quel.

Faites la même chose pour `NywelePro-Android`.

## 3. Tester sur votre téléphone

1. Sur le téléphone, ouvrez **Paramètres → À propos du téléphone** et touchez 7 fois **Numéro de build** pour activer le mode développeur.
2. Dans **Options pour les développeurs**, activez **Débogage USB**.
3. Branchez le téléphone en USB et acceptez l'autorisation qui s'affiche.
4. Dans Android Studio, cliquez sur le bouton vert **▶ Run**. L'application s'installe et s'ouvre.

## 4. Fabriquer le fichier pour le Play Store (.aab)

1. Choisissez **Build → Generate Signed App Bundle or APK…**, puis **Android App Bundle** et **Next**.
2. Sous **Key store path**, cliquez sur **Create new…** et remplissez :
   - l'emplacement, par exemple `nywele-upload.jks` ;
   - un mot de passe fort ;
   - l'alias `nywele` ;
   - votre nom et `Hybrilink Tech`.
3. ⚠️ **Gardez ce fichier `.jks` et ses mots de passe en lieu sûr**, par exemple sur une clé USB et dans votre Google Drive. Sans eux, vous ne pourrez plus publier de mise à jour. Si vous les perdez, il faudra demander à Google une réinitialisation de la clé.
4. Choisissez **release**, puis **Create**.
5. Le fichier se trouve dans `app/release/app-release.aab`.

Vous pouvez utiliser la même clé pour les deux applications.

## 5. Envoyer sur Google Play (test fermé)

1. Ouvrez Play Console, choisissez l'application, puis **Tests → Tests fermés → Créer une version**.
2. Acceptez **Signature d'application par Google Play**, qui est recommandée.
3. Glissez le fichier `app-release.aab`, ajoutez une note de version, puis **Enregistrer** et **Publier**.
4. Ajoutez au moins 12 testeurs, de préférence 15 à 20, puis envoyez-leur le lien d'inscription.

**Important :** le nom de package est définitif sur Google Play. Si vous avez saisi un autre nom dans Play Console, remplacez `applicationId` dans `app/build.gradle.kts` avant de compiler, par exemple `applicationId = "com.votrenom.nywele"`. Ne modifiez rien d'autre.

## 6. Publier une mise à jour

1. **Modifier l'interface :** remplacez les fichiers du dossier `app/src/main/assets/www/`, par exemple `index.html`.
2. Dans `app/build.gradle.kts`, augmentez `versionCode` de 1 (2, 3, 4…) et ajustez `versionName` (`1.0.1`…).
3. Refaites l'étape 4, puis envoyez le nouveau `.aab` dans Play Console.

## Limites actuelles

- **Notifications quand l'application est fermée :** les notifications fonctionnent tant que l'application tourne, même en arrière-plan. Si l'utilisateur la ferme complètement, ou si Android l'arrête pour économiser la batterie, il ne reçoit plus rien. Pour recevoir les commandes dans ce cas, il faut ajouter **Firebase Cloud Messaging**. Il faut alors créer un projet Firebase gratuit et ajouter le fichier `google-services.json`.
- **iPhone :** une version App Store demande un Mac avec Xcode et un compte Apple Developer (99 $ par an).
