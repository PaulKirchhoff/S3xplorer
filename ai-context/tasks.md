# Tasks

## Ziel

Erstellung eines JetBrains-Marketplace-fähigen Plugins auf Basis der von JetBrains beschriebenen Wizard-/Gradle-Struktur. Die Task-Liste orientiert sich bewusst an den Bausteinen eines wizard-generierten Gradle IntelliJ Platform Plugins und ergänzt diese um Architektur-, Qualitäts- und Publishing-Arbeit.

## Delivery-Definition

Fertig ist die erste releasefähige Version, wenn:

- das Plugin lokal über `runIde` startet
- `plugin.xml` korrekt ist
- Settings, ToolWindow und Kernfunktion vorhanden sind
- keine blockierenden I/O-Pfade im UI liegen
- Plugin Verifier für die Ziel-IDE-Matrix erfolgreich läuft
- Signierung und Marketplace-Publishing vorbereitet sind
- Basisdokumentation und Changelog vorhanden sind

---

## Phase 0 — Produkt- und Scope-Klärung

### T0.1 Plugin-Zielbild definieren
- Plugin-Name (Display Name)
- Plugin-ID
- Vendor
- Kurzbeschreibung
- Kernnutzen in einem Satz
- Nicht-Ziele explizit festhalten

### T0.2 Cross-IDE-Scope definieren
- Baseline: IntelliJ Platform ohne produkt-spezifische APIs
- prüfen, welche Funktionen wirklich in allen IDEs sinnvoll sind
- optional: produkt-spezifische Features in spätere Roadmap verschieben

### T0.3 Domänenmodell definieren
- Connections
- Buckets
- Objekte
- Einstellungen
- Fehlerdomäne
- Use Cases

---

## Phase 1 — Projekt-Grundgerüst nach JetBrains-Standard

### T1.1 Neues Plugin-Projekt per JetBrains Wizard oder Template erzeugen
Erwartete Basisartefakte:
- `build.gradle.kts`
- `gradle.properties`
- `settings.gradle.kts`
- Gradle Wrapper
- `src/main/kotlin`
- `src/main/resources/META-INF/plugin.xml`
- `pluginIcon.svg`
- Run-Konfiguration „Run IDE with Plugin“

### T1.2 Gradle auf IntelliJ Platform Gradle Plugin 2.x ausrichten
- Kotlin Plugin konfigurieren
- Java-/Kotlin-Zielversion passend zur Zielplattform setzen
- Repositories sauber konfigurieren
- Test Framework deklarieren

### T1.3 Projekt-Metadaten festlegen
- `group`
- `version`
- `rootProject.name`
- Plugin Name
- Plugin ID
- Description
- Change Notes initial

### T1.4 IDE-Zielstrategie definieren
- Zielplattform-Version bestimmen
- Entscheidung dokumentieren: minimale Plattformversion
- erste Test-Matrix festlegen

---

## Phase 2 — Architektur-Skeleton

### T2.1 Paketstruktur anlegen
- `domain`
- `application`
- `infrastructure.intellij`
- `infrastructure.storage`
- `bootstrap`

### T2.2 Port-Interfaces definieren
- `StorageBrowserPort`
- `ConnectionTestPort`
- `PluginSettingsPort`
- `CredentialStorePort`

### T2.3 Domain-Modelle anlegen
- `StorageConnection`
- `Bucket`
- `ObjectEntry`
- `ConnectionStatus`
- `StorageError`

### T2.4 Use Cases definieren
- `ListConnectionsUseCase`
- `SaveConnectionUseCase`
- `TestConnectionUseCase`
- `ListBucketsUseCase`
- `BrowseObjectsUseCase`

### T2.5 Error-Mapping-Konzept definieren
- Infrastrukturfehler -> Domain-Fehler
- Domain-Fehler -> UI-Meldungen

---

## Phase 3 — IntelliJ Adapter

### T3.1 Settings-Seite implementieren
- `Configurable` oder äquivalente Settings-Integration
- Form für Endpoint / Access Key / Secret Key / Region / Path Style
- Validierung
- Speichern und Laden

### T3.2 ToolWindow implementieren
- Connection-Auswahl
- Bucket-Liste
- Objekt-Browser
- Ladezustände / Fehlerzustände / Leerdatenzustände

### T3.3 Actions implementieren
- Refresh
- Test Connection
- Add Connection
- Remove Connection
- Open Settings

### T3.4 Notifications und UX-Feedback
- diskrete Notifications
- keine UI-Blocker ohne Not
- klare Fehlermeldungen

### T3.5 Dumb-Aware-Eignung prüfen
- Funktionen markieren, die ohne Indexing-Kontext laufen können
- keine unnötige Abhängigkeit vom Projektindex

---

## Phase 4 — Externe Adapter (Ceph / S3)

