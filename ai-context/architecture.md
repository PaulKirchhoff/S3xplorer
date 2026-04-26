# Architecture

## Zielbild

Das Plugin soll als **JetBrains Marketplace Plugin** ausgeliefert werden und nach Möglichkeit in mehreren JetBrains IDEs laufen, insbesondere IntelliJ IDEA, WebStorm, PhpStorm, PyCharm und GoLand. Daraus folgt eine klare Architekturvorgabe:

- **IntelliJ Platform first**
- **keine unnötigen produkt-spezifischen Abhängigkeiten**
- **Hexagonale Architektur**
- **Domain Driven Design light**
- **reaktive, nicht-blockierende Ausführung**
- **Split Mode / Remote Development ready**
- **Marketplace- und Verifier-kompatibel**

Die Projektbasis orientiert sich an der von JetBrains erzeugten Gradle-Plugin-Struktur (`build.gradle.kts`, `gradle.properties`, `settings.gradle.kts`, `src/main/kotlin`, `src/main/resources/META-INF/plugin.xml`, `pluginIcon.svg`, `Run IDE with Plugin`) und erweitert diese um fachlich saubere Modulgrenzen. Diese Struktur wird von JetBrains für neue Plugin-Projekte beschrieben. Die aktuelle Empfehlung ist das **IntelliJ Platform Gradle Plugin 2.x** für moderne Zielplattformen; außerdem soll von Anfang an **Split Mode / Remote Development** berücksichtigt werden.

## Architekturprinzipien

### 1. Hexagonale Architektur

Das Plugin wird in fachliche Kernlogik und Infrastruktur getrennt.

**Innen:**
- Domain
- Application

**Außen:**
- IntelliJ UI Adapter
- IntelliJ Platform Adapter
- Persistence / Settings Adapter
- External System Adapter (z. B. S3 / Ceph API)

Regel:
- Die Domain kennt **keine IntelliJ-Klassen**
- Application kennt **Ports**, aber keine konkreten Adapter
- IntelliJ-spezifische Klassen liegen ausschließlich in Adaptern

### 2. Domain Driven Design light

Für ein Plugin ist volles strategisches DDD meist Overkill. Sinnvoll ist ein **taktisches DDD** mit:

- **Bounded Context:** `storage-browser`
- **Entities / Aggregates:** `StorageConnection`, `Bucket`, `ObjectEntry`, `PluginSettings`
- **Value Objects:** `ConnectionId`, `Endpoint`, `BucketName`, `ObjectKey`
- **Use Cases / Application Services:** `ListBuckets`, `BrowseObjects`, `LoadSettings`, `SaveSettings`, `TestConnection`

Die Fachsprache soll stabil, explizit und UI-unabhängig sein.

### 3. Reaktivität

Im IntelliJ-Plugin-Kontext bedeutet Reaktivität:

- keine Blockierung des EDT
- asynchrone Ausführung von I/O
- strukturierte Nebenläufigkeit
- Cancellation respektieren
- UI nur mit bereits aufbereiteten View Models versorgen

Technisch bevorzugt:
- **Kotlin**
- **Coroutines**
- **Flow / StateFlow**
- IntelliJ-konforme Background Execution
- möglichst keine direkte Blockierung durch SDK-Clients im UI-Pfad

**Kein Reactor-Zwang im Plugin.**  
Obwohl der Nutzer Reaktivität wünscht, ist in JetBrains-Plugins Kotlin Coroutines/Flow die natürlichere Wahl als Reactor. Reactor kann unnötige Komplexität und Integrationskosten erzeugen.

### 4. Cross-IDE-Fähigkeit

Das Plugin soll nicht unnötig an IntelliJ IDEA gebunden werden.

Daraus folgen diese Regeln:

- Nur **IntelliJ Platform APIs** verwenden, solange kein produkt-spezifisches Feature zwingend nötig ist
- Keine Abhängigkeit auf `com.intellij.java`, wenn keine Java-Funktionalität benötigt wird
- Keine Annahme, dass PSI-/Sprachfeatures eines Produkts überall vorhanden sind
- UI- und ToolWindow-Features generisch halten
- Produkt-spezifische Erweiterungen optional kapseln

## Zielstruktur im Code

Empfohlene Paketstruktur innerhalb eines einzelnen Plugin-Moduls:

```text
src/main/kotlin/<group>/<plugin>/
  domain/
    model/
    service/
    event/
    port/
  application/
    command/
    query/
    usecase/
    dto/
  infrastructure/
    intellij/
      action/
      toolwindow/
      settings/
      startup/
      mapping/
    storage/
      ceph/
      settings/
    telemetry/
  bootstrap/
```

Alternative bei wachsendem Umfang:
- `plugin-core`
- `plugin-adapters-intellij`
- `plugin-adapters-storage`
- `plugin-app`

