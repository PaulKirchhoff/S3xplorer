# Decisions

## ADR-0001 — Kotlin als Primärsprache

**Status:** angenommen

### Kontext
JetBrains-Plugins lassen sich in Java oder Kotlin schreiben. Für ein reaktives, modernes Plugin mit sauberer Nebenläufigkeit ist Kotlin ergonomischer.

### Entscheidung
Die Implementierung erfolgt primär in **Kotlin**.

### Begründung
- bessere Unterstützung für Coroutines
- weniger Boilerplate
- gute Passung zur IntelliJ-Plugin-Entwicklung
- klarere Modellierung von Result-Typen und Value Objects

### Konsequenzen
- Team braucht Kotlin-Kompetenz
- Java ist nicht ausgeschlossen, aber nicht Standard

---

## ADR-0002 — IntelliJ Platform Gradle Plugin 2.x

**Status:** angenommen

### Kontext
JetBrains empfiehlt für moderne Zielplattformen das IntelliJ Platform Gradle Plugin 2.x. Der ältere 1.x-Weg gilt als obsolet bzw. deprecated.

### Entscheidung
Das Plugin verwendet **IntelliJ Platform Gradle Plugin 2.x**.

### Konsequenzen
- Build-Logik wird an aktuelle JetBrains-Standards angelehnt
- moderne Publishing-, Signing- und Verification-Flows lassen sich sauber integrieren

---

## ADR-0003 — Single Module zu Beginn

**Status:** angenommen

### Kontext
Eine saubere Hexagon-Struktur kann in einem Modul oder über mehrere Gradle-Module umgesetzt werden. Ein frühes Multi-Modul-Setup erhöht bei kleinen Plugins häufig die Komplexität.

### Entscheidung
Start mit **einem Plugin-Modul**, aber klaren Paketgrenzen.

### Begründung
- schnellere Iteration
- weniger Build-Komplexität
- einfacher Einstieg für Marketplace-Release

### Konsequenzen
- Paketgrenzen müssen diszipliniert eingehalten werden
- spätere Extraktion in mehrere Module bleibt möglich

---

## ADR-0004 — Hexagonale Architektur + DDD light

**Status:** angenommen

### Kontext
IntelliJ-Plugins neigen dazu, UI, Plattformlogik und Fachlogik unstrukturiert zu vermischen.

### Entscheidung
Es wird eine **hexagonale Architektur** mit **DDD light** verwendet.

### Begründung
- bessere Testbarkeit
- geringere Kopplung an IntelliJ APIs
- fachliche Sprache bleibt stabil
- Infrastrukturdetails sind austauschbar

### Konsequenzen
- etwas mehr Anfangsdisziplin nötig
- langfristig deutlich bessere Wartbarkeit

---

## ADR-0005 — Coroutines und Flow statt Reactor

**Status:** angenommen

### Kontext
Der Nutzer wünscht Reaktivität. Im JetBrains-Plugin-Umfeld sind Coroutines/Flow jedoch natürlicher als Reactor.

### Entscheidung
Reaktive Abläufe werden mit **Kotlin Coroutines und Flow** umgesetzt.

### Begründung
- bessere Passung zum Kotlin-Stack
- geringere Integrationskomplexität
- strukturierte Nebenläufigkeit
- leichterer Umgang mit Cancellation

### Konsequenzen
- Reactor wird nicht Standardbestandteil
- Adapter zu blockierenden Bibliotheken müssen sauber gekapselt werden

---

## ADR-0006 — Cross-IDE-Kompatibilität hat Vorrang

**Status:** angenommen

### Kontext
Das Plugin soll möglichst in mehreren JetBrains IDEs laufen.

### Entscheidung
Das Plugin basiert primär auf **IntelliJ Platform APIs** und vermeidet unnötige produkt-spezifische Plugin-Abhängigkeiten.

### Konsequenzen
- Features werden gegen kleinsten gemeinsamen Nenner geplant
- produktspezifische Erweiterungen werden optional und separat behandelt

---

## ADR-0007 — Secrets getrennt von allgemeinen Settings

**Status:** angenommen

### Kontext
Ceph-/S3-Verbindungen erfordern oft Zugangsdaten. Normale State-Persistenz ist für Secrets ungeeignet.

### Entscheidung
Allgemeine Einstellungen und Credentials werden getrennt behandelt.

### Konsequenzen
- Zugangsdaten in Secret Storage / Password Safe
- normale Einstellungen nur für nicht-sensitive Konfiguration

---

## ADR-0008 — UI dünn, Use Cases dick genug

**Status:** angenommen

### Kontext
In Plugins landet Logik schnell in Actions, Dialogen oder ToolWindows.

### Entscheidung
UI-Komponenten bleiben dünn und delegieren an Use Cases.

### Konsequenzen
- bessere Testbarkeit
- weniger Copy-Paste in UI-Klassen
- klarere Verantwortungen

---

## ADR-0009 — Split Mode und Remote Development von Anfang an berücksichtigen

**Status:** angenommen

### Kontext
JetBrains weist darauf hin, dass neue Plugins Split Mode / Remote Development unterstützen sollten.

### Entscheidung
Die Architektur trennt UI-nahe und ressourcennahe Logik so, dass spätere Split-Mode-Anpassungen nicht zum Totalschaden werden.

### Konsequenzen
- keine implizite Lokalitätsannahme
- sauberere Adaptertrennung
- etwas mehr Designaufwand zu Beginn

---

## ADR-0010 — Plugin Verifier und Publishing früh integrieren

**Status:** angenommen

### Kontext
Viele Plugins scheitern erst spät an Kompatibilität, Packaging oder Marketplace-Anforderungen.

### Entscheidung
Verifier, Signing und Publishing werden früh im Build- und Delivery-Prozess berücksichtigt.

### Konsequenzen
- etwas mehr Aufwand schon in frühen Sprints
- deutlich weniger böse Überraschungen vor Release
