# NextPrice

Android-App, die den Kraftstoff-Höchstpreis von morgen zeigt. Die Daten kommen direkt vom offenen
Mobilithek-Angebot [Spritpreisdeckel](https://mobilithek.info/offers/1070746357198643200), ohne
Anmeldung und ohne eigenes Backend.

## Stand

- Fertig: Abruf und Auswertung der Höchstpreise (`data/`), App-Updates aus den GitHub-Releases (`update/`)
- Offen: Preisansicht, Trend mit Schätzung, Widgets

Bis zum Start des Spritpreisdeckels im Januar 2027 liefert die Mobilithek nur Testdaten.

## Bauen

    ./gradlew :app:testDebugUnitTest :app:assembleDebug

## Releases

Jeder Push auf `main` testet, baut eine signierte APK und legt sie als Release ab. Dafür einmal auf dem
eigenen Rechner `scripts/setup-signing.sh` ausführen (JDK, openssl und angemeldete gh-CLI nötig).
Schlüssel und Passwort sicher aufbewahren: Ohne sie nimmt die App keine Updates mehr an.

Die App findet Updates nur, wenn das Repo öffentlich ist.