### T4.1 S3/Ceph Client-Adapter auswählen
- AWS SDK v2 oder kompatibler Client
- Endpoints für Ceph RGW unterstützen
- Path-Style konfigurierbar
- Timeout-Konzept definieren

### T4.2 Connection-Test implementieren
- minimaler, schneller Health-/List-Call
- Timeout / Auth-Fehler sauber unterscheiden

### T4.3 Bucket-Liste implementieren
- Mapping SDK -> Domain

### T4.4 Objekt-Browsing implementieren
- Prefix-Unterstützung
- Paginierung / Lazy Loading vorbereiten
- große Buckets berücksichtigen

### T4.5 Fehlerübersetzung implementieren
- Netzwerk
- Credentials
- Access denied
- Bucket not found
- generische SDK-Fehler

---

## Phase 5 — Reaktivität, Nebenläufigkeit, Performance

### T5.1 Async-Ausführung vereinheitlichen
- Coroutines-Konzept
- klarer Dispatching-Ansatz
- keine Blockierung des EDT

### T5.2 Cancellation unterstützen
- laufende Requests abbrechbar
- ToolWindow Refreshs entkoppeln
- UI nur neuesten Request anzeigen

### T5.3 State-Modell definieren
- `Loading`
- `Loaded`
- `Empty`
- `Error`

### T5.4 Performance-Leitplanken umsetzen
- keine unnötigen Full Refreshes
- Lazy Loading
- Paging-Vorbereitung
- minimale UI-Repaints

### T5.5 Split-Mode-Tauglichkeit reviewen
- UI und I/O logisch getrennt
- keine impliziten lokalen Dateisystemannahmen

---

## Phase 6 — Sicherheit

### T6.1 Secret-Handling sauber lösen
- Secrets nicht im Klartext in normaler State-Persistenz
- Password Safe / Secret Store nutzen

### T6.2 Log-Sicherheit
- keine Keys oder Tokens loggen
- sensible Endpoint-Daten maskieren

### T6.3 Fehlertexte härten
- Benutzerfreundlich, aber ohne Secret-Leaks

### T6.4 Transport-Sicherheit
- HTTPS bevorzugen
- unsichere Verbindungen bewusst markieren

---

## Phase 7 — Tests

### T7.1 Unit Tests Domain
- Value Objects
- Fehlerlogik
- Validierung

### T7.2 Unit Tests Application
- Use Cases
- Port-Stubs
- Mapping

### T7.3 Adapter Tests
- SDK Mapping
- Settings Mapping
- Credential Storage Adapter

### T7.4 Plugin-Integrationstests
- ToolWindow Smoke Test
- Settings Lifecycle
- Action Registration

### T7.5 Manuelle Testmatrix
- IntelliJ IDEA
- WebStorm
- mindestens ein weiteres Produkt
- macOS / Windows / Linux nach Priorität

---

## Phase 8 — Marketplace Readiness

### T8.1 plugin.xml finalisieren
- Name
- ID
- Vendor
- Description
- Extensions
- Actions
- Dependencies

### T8.2 Plugin-Icon und Branding
- gültiges `pluginIcon.svg`
- Marketplace-taugliche Darstellung
- keine Platzhaltergrafiken

### T8.3 Build-/Signing-Konfiguration
- `signPlugin`
- Umgebungsvariablen / Secrets
- Release-Workflow

### T8.4 Publishing vorbereiten
- erstes manuelles Upload-Paket
- Marketplace Account
- Lizenz- und Listingdaten
- Screenshots / Beschreibung / Changelog

### T8.5 Plugin Verifier in CI
- Reports generieren
- Fehlerlevel festlegen
- Ziel-IDE-Matrix prüfen

---

## Phase 9 — Release

### T9.1 Release Candidate bauen
- ZIP-Artefakt prüfen
- keine unnötigen Libraries im Haupt-JAR

### T9.2 Marketplace-Review vorbereiten
- Beschreibung polieren
- Known Limitations dokumentieren
- Support-Kanal festlegen

### T9.3 First Release veröffentlichen
- manuelles Hochladen
- Review-Rückläufer abarbeiten
- erste stabile Version taggen

---

## Umsetzungsplan in Reihenfolge

### Sprint 1
- T0.1 bis T1.4
- T2.1 bis T2.5

### Sprint 2
- T3.1 bis T3.4
- T4.1 bis T4.3

### Sprint 3
- T4.4 bis T5.5
- T6.1 bis T6.4

### Sprint 4
- T7.1 bis T8.5

### Sprint 5
- T9.1 bis T9.3

---

## Definition of Done pro Task

Ein Task ist nur fertig, wenn:

- Code kompiliert
- Tests für die Änderung vorhanden oder bewusst ausgeschlossen sind
- keine IntelliJ-spezifische Fachlogik in Domain/Application gelandet ist
- keine blockierende I/O auf dem EDT liegt
- Fehlerfälle berücksichtigt sind
- Architekturgrenzen eingehalten sind
- relevante Dokumentation aktualisiert wurde
