# Pixel Rift Defence

Tower defense Android en **pixel art**, hommage non-officiel au jeu
*League of Legends: Turret Defence* (Riot Games / Orange Labs, 2009),
dans l'esprit de Fieldrunners.

> Projet de fan indépendant, sans aucun asset ni marque de Riot Games.
> Noms, graphismes et sons sont originaux.

## Mécaniques (fidèles à l'original)

- **Champ ouvert** : les ennemis vont du portail d'invocation (à gauche)
  à votre nexus (à droite). Il n'y a **pas de chemin imposé ni d'obstacle** :
  placez vos tourelles où vous voulez.
- **Les tourelles bloquent les unités au sol** : placez-les pour construire un
  labyrinthe et allonger le trajet des sbires. Le jeu refuse toute pose qui
  bloquerait totalement le passage.
- **Les dragons volent** en ligne droite et ignorent vos murs.
- Ciblage du **frontmost** (ennemi le plus avancé), comme dans l'original.
- **4 tourelles améliorables** (coûts 10 / 20 / 50 / 100 or) :
  - **Bastion** (10 or) — tir rapide standard, sceptre violet gemme blanche
  - **Venin** (20 or) — dégâts sur la durée (poison), gemme verte
  - **Mortier** (50 or) — dégâts de zone + ralentissement, gemme rouge
  - **Orage** (100 or) — éclair chaîné, tourelle de nexus, gemme bleue
- 3 niveaux d'amélioration par tourelle, revente à 70 %.
- **Vagues** : sbires mêlée → mages → dragons → super sbires, et un **champion
  boss toutes les 10 vagues** (Minotaure, Momie, Pyromancienne, Maître Lame,
  Mage des Runes, Valkyrie — la Valkyrie vole).
- **Modes** : 50 Vagues (victoire à la vague 50) ou Infini.
- **Difficulté** : Normal ou Difficile (PV +50 %, or -20 %, 10 vies — 6 en Difficile).
- Appel de vague anticipé contre bonus d'or, accélération x2, pause, son.

Le jeu se lance **directement en mode paysage** et le **record** (meilleur
score + vague atteinte) est sauvegardé sur l'appareil, affiché sur l'écran
titre et sur les écrans de fin.

## Contrôles

1. Touchez une tourelle dans la boutique en bas.
2. Touchez / glissez sur l'herbe pour construire (glisser = pose multiple).
3. Touchez une tourelle posée pour l'améliorer ou la vendre.
4. Bouton « VAGUE n » pour appeler la vague suivante en avance (+or).

## Compilation

Ouvrez le dossier dans **Android Studio** (Koala ou plus récent, AGP 8.5,
SDK 34). Aucune dépendance externe : Java/Kotlin stdlib uniquement.

En ligne de commande, si Gradle est installé :

```bash
gradle wrapper      # génère gradle/wrapper/gradle-wrapper.jar
./gradlew assembleDebug
```

L'APK est généré dans `app/build/outputs/apk/debug/app-debug.apk`.

## Jouer dans le navigateur

Une version HTML5 (portage fidèle du jeu Android, un seul fichier) est servie via GitHub Pages :

**https://caxx0.github.io/pixel-rift-defence/**

- Clic + glisser (ou tactile) pour construire, mêmes mécaniques que la version Android.
- Record sauvegardé par navigateur via `localStorage`.
- Aucune dépendance : `index.html` s'ouvre aussi directement en local.

## Structure du code

```
app/src/main/java/com/pixelrift/defence/
├── MainActivity.kt          Activity plein écran
├── GameView.kt              SurfaceView + boucle de jeu + échelle pixel-perfect
└── game/
    ├── Game.kt              simulation (vagues, pathfinding, tourelles, UI)
    ├── PixelArt.kt          sprites pixel art définis en ASCII -> bitmaps
    └── Sfx.kt               effets sonores synthétisés (PCM + SoundPool)
```

Résolution virtuelle 480 px de haut (paysage), grille adaptive en largeur (cases de 44 px,
9 rangées) : le terrain remplit toute la largeur de l'écran, sans bandes noires. Mise à
l'échelle sans filtrage pour garder le rendu pixel net sur tous les écrans.
