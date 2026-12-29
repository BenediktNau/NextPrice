# NextPrice

Android-App, die den Kraftstoff-Höchstpreis von morgen zeigt. Die Daten kommen direkt vom offenen
Mobilithek-Angebot [Spritpreisdeckel](https://mobilithek.info/offers/1070746357198643200), ohne
Anmeldung und ohne eigenes Backend.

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
