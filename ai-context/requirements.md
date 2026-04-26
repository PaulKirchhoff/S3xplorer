# Requirements

## 1. Ziel

Es soll ein JetBrains-Plugin entstehen, das über den **offiziellen JetBrains Marketplace** installierbar ist und nach Möglichkeit in mehreren JetBrains IDEs funktioniert. Das Plugin soll sauber architektonisch aufgebaut, reaktiv implementiert und langfristig wartbar sein.

## 2. Produktvision

Das Plugin bietet eine benutzerfreundliche Oberfläche zur Arbeit mit einer Ceph-/S3-nahen Datenquelle beziehungsweise einer vergleichbaren Storage-Funktionalität innerhalb von JetBrains IDEs. Es soll den Kernnutzen schnell liefern, ohne die IDE zu verlangsamen oder die Architektur zu verunreinigen.

## 3. Fachliche Anforderungen

### R1 — Verbindungen verwalten
Der Benutzer kann eine oder mehrere Verbindungen konfigurieren.

**Muss unterstützen:**
- Anzeigename
- Endpoint
- Region, sofern benötigt
- Access Key
- Secret Key
- Path-Style-Option
- optional weitere Ceph-/S3-relevante Parameter

### R2 — Verbindung testen
Der Benutzer kann eine Verbindung testen und erhält ein klares Ergebnis:
- erfolgreich
- Authentifizierungsfehler
- Autorisierungsfehler
- Endpoint nicht erreichbar
- Timeout
- sonstiger Infrastrukturfehler

### R3 — Buckets auflisten
Der Benutzer kann Buckets der ausgewählten Verbindung sehen.

### R4 — Objekte durchsuchen
Der Benutzer kann Objekte innerhalb eines Buckets durchsuchen.

**Soll vorbereiten:**
- Prefix-Navigation
- Lazy Loading / Pagination
- Anzeige von Metadaten wie Größe und Last Modified

### R5 — Refresh
Der Benutzer kann Listen manuell aktualisieren.

### R6 — Einstellungen speichern
Nicht-sensitive Konfiguration wird dauerhaft gespeichert.

### R7 — Credentials sicher speichern
Sensitive Zugangsdaten werden nicht im Klartext in normaler State-Persistenz abgelegt.

## 4. Nicht-funktionale Anforderungen

### N1 — Marketplace-Fähigkeit
Das Plugin muss packaging- und metadatenfähig für den JetBrains Marketplace sein.

### N2 — Cross-IDE-Kompatibilität
Das Plugin soll primär auf IntelliJ Platform APIs aufbauen und nicht unnötig auf produkt-spezifische Funktionen setzen.

### N3 — Performance
Das Plugin darf die IDE nicht spürbar ausbremsen.

Insbesondere:
- kein blockierender I/O auf dem EDT
- angemessenes Ladeverhalten
- klare Ladezustände
- keine unnötigen Vollaktualisierungen

### N4 — Reaktivität
Asynchrone Prozesse sollen sauber modelliert sein.

### N5 — Wartbarkeit
Die Architektur muss testbar, verständlich und erweiterbar sein.

### N6 — Sicherheit
Keine Secrets in Logs, keine unsicheren Defaults ohne Kennzeichnung.

### N7 — Remote-Development-Tauglichkeit
Die Architektur soll Split Mode / Remote Development nicht verbauen.

## 5. Qualitätsanforderungen

### Q1 — Architekturelle Trennung
- Domain unabhängig von IntelliJ APIs
- Application über Ports
- Adapter separat

### Q2 — Testbarkeit
- Domain/Application durch Unit Tests abgedeckt
- Adapter gesondert testbar
- Plugin-Smoketests vorhanden

### Q3 — Fehlertoleranz
Fehler müssen abgefangen, klassifiziert und UI-tauglich kommuniziert werden.

### Q4 — Benutzbarkeit
- einfache Einrichtung
- verständliche Statusmeldungen
- klare leere Zustände
- kein unnötiger UI-Lärm

## 6. Technische Anforderungen

### T1 — Build
- Gradle Kotlin DSL
- IntelliJ Platform Gradle Plugin 2.x

### T2 — Sprache
- Kotlin

### T3 — JDK
- passend zur Zielplattformversion
- moderne Zielplattformen berücksichtigen aktuelle Java-Anforderungen

### T4 — Plugin-Konfiguration
- `plugin.xml`
- Icon
- Name, ID, Vendor, Description, Change Notes

### T5 — Tests
- JUnit 5
- JetBrains Test Framework
- Plugin Verifier

### T6 — CI/CD
Soll enthalten:
- Build
- Test
- Verify
- Sign
- Publish-Vorbereitung

## 7. Architektur-Anforderungen

### A1 — Hexagonale Architektur
Pflicht.

### A2 — DDD light
Pflicht.

### A3 — Reaktive Ausführung
Pflicht, bevorzugt über Coroutines/Flow.

### A4 — UI-Dünnhaltung
Pflicht.

### A5 — Secrets Management
Pflicht.

## 8. UX-Anforderungen

### U1 — Settings
Es muss eine klare und verständliche Settings-Oberfläche geben.

### U2 — ToolWindow
Das ToolWindow soll:
- Verbindungen auswählbar machen
- Buckets anzeigen
- Objekte anzeigen
- Lade- und Fehlerzustände klar kommunizieren

### U3 — Feedback
Refresh, Retry und Connection-Test müssen sichtbar und leicht nutzbar sein.

## 9. Betriebs- und Release-Anforderungen

### O1 — Signierung
Das Plugin soll releasefähig signiert werden können.

### O2 — Publishing
Das Plugin soll für das erste manuelle Marketplace-Upload vorbereitet sein.

### O3 — Verifikation
Kompatibilitätsprüfung gegen definierte IDE-Ziele muss in die Delivery-Pipeline.

## 10. Einschränkungen

### C1
Keine harte Kopplung an IntelliJ IDEA Ultimate.

### C2
Keine unnötige Abhängigkeit auf Java-spezifische APIs, wenn das Plugin auch in WebStorm etc. laufen soll.

### C3
Keine Speicherung sensibler Credentials in gewöhnlichen Settings-Dateien.

### C4
Keine Langläufer direkt aus Actions oder UI-Callbacks ohne asynchrone Entkopplung.

## 11. Abnahmekriterien

Das erste Release ist akzeptiert, wenn:

- Plugin startet in einer Sandbox-IDE
- Settings funktionieren
- Verbindungstest funktioniert
- Bucket-Liste funktioniert
- Objekt-Browsing-Grundfunktion funktioniert
- keine offensichtliche EDT-Blockade auftritt
- Credentials werden sicher behandelt
- Plugin Verifier läuft für die definierte Matrix
- Marketplace-Metadaten sind vollständig
