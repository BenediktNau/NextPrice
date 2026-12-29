# NextPrice

Android-App, die den Kraftstoff-Höchstpreis von morgen zeigt. Die Daten kommen direkt vom offenen
Mobilithek-Angebot [Spritpreisdeckel](https://mobilithek.info/offers/1070746357198643200), ohne
Anmeldung und ohne eigenes Backend.

<p align="center">
  <img src="docs/preis.png" width="24%" alt="Preisansicht mit dem Höchstpreis für morgen">
  <img src="docs/trend.png" width="24%" alt="Trend mit Verlauf und Schätzung">
  <img src="docs/einstellungen.png" width="24%" alt="Einstellungen mit App-Update">
  <img src="docs/hell.png" width="24%" alt="Preisansicht im hellen Design">
</p>

Widgets für den Startbildschirm:

<p align="center"><img src="docs/widgets.png" width="70%" alt="Vier Widgets: eine Sorte, alle Sorten, kompakt und Verlauf"></p>

Die Preise in den Bildern sind Beispielwerte.

## Aufbau

- `data/`: Abruf, Verlauf auf dem Handy, Schätzung
- `ui/`: Preis, Trend und Einstellungen, wischbar
- `widget/`: vier Widgets (kompakt, eine Sorte, alle Sorten, Verlauf)
- `update/`: App-Updates aus den GitHub-Releases

Die Mobilithek liefert nur den neuesten Höchstpreis. Den Verlauf sammelt jedes Handy ab der Installation,
im Hintergrund alle zwei Stunden.

Bis zum Start des Spritpreisdeckels im Januar 2027 liefert die Mobilithek nur Testdaten.

## Bauen

    ./gradlew :app:testDebugUnitTest :app:assembleDebug

## Releases

Jeder Push auf `main` testet, baut eine signierte APK und legt sie als Release ab. Dafür einmal auf dem
eigenen Rechner `scripts/setup-signing.sh` ausführen (JDK, openssl und angemeldete gh-CLI nötig).
Schlüssel und Passwort sicher aufbewahren: Ohne sie nimmt die App keine Updates mehr an.

Die App findet Updates nur, wenn das Repo öffentlich ist.