Für ein erstes Marketplace-Plugin ist jedoch **ein Modul mit strenger Paketdisziplin** meist wartbarer als eine zu frühe Multi-Modul-Zerlegung.

## Schichten

### Domain

Verantwortung:
- Fachmodelle
- Domänenregeln
- Port-Interfaces
- fachliche Fehlerobjekte

Beispiele:
- `StorageConnection`
- `Bucket`
- `ObjectNode`
- `StorageBrowserPort`
- `SettingsRepositoryPort`

Die Domain enthält keine:
- `Project`
- `ToolWindow`
- `AnAction`
- Swing-Komponenten
- Persistenzdetails

### Application

Verantwortung:
- Use Cases
- Orchestrierung
- Mapping Domain -> UI-neutrale DTOs
- Fehler- und Ergebnisobjekte

Beispiele:
- `ListConnectionsUseCase`
- `TestConnectionUseCase`
- `BrowseBucketUseCase`

Application hängt von Domain-Ports ab, nicht von Adaptern.

### Infrastructure / Adapter

#### IntelliJ Adapter
- ToolWindowFactory
- Actions
- Settings Configurable
- Startup / Project-Level Wiring
- Notification Adapter
- Background Task Adapter

#### External Adapter
- Ceph / S3 Client
- Settings-Persistenz
- optional Secret-Handling

## Vorschlag für den Runtime-Flow

### Verbindung testen
1. User öffnet Settings
2. UI erstellt Command DTO
3. Use Case validiert Eingaben
4. Storage-Port ruft Endpoint asynchron an
5. Ergebnis wird in UI-freundliches Result gemappt
6. UI zeigt Status ohne EDT-Blockade

### Bucket durchsuchen
1. ToolWindow löst Browse-Aktion aus
2. ViewModel triggert Use Case
3. Use Case ruft `StorageBrowserPort`
4. Adapter kommuniziert mit Ceph/S3
5. Ergebnisse werden als immutable DTOs geliefert
6. Tree/Table Model wird auf EDT aktualisiert

## IntelliJ-spezifische Designregeln

### UI-Regeln
- Keine Fachlogik in `AnAction`, `ToolWindowFactory`, `Configurable`
- UI ruft nur Application Use Cases
- UI-Komponenten arbeiten mit View Models, nicht direkt mit SDK-Responses

### Threading-Regeln
- Keine Netzwerkanfragen auf dem EDT
- Cancellation immer weiterreichen
- Langsame Operationen progressfähig machen
- UI-Updates ausschließlich auf dem passenden UI-Kontext

### Split Mode / Remote Development
Plugin-Funktionen müssen sauber zwischen UI-nahen und backend-nahen Verantwortungen getrennt bleiben.

Leitlinie:
- UI-Interaktion frontend-nah
- projekt- oder ressourcennahe Logik backend-nah
- keine implizite Annahme, dass alles lokal im selben Prozess liegt

## Persistenz und Konfiguration

Zu speichern:
- bekannte Endpoints
- Anzeigename der Verbindung
- Authentifizierungsmodus
- optionale nicht-sensitive Default-Werte
- UI-Präferenzen

Nicht unverschlüsselt speichern:
- Secrets / Secret Keys / Tokens

Ports:
- `PluginSettingsPort`
- `CredentialStorePort`

Adapter:
- IntelliJ Persistent State Component oder Settings-Adapter
- IntelliJ Password Safe / Secret Storage für Credentials

## Fehlerbehandlung

Fehlerarten unterscheiden:
- Validierungsfehler
- Verbindungsfehler
- Authentifizierungsfehler
- Autorisierungsfehler
- Timeout / Netzwerkfehler
- unerwartete Infrastrukturfehler

Die Domain wirft keine rohen SDK-Ausnahmen nach außen.  
Stattdessen:
- domänenspezifische Fehlerobjekte
- Application mappt auf UI-fähige Meldungen

## Teststrategie in der Architektur

### Unit Tests
- Domain und Application isoliert
- ohne IntelliJ Runtime
- Fokus auf Regeln, Mapping, Use Cases

### Adapter Tests
- Client-Mapping
- Settings-Mapping
- Fehlerübersetzung

### Plugin / Integration Tests
- ToolWindow
- Actions
- plugin.xml Wiring
- Minimal-Smoke-Test gegen JetBrains Test Framework

### Kompatibilität
- Plugin Verifier in CI
- mehrere IDE-Ziele prüfen
- Build- und Marketplace-Metadaten konsistent halten

## Architekturentscheidungen in Kürze

- Kotlin statt Java
- Coroutines/Flow statt Reactor
- Hexagonale Architektur
- DDD light
- IntelliJ Platform APIs statt produkt-spezifischer APIs
- Secrets getrennt von allgemeinen Settings
- ein Modul zu Beginn, klare Paketgrenzen
- Split Mode früh mitdenken
