# Claude.md

## Projektkontext

Dieses Repository enthält ein JetBrains-Plugin, das über den offiziellen JetBrains Marketplace installierbar sein soll. Das Plugin soll möglichst in mehreren JetBrains IDEs laufen und sich deshalb primär auf die **IntelliJ Platform APIs** stützen, nicht auf produkt-spezifische APIs.

Die fachliche Ausrichtung ist ein Storage-/Ceph-/S3-naher Browser bzw. eine dazugehörige Plugin-Funktionalität. Unabhängig vom genauen Feature-Schnitt müssen Architektur, UX, Threading, Packaging und Publishing so umgesetzt werden, dass Marketplace, Plugin Verifier und Cross-IDE-Kompatibilität realistisch bleiben.

## Nicht verhandelbare Regeln

1. **Hexagonale Architektur**
   - Domain und Application dürfen keine IntelliJ UI- oder Platform-Details enthalten.
   - IntelliJ-Klassen bleiben in Adaptern.

2. **DDD light**
   - Fachbegriffe explizit modellieren.
   - Keine anämischen DTO-Wüsten, aber auch kein unnötiges Enterprise-Theater.

3. **Reaktive Ausführung**
   - Kein blockierender I/O-Pfad auf dem EDT.
   - Kotlin Coroutines und Flow bevorzugen.
   - Cancellation respektieren.
   - UI reagiert auf Zustände, nicht auf rohe SDK-Responses.

4. **Cross-IDE zuerst**
   - Nur produkt-spezifische APIs nutzen, wenn fachlich zwingend.
   - Jede neue Abhängigkeit auf Bundled Plugins begründen.
   - Java-/PSI-/Language-spezifische Erweiterungen optional kapseln.

5. **Split Mode / Remote Development mitdenken**
   - UI-nahes Verhalten von backend-lastiger Logik trennen.
   - Keine stillschweigende Annahme, dass alle Ressourcen lokal im Frontend verfügbar sind.

6. **Marketplace-Fähigkeit**
   - `plugin.xml`, Plugin-Name, ID, Vendor, Icon und Description müssen releasefähig sein.
   - Publishing, Signing und Verifier dürfen keine nachträglichen Randthemen sein.

7. **Sicherheit**
   - Secrets niemals im Klartext in normalen Settings speichern.
   - Keine Access Keys, Secret Keys oder Tokens loggen.
   - Unsichere Defaults vermeiden.

8. **Keine selbstständigen Commit**
   - Führe niemals selbstständige commits aus
   - Führe commits nur auf kommando aus
   - Erstelle commits in englischer Sprache
   - Schreibe commits nach best practice Regeln

## Technologischer Standard

- Sprache: **Kotlin**
- Build: **Gradle Kotlin DSL**
- Plugin Build: **IntelliJ Platform Gradle Plugin 2.x**
- Concurrency: **Kotlin Coroutines**
- Reactive State: **Flow / StateFlow**
- Tests: JUnit 5 + JetBrains Test Framework
- UI: so einfach wie möglich, so komplex wie nötig

## Projektstruktur

Bevorzugte Struktur innerhalb des Plugin-Moduls:

```text
domain/
application/
infrastructure/intellij/
infrastructure/storage/
bootstrap/
```

Beispiele:
- `domain/model`
- `domain/port`
- `application/usecase`
- `infrastructure/intellij/toolwindow`
- `infrastructure/intellij/settings`
- `infrastructure/storage/ceph`

## Implementierungsleitlinien

### Domain
- nur Fachlogik
- keine Framework-Klassen
- keine Persistenzdetails
- keine Swing-/IntelliJ-UI-Klassen

### Application
- orchestriert Ports
- liefert stabile Ergebnisse / DTOs / Result-Objekte
- mappt Fehler kontrolliert

### Adapter
- kapseln IntelliJ APIs, SDKs, Persistenz und externe Kommunikation
- dürfen hässlich sein, aber nur hier

## Threading-Regeln

- Netzwerkanfragen niemals auf dem EDT
- UI-Updates nur in UI-sicherem Kontext
- langlaufende Arbeit progressfähig oder abbrechbar machen
- keine stillen globalen Coroutine-Scope-Konstrukte
- strukturierte Nebenläufigkeit verwenden

## UX-Regeln

- ToolWindow und Settings müssen auch für Nicht-IntelliJ-Experten verständlich sein
- Fehlerzustände klar und knapp formulieren
- leere Zustände bewusst gestalten
- aggressive Modals vermeiden
- Refresh, Retry und Connection-Test explizit anbieten

## Architektur-Grenzprüfungen vor jedem Merge

Vor jeder größeren Änderung prüfen:

- Liegt Fachlogik versehentlich in `AnAction`, `ToolWindowFactory` oder `Configurable`?
- Wurde ein produkt-spezifisches Plugin als Dependency hinzugefügt? Wenn ja, warum?
- Läuft irgendwo blockierender I/O direkt im UI-Pfad?
- Werden Secrets oder sensible Daten geloggt oder persisted?
- Ist die Änderung Split-Mode-freundlich?
- Ist die Änderung in allen Ziel-IDE-Typen plausibel?

## Was vermieden werden soll

- direkte IntelliJ-Klassen in Domain/Application
- statische God-Objects
- implizite Global States
- Reactor nur aus Gewohnheit
- unnötige Multi-Modul-Komplexität am Anfang
- harte Kopplung an IntelliJ IDEA Ultimate
- riesige allwissende Services
- rohe SDK-Exceptions bis in die UI
- überladene ToolWindows

## Arbeitsmodus für KI-Unterstützung

Wenn neue Features implementiert werden:
1. zuerst Use Case und Domänenmodell benennen
2. dann Ports definieren
3. erst danach Adapter und UI ergänzen
4. Threading- und Fehlerpfade explizit betrachten
5. Tests für Domain/Application priorisieren
6. zum Schluss `plugin.xml`, Ressourcen und Marketplace-Auswirkungen prüfen

## Erwarteter Stil von Commits / Changes

- klein
- klar abgegrenzt
- architekturell sauber
- mit nachvollziehbarem Nutzen
- keine verdeckten Nebenbaustellen
