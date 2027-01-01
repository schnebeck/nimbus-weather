<!--
  Nimbus - README.md
  Overview: features, data sources, building and licensing.

    Copyright (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
    Produced by Thorsten Schnebeck - the idea, the decisions, the testing.
    Written by Anthropic Claude Opus 5.5 - AI generated content.

    Free software under the GNU General Public License, version 3 or later.
    There is no warranty, to the extent permitted by law. The full text is in
    LICENSES/GPL-3.0-or-later.txt.

  SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
  SPDX-FileContributor: Anthropic Claude Opus 5.5 (AI generated content)
  SPDX-License-Identifier: GPL-3.0-or-later
-->

<p align="right"><a href="README.en.md">English</a></p>

# Nimbus – Wetter für Deutschland und Europa

Nimbus symbolisiert das aktuelle Wetter mit passenden kleinen Hintergrundanimationen – ziehende Wolken,
Regen, Schnee oder ein Sternenhimmel. Die Daten kommen von den Wetterdiensten Europas – Messwerte der
nächsten Wetterstation (DWD, GeoSphere Austria, MeteoSwiss, DMI, sonst ein Flughafen), die Vorhersage
des feinsten Modells für den Ort oder eines Modells nach Wahl, auch je Ort, und das Regenradar von DWD
und KNMI. Keine Werbung, kein Konto, keine Google-Dienste. Die App spricht Deutsch, Englisch und Italienisch.

<p align="center">
  <img src="docs/screenshots/scenes.png" width="820" alt="Animierte Wetterszenen: Sonne, Herbstlaub, Gewitter, Schnee, Regen, klare Nacht">
  <br><sub>Der Himmel folgt dem Wetter, dem Sonnenstand und der Jahreszeit (hier im Demo-Modus).</sub>
</p>

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/main.png" width="240" alt="Wetterseite"><br><sub><b>Wetterseite</b><br>Messwerte der nächsten Wetterstation, amtliche Warnungen, Niederschlag heute, Kurzvorhersage</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/meteogram.png" width="240" alt="Meteogramm"><br><sub><b>Meteogramm</b><br>Temperatur, Regen, Sonnenschein und Wind je Stunde – Erwartetes als Rahmen</sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/history.png" width="240" alt="Rückblick"><br><sub><b>Rückblick</b><br>Gemessen gegen erwartet – Regen vom Radar, Sonne vom Satelliten über dem Ort</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/radar.png" width="240" alt="Regenradar"><br><sub><b>Regenradar</b><br>Live mit 2 Stunden Vorhersage, hier der Tag im Rückblick mit Blitzen</sub></td>
    <td align="center"><img src="docs/screenshots/sun.png" width="240" alt="Sonne und Mond"><br><sub><b>Sonne und Mond</b><br>Sonnen- und Mondbogen mit Himmelsrichtungen, Morgenrot und Blaue Stunde</sub></td>
    <td align="center"><img src="docs/screenshots/widget.png" width="240" alt="Widget"><br><sub><b>Widget</b><br>Uhr und Wetter, Regen der nächsten zwei Stunden, Pollen – jedes Teil führt in die App</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="3">
      <b>Herunterladen:</b> <a href="https://play.google.com/store/apps/details?id=dev.nimbus.weather">Google Play</a> ·
      <a href="https://github.com/schnebeck/nimbus-weather/releases/latest">Neueste Version (APK)</a>
      <sub>– Android 8.0 oder neuer, ohne Google Play Services</sub>
    </td>
  </tr>
</table>

## Installation

Nimbus gibt es im Play Store: [Nimbus – Wetter für Europa bei Google Play](https://play.google.com/store/apps/details?id=dev.nimbus.weather).
Von dort installiert, hält der Play Store die App aktuell.

Ohne Play Store: Die signierten APKs gibt es unter [Releases](https://github.com/schnebeck/nimbus-weather/releases/latest):

| Datei | Für |
|---|---|
| `Nimbus-<Version>-arm64.apk` | praktisch alle Android-Handys seit ca. 2017 |
| `Nimbus-<Version>-universal.apk` | alle Geräte inkl. 32-Bit-ARM und x86 |

APK aufs Handy kopieren, öffnen und die Installation aus unbekannten Quellen erlauben.
Voraussetzung: Android 8.0 (API 26). Google Play Services werden nicht benötigt.

Beide Wege liefern dieselbe App mit derselben Signatur: Wer die APK installiert hat, kann ohne
Neuinstallation auf den Play Store wechseln, und umgekehrt; Orte und Einstellungen bleiben erhalten.

Was die App an wen sendet und was auf dem Handy bleibt: [Datenschutzerklärung](https://schnebeck.github.io/nimbus-weather/PRIVACY.html)
(Projektseite: <https://schnebeck.github.io/nimbus-weather/>).

## Funktionen

- **Animierter Himmel**: Farbverlauf nach Sonnenstand, Sonne, Mond in der echten Phase, Sterne, Wolken,
  Nebel, Regen, Schnee und Gewitter. Wind und Böen bewegen Wolken, Niederschlag und Partikel; bei
  trockenem Wetter treiben je nach Jahreszeit Blüten, Samen, Blätter oder Eiskristalle, Pollen nach
  der echten Belastung.
- **Wetterseite**: Kombisymbol, Temperatur mit Einheit und Max/Min, Kurzvorhersage für die nächsten
  Stunden, DWD-Warnungen, Blitze in der Nähe (nächster Blitz der letzten 15 Minuten im Umkreis von
  50 km, angetippt das Radar mit Blitzen), „Niederschlag heute“ obenauf (Menge, nächste 3 Stunden, höchste
  Wahrscheinlichkeit; an trockenen Tagen eine Zeile mit dem nächsten Niederschlag oder ausgeblendet),
  Stunden- und 10-Tage-Vorhersage mit Niederschlagswahrscheinlichkeit (jeder Tag mit seinem Datum unter
  dem Wochentag – Tag und Monat in Ziffern nach der Sprache, z. B. „02.11.“ –, mit Symbol und
  Tageswetter aus seinen Stunden: Himmel, Regen, Schnee, Gewitter und Nebel in einem Symbol, dazu eine
  Zeile wie „Morgens Niesel, dann heiter“ oder „Meist wolkig mit Schauern“), Kacheln für Gefühlt, UV, Wind,
  Luftfeuchte, Sichtweite und Luftdruck. Die Vorhersage erscheint sofort, Kacheln mit langsameren
  Quellen kommen hinzu, sobald ihre Daten da sind; ein Punkt je Kachel zeigt, ob ihre Daten aktuell
  sind (grün) oder noch die vorigen (gelb). Jede Datenart hat eine Haltbarkeit (Vorhersage 10, Rückblick
  15 Minuten): zurückgeholt und danach minütlich lädt die App nach, was abgelaufen ist. Das
  Radar über dem Ort – was die Radare in der letzten Stunde gemessen haben und die Vorhersage für
  zwei Stunden, beides in 5-Minuten-Schritten auf dem 1-km-Raster – liest die App aus den
  Radardateien des DWD auf seinem Dateiserver: gespeicherte Dateien, die der Server ausliefert,
  wie sie sind (die Vorhersage als ein Archiv von 0,8 bis 1,6 MB für alle Orte, je nach Wetter, die Messung
  mit 20 bis 30 kB je 5 Minuten). Das gilt in jedem Netz und auch für Widget und Hinweise im Hintergrund. Der
  Kartendienst des DWD, der jede Antwort einzeln berechnet, wird dafür nur gefragt, wenn die
  Dateien nichts bringen. Bleibt die
  Radarvorhersage des DWD aus, stehen Stundenstreifen, Tagesdiagramm und „Niederschlag heute“ mit der
  letzten weiter da – gelb, nach 2 Minuten neu gefragt – statt für diesen Abruf auf das Modell zu springen.
  Ebenso die übrigen Quellen der Seite: Fällt die Station, MOSMIX, der Satellit, die DWD-Warnungen oder
  die Regenwahrscheinlichkeit von ICON-D2 aus, gilt ihre letzte Antwort weiter, solange sie noch für
  jetzt steht (Station 30 Minuten, Satellit 90 Minuten, ICON-D2 3 Stunden, MOSMIX 6 Stunden, Warnungen
  bis zu ihrem Ende); die Kacheln dazu und die Zeile „Gemessen an …“ (Station und Satellit) zeigen es
  mit gelbem Punkt.
  Aktuelle Werte stammen, wo möglich, von der nächsten Wetterstation: DWD, GeoSphere Austria,
  MeteoSwiss und DMI alle 10 Minuten, sonst ein Flughafen (METAR). Jeder Wert zählt nur von einer
  Station in der Höhe des Ortes (höchstens 300 m Unterschied) und nahe am Modell. Der Himmel „jetzt“
  folgt dem gemessenen Sonnenschein, wie die Stunden ihrem Sonnenschein – dünne Schleierwolken
  machen keinen bewölkten Himmel, wenn die Sonne durchscheint. Was über dem Ort selbst gemessen wird,
  geht jeder Station vor: zuerst der Sonnenschein, den der Satellit in der letzten Stunde über dem
  Ort gesehen hat, dann die Station; misst sie den Himmel bedeckt (7/8), scheint jetzt keine Sonne. Die laufende Stunde im Tagesdiagramm
  zeigt dasselbe Wetter wie die Kopfzeile. **Sonne, Wolken und Nebel der kommenden Stunden** wägt die
  App aus Modell und DWD MOSMIX ab: MOSMIX liest die Modelle an jeder Station gegen deren Messungen
  und trifft so, was ein Modell immer wieder falsch rechnet – Hochnebel, der sich länger hält. Es
  zählt mit 80 %, weniger je weiter seine Station entfernt ist (bis 10 km voll, ab 30 km nicht mehr),
  nicht bei einer Station auf anderer Höhe; der Niederschlag bleibt beim Modell und beim Radar
  ([docs/MODELS.md](docs/MODELS.md)). Höchst- und Tiefstwert des Tages schließen die
  Temperatur jetzt ein (das Modell kann darunter bleiben, gemessen ist sie erreicht). ⓘ am Hinweis „Gemessen an …“ nennt für jeden Wert, ob er
  gemessen ist (und wo) oder vom Modell kommt. Netze und Regeln: [docs/STATIONS.md](docs/STATIONS.md).
- **Meteogramm** je Tag (00–24 Uhr): Temperatur (Vorhersage alle 15 Minuten, Messwerte der
  DWD-Station alle 10 Minuten), Niederschlag, Sonnenscheindauer und Wind pro Stunde,
  Nachtschattierung, Legende mit Tagessummen. Die Temperaturachse in runden Schritten (1, 2, 5, 10°),
  immer vom Gefrierpunkt aus gezählt; liegt 0 °C im Bild, ist die Linie gestrichelt in Eisblau
  hervorgehoben – ebenso im Modellvergleich und in der Streuung; der Luftdruck in runden hPa. Die 10-Minuten-Messwerte der Station als
  30-Minuten-Mittel, die Vorhersage schließt ohne Sprung an die letzte Messung an. Heute zeigt die
  gestrichelte Kurve („Prognose bisher“), was für die vergangenen Stunden vorhergesagt war; mit der
  Einstellung „Heute: Messung gegen Prognose“ zeigt die farbige Kurve nur die Messwerte und die
  gestrichelte die Prognose des ganzen Tages, wie der Tagesverlauf im Rückblick. Niederschlag als eigenes Diagramm
  unter der Temperatur, mit der Wahrscheinlichkeit als Linie (voreingestellt), oder im
  Temperaturdiagramm (auch im Rückblick). Langes Drücken
  blendet einen Cursor mit allen Werten der Stunde ein, in den Spalten „gemessen | erwartet“; an künftigen Tagen steht ohne Cursor die Übersicht des ganzen Tages. Gemessenes
  steht als gefüllter Balken, Erwartetes als Rahmen – Niederschlag blau, Sonne orange. Heute zeigen
  Meteogramm, Niederschlag und Luftdruck für die vergangenen Stunden die Messwerte, danach die
  Vorhersage; eine Stunde, deren Messung noch unterwegs ist, zeigt bis dahin den Rahmen der Vorhersage, eine Stunde ohne Messung bleibt leer, die Legende sagt „nicht gemessen“. Niederschlag
  misst das DWD-Radar über dem Ort, Sonnenschein der Satellit – nicht eine Station 20–40 km entfernt
  ([docs/STATIONS.md](docs/STATIONS.md)); unter dem Diagramm steht, woher die Messungen stammen. Ein
  Schauer von wenigen Minuten, den das Radarbild über dem Ort zeigt, zählt überall als Niederschlag –
  im Hinweis („Leichter Regen ab etwa 16:15“), im Symbol, im Widget und im Rückblick, wo er mit
  „>0 mm“ steht, wenn keine Messung ihn erfasst hat; nur schwache Echos: „Vielleicht etwas Niesel“.
- **Rückblick** per Wischen nach rechts: heute bisher, gestern, vorgestern – DWD-Messwerte im
  Vergleich zur Vorhersage des gewählten Modells, oben der Tag in Abschnitten (früh bis nachts)
  mit Symbol und Wetter, der Himmel zeigt sie nacheinander; mit mittlerer Abweichung, Stundenwerte als Tabelle
  gemessen | erwartet; Niederschlag gemessen und vorhergesagt mit Wahrscheinlichkeit; in der Tagesbilanz
  Temperatur, Niederschlag und Sonnenschein jeweils neben der Vorhersage; Blitze im
  Umkreis von 15 km (vom Satelliten) machen eine Stunde zum Gewitter – im Symbol, in der Tabelle und
  in der Tagesbilanz mit Anzahl und Zeitraum; dazu das
  Regenradar des ganzen Tages in 5-Minuten-Schritten zum Abspielen, Verschieben und Zoomen
  (wo ein Wetterdienst-Radar misst: DWD, KNMI, MET Norway).
- **Sonne und Mond**: Sonnenbogen mit fester Skala je Ort (die Bogenhöhe zeigt die Jahreszeit),
  Lichtphasen Tag, Morgen-/Abendrot, Blaue Stunde und Nacht, Tageslänge; Mondphase, Auf- und Untergang
  und der Mondbogen des Tages wie bei der Sonne, der Mond darin an seiner Position von jetzt. Auf der
  Zeitachse beider Bögen steht, wann Sonne und Mond in welcher Himmelsrichtung stehen; Auf- und
  Untergang mit ihrer Richtung am Horizont – alles für den angezeigten Ort.
  Der Mond zeigt nur seine beleuchtete Seite, zur Schattengrenze hin grauer; 100 % nur um den Vollmond.
- **Umwelt**: Luftqualität, Pollenflug (DWD-Index und Zusammensetzung, Arten wählbar – z. B. nur
  Bäume), Bürger-Messnetz, Vergleich von acht Wettermodellen.
- **Streuung der Vorhersage**: Die 51 Läufe des ECMWF-Ensembles über 10 Tage als Fächer – der mittlere
  Lauf, 80 % der Läufe und alle; darunter je Tag der Niederschlag des mittleren Laufs mit dem Bereich
  von 80 % der Läufe und dem Anteil der Läufe mit mindestens 1 mm. Je schmaler der Fächer, desto
  sicherer die Vorhersage. Lange drücken setzt einen Cursor auf eine Stunde; statt der Legende klappt
  dann eine Tabelle auf: Temperatur der Stunde, Höchstwert und Niederschlag des Tages, je mittlerer
  Lauf, 8 von 10 und alle Läufe, dazu die Chance auf 1 mm. Viermal am Tag geladen, mit jedem neuen Lauf; fällt der Server aus, bleibt
  der letzte bis zu einem Tag stehen (gelber Punkt).
- **Gezeiten und Pegel**: Die Pegel im Umkreis von 10 km, je Gewässer einer (z. B. Weser, Fulda
  und Werra in Hann. Münden), freie Plätze mit weiteren Gewässern bis 15 km. An der Küste und an Tideflüssen zuerst die nächsten Hoch- und
  Niedrigwasser mit Tidekurve – selbst berechnet aus vier Wochen Pegelmessungen, etwa ±30 Minuten
  genau, nicht für Navigation oder Wattwanderungen. Messwerte von den Bundeswasserstraßen und aus
  Niedersachsen, NRW, Sachsen und Hessen, sonst die Hochwasser-Einstufung des Länderportals mit
  Link; dazu die Hochwasserwarnungen der Länder. Welche Quelle je Bundesland genutzt wird und
  warum: [docs/GAUGES.md](docs/GAUGES.md).
- **Badegewässer**: alle amtlichen EU-Badestellen im einstellbaren Umkreis (10–100 km) – Seen,
  Flüsse, Küsten –, Favoriten in jeder Entfernung; EU-Einstufung, Meerestemperatur an der Küste,
  in Berlin und Schleswig-Holstein die letzten Proben mit Wassertemperatur und Blaualgen-Hinweisen.
  Quellen je Bundesland: [docs/BATHING.md](docs/BATHING.md).
- **Regenradar**: DWD-Radar mit 2-h-Vorhersage für Deutschland, KNMI-Radar für die Niederlande,
  MET-Norway-Radar für Norwegen, Schweden, Finnland und Dänemark (1 km, herausgezoomt als Übersicht in
  gröberen Zellen), RainViewer für das übrige Europa (alle 10 Minuten, die Schritte dazwischen aus der
  Bewegung berechnet; die Zeitachse richtet sich nach dem Radar des Ortes; wo ein DWD-Radar
  ausfällt, füllen KNMI und RainViewer die Lücke und ein Hinweis sagt es – die Reichweite der Radare liest Nimbus stündlich neu;
  über dem Ort springt dann das KNMI-Radar samt Vorhersage ein, wo es misst), einheitliche
  Farbskala, pro Pixel nach der Temperatur Regen oder Schnee: voreingestellt ruhig in Blau (Regen
  himmelblau → blau → violett → magenta, Schnee grau → weiß; auch bei Rot-Grün-Schwäche lesbar),
  wahlweise Kontrast (Regen grün → gelb → rot → magenta, Schnee türkis → weiß → violett); die
  Legende beginnt bei der schwächsten Stufe (Niesel, etwa 0,1 mm/h) und nennt die Stufen mit mm/h;
  die Radarzellen in jeder
  Zoomstufe geglättet statt als Blöcke; Zoom bis auf etwa 5 km Bildbreite; Radar und Vorschaukachel
  öffnen bei etwa 13 km Bildbreite (der Ort und seine Straßen), das Radar merkt sich die Zoomstufe
  für das nächste Öffnen und die Vorschaukachel; je näher die Karte, desto langsamer spielt es (bis
  zum Dreifachen), damit ein Schauer nicht in einem Augenblick durchs Bild zieht; das Radar öffnet auf dem aktuellen Bild, lädt erst die
  Vorhersage, dann die Vergangenheit und spielt los, sobald die Vorhersage da ist (abschaltbar); in
  zu Beginn steht es zwei Sekunden auf „jetzt“ (die Ladezeit zählt mit: dauerte sie länger,
  spielt es sofort), nach dem ersten Durchlauf jedes Mal eine halbe Sekunde; in der Vorhersage ist grau, was außerhalb ihres
  Gebiets liegt (keine Vorhersage, nicht trocken);
  flüssiges Abspielen: zwischen zwei Radarbildern wird die
  Bewegung der Regengebiete berechnet; eigener Radarspeicher – jedes Bild eines Wetterdienstes (ganz
  Deutschland, die Niederlande in einem) wird einmal geladen, zu Reflektivität aufbereitet und bis zum Verfall lokal gehalten
  (Analysen ~3½ Tage), Verschieben und Zoomen brauchen kein Netz; deckende Farben, Straßen, Grenzen
  und Namen über dem Radar; Temperatur- (mit Isothermen) und Windebene (Pfeile oder Windfiedern, die Zahl in der gewählten Einheit; die Legende zeigt die Farbstufen ab Beaufort 6, 8 und 10 und nennt die Einheit), Satellit (Meteosat, alle
  10 Minuten, zur Zeit des Radarbilds; nah herangezoomt weich aus den etwa 1 × 1,6 km großen Zellen des Bilds gezeichnet; beim Abspielen ziehen die Wolken entlang ihrer berechneten Bewegung von einem Bild zum nächsten – der Boden und die Lichter der Orte bleiben stehen, auch wenn es hell wird; gemessen wird die Bewegung in einem weiten Umfeld von rund 640 km um den Ausschnitt, in zwei kleinen Bildern im Abstand von 10 Minuten, die nur dafür geladen werden – so zieht der Strom auch nah herangezoomt durch; Wolken bis 260 km/h werden verfolgt, sehr langsame über den vollen Abstand zweier Bilder gemessen; ist eine Messung nicht verlässlich oder fehlt ihr Bild, ziehen die Wolken auf dem Weg der Bilder davor weiter und bleiben nicht für ein Bild stehen; wird gar keine Bewegung gefunden, etwa wo Wolken an Ort und Stelle entstehen, blenden die Bilder ineinander über; vor dem ersten Bildpaar einer Schleife und nach einem Sprung wird die Bewegung der drei Bildpaare davor bestimmt, damit sie nicht aus der Ruhe beginnt; über dem Satellitenbild tragen Straßen, Bahnen, Flüsse und Grenzen einen dunklen Rand, damit sie sich von gleich hellen Wolken abheben; abschaltbar, und auf einem zu langsamen Gerät blenden die Bilder von selbst ineinander über –, im Rückblick
  alle 30 Minuten; in der Radarvorhersage aus – es gibt kein Bild davon), Blitze (vom Satelliten, ganz Europa: jeder Blitz ein Punkt
  an seinem Ort, der ab seiner Minute schrumpft und in 15 Minuten verblasst – beim Abspielen fließend), Warnkarte, Rückblick bis 24 h. Auch das
  Radar eines Tages im Rückblick zeigt Temperatur, Wind, Satellit und Blitze. Die Schleife wartet nur
  auf die Quelle der Bildmitte; Nachbarländer und RainViewer kommen in eigener Spur dazu und ergänzen
  das Bild, eine Quelle ohne Antwort setzt ein paar Minuten aus. Welche Ebenen beim
  Öffnen an sind, legen die Einstellungen fest. Abgespielt wird mit 20 Bildern/s; nach 2 Minuten ohne
  Berührung schließt das Radar und kehrt dorthin zurück, wo es geöffnet wurde. Wer das Radar in der
  letzten Woche geöffnet hat, dem lädt die App die vergangenen Bilder der 2-Stunden-Schleife des
  zuletzt im Radar gezeigten Orts vor – bei offener App etwa alle 15 Minuten, sonst etwa stündlich
  im Hintergrund, solange der Akku nicht knapp ist; im WLAN oder, wenn eingestellt, auch über
  mobile Daten (die Radarvorhersage holt das Radar selbst – sie ist alle 5 Minuten neu). Die Auflösung des
  Radarbilds richtet sich nach dem Speicher des Geräts. Ohne Verbindung zeigt das Radar die
  gespeicherten Bilder; nichts wartet endlos. Die Niederschlagskarte auf der Wetterseite zeigt dasselbe
  Bild für ihren Ausschnitt um den Ort; sie lädt nur dessen Radarzellen, in eigener Spur neben der
  Radarschleife.
- **Akku**: Der animierte Himmel läuft mit 30 Bildern/s (Regen, Schnee: 60), nach einer Minute ohne
  Berührung mit 15; im Energiesparmodus des Systems, bei abgeschalteten System-Animationen oder
  abgeschalteter Animation steht er still – ohne Regen, Schnee, Blitze und Blätter. Nimbus arbeitet
  nur, solange es zu sehen ist – bis auf das Vorladen des Radars (abschaltbar) und das Widget (nur
  solange eines auf dem Startbildschirm liegt): keine Zeitgeber hinter dem Sperrbildschirm, beim
  Sperren hält auch das Radar an. Beim Öffnen lädt die App, was abgelaufen ist –
  bis dahin zeigt sie die letzten Daten mit gelbem Punkt –, den Rückblick nur für den sichtbaren Ort.
- **Barrierefreiheit**: große Systemschrift bis 200 % und kleine Displays ab 320 dp – nichts überlappt
  oder wird abgeschnitten, lange Wörter werden getrennt oder abgekürzt; die 10-Tage-Zeilen werden
  bei großer Schrift zweizeilig.
- **Vollbild**: Doppeltippen auf den Himmel über den Karten blendet Status- und Navigationsleiste aus
  und wieder ein, optional auch per Knopf; mit Drei-Tasten-Navigation endet die App über den Tasten.
- **Lexikon**: ⓘ an jeder Karte erklärt die Begriffe.
- **Mein Standort**: Solange er zu sehen ist (seine Seite, die Ortsliste), sucht die App die Position
  beim Öffnen und nach 5 Minuten neu – zuerst per Mobilfunk/WLAN, gibt das nichts (etwa im EDGE-Netz),
  zusätzlich per GPS. Ein Punkt am Standort-Pin zeigt, ob die Position aktuell ist (grün) oder älter
  (gelb, dann auch die Kacheln); bleibt die Suche erfolglos, wartet die nächste länger (2, 5, 10 Minuten).
  Bei gespeicherten Orten bleibt das GPS aus. Neu laden (oder Tipp auf den Pin) fragt erst die
  Position wirklich neu ab – alles für „Mein Standort“ ist gelb und wartet, bis sie bestätigt oder der
  neue Ort übernommen ist; dann werden die Kacheln nacheinander grün. Neu laden holt alles frisch
  (ohne Cache, auch Stationslisten und Gezeiten); scheitert ein Abruf, stehen die Altdaten gelb da
  und werden beim nächsten Mal erneut versucht.
- **Quelle langsam oder still**: Antwortet eine der tragenden Quellen gerade sehr langsam oder gar
  nicht, nennt die App sie beim Namen – auf der Wetterseite und, für die Quellen der Karte, im Radar:
  Kartendienst und Open-Data-Server des DWD, Bright Sky, Open-Meteo, EUMETView. Abgelesen wird das
  an den Abrufen, die die App ohnehin macht: Von den letzten höchstens acht Abrufen einer Quelle
  aus den letzten drei Minuten hat mindestens die Hälfte fünf Sekunden oder länger auf das erste
  Byte gewartet, keine Antwort bekommen oder wurde als überlastet abgewiesen (mindestens drei
  Abrufe). Wartezeit hinter einem laufenden Download derselben Quelle zählt nicht, beim
  Dateiserver des DWD mit seinen großen Radardateien zählt nur der Ausfall. Genannt wird
  eine Quelle nur, wenn die Abrufe bei anderen Betreibern zeigen, dass das eigene Netz in Ordnung
  ist: mindestens drei aus den letzten drei Minuten, sonst aus der letzten Viertelstunde, und
  mehrheitlich gut. Der Hinweis endet von selbst, sobald die Quelle zügig antwortet oder drei
  Minuten kein Abruf mehr lief. Er gilt der Antwortzeit, nicht der Geschwindigkeit eines Downloads.
- **Haltbarkeit**: Jeder Teil der Daten hat seine eigene: Vorhersage, Station, Bürgersensoren und
  Hochwassermeldungen 10 Minuten, Pegel 15, Luftqualität und Badestellen 60, Pollen 3 Stunden. Ist er
  abgelaufen, meldet er das selbst – sein Punkt wird im selben Moment gelb (kein Zeitgeber, der die
  Seite neu zeichnet) – und nur er wird neu geladen; jede Kachel wird grün, sobald ihre Quelle
  geantwortet hat. Grün heißt: Alles, was die Kachel zeigt, ist da. Tage, Niederschlag und Luftdruck
  zeigen auch die Messwerte von heute aus dem Rückblick, der für den sichtbaren Ort geladen wird –
  beim Wechsel auf einen Ort sind sie gelb, bis er da ist; die Radar-Vorschau ist gelb, bis ihr
  neuestes Radarbild gezeichnet ist (geholt mit jedem Laden des Orts). Ist der Standort veraltet, sind es alle Daten von „Mein Standort“ mit ihm. Gespeichertes ohne Nutzen wird gelöscht: Momentdaten nach 4 Tagen (so weit reicht
  der Rückblick), Listen (Pegel, Badestellen, Gezeiten) nach 30 Tagen ohne Nutzung, das Wetter
  entfernter Orte sofort.
- **Orte, Einstellungen**: Standort und gespeicherte Orte, jeder mit dem Wettersymbol von jetzt
  neben der Temperatur (in einer eigenen Spalte, die Symbole aller Orte untereinander), Tag oder Nacht nach dem Sonnenstand am Ort (lange drücken zum Sortieren
  und Löschen; Nimbus öffnet mit dem Ort, der zuletzt zu sehen war);
  Einheiten (beim ersten Start passend zum Land; Wind als Pfeil oder als Windfiedern – halber Strich
  5 kn, ganzer 10 kn, Dreieck 50 kn), Kacheln, Radar, Anzeige (Stationswerte, Vollbild,
  Animationen), Pollen, Badestellen, Vorhersagemodell (eine Zeile, die Liste auf Antippen;
  voreingestellt: Automatisch – das feinste Modell je Ort und Zeitraum, die Datenquellen nennen es
  mit seiner Auflösung). Die Einstellungen einer ausgeblendeten Kachel (Pollen, Badestellen)
  schrumpfen auf eine Zeile „Kachel ausgeblendet“ mit Schalter zum Einblenden – dann klappen sie
  auf; die Schalter einer Kachel im Abschnitt Kacheln stehen nur, solange sie zu sehen ist.
- **Wetterseite aufräumen**: Kachel lange drücken – Einklappen/Erweitern, Ausblenden (mit
  Rückgängig), Anordnen (alle Kacheln schrumpfen auf ihre Titelzeile, die gewählte an ihre neue
  Stelle ziehen; „Position geändert · Rückgängig“, „Abbrechen“ lässt alles, wie es war). Die
  kleinen Kacheln ebenso, untereinander in ihrem Block. Meldungen mit „Rückgängig“ lassen sich
  zur Seite wegwischen. Drei Ansichten nach Wichtigkeit: Kompakt (Niederschlag, Stunden, 10 Tage,
  Radar, Pollen),
  Normal (alles, Sonne, Mond, Luftqualität und Spezielles eingeklappt), Ausführlich (alles offen) –
  unter Einstellungen → Kacheln und einmal als Frage am Ende der Seite, bis sie beantwortet ist
  (auch „Alles prima, wie es ist“). Die Reihenfolge bleibt dabei. Die 10-Tage-Vorhersage lässt
  sich auf „Heute“ einklappen, größere Karten (Sonne, Mond,
  Luftqualität, Luftdruck, Pollen, Pegel, Badestellen, Messnetz, Modellvergleich, Streuung) lassen sich mit
  dem Pfeil im Titel auf eine Zeile einklappen; die App merkt sich das je Karte, ebenso, ob „Heute“
  in der 10-Tage-Vorhersage auf- oder zugeklappt ist. Unter „Diagnose“ ein
  Aktivitätsprotokoll (aus, bis man es einschaltet): Netzabrufe mit ihren Mengen, sichtbar oder nicht,
  Bildschirm und Rechenzeit, dazu wie das Radar lädt (seine Quellen, wann die eigene vollständig ist,
  wie die anderen antworten, wann alle Bilder aufbereitet sind, ausgesetzte Quellen, Vorladen im
  Hintergrund), für Akku- und Datenanalysen – ohne Koordinaten und Ortsnamen, auf dem
  Handy, bis man es teilt.
- **Hinweise** (voreingestellt aus, einzeln abschaltbar): amtliche Wetterwarnungen des DWD ab der
  gewählten Stufe (dieselbe Stufe zeigt die Warnkarte, schwächere stehen dort in einer Zeile), Pegel
  beim angezeigten Ort und mit Stern markierte, wenn sie eine Melde- oder Alarmstufe erreichen,
  auf Wunsch die Hochwasserwarnungen der Länder, und „Regen in Sicht“: nur wenn es vorher drei
  Stunden trocken war und das Radar Regen in der nächsten Stunde sicher zeigt, höchstens zweimal am
  Tag. Jede Meldung einmal, erneut nur bei höherer Stufe; sie verschwindet, wenn ihr Anlass vorbei
  ist. Die Quelle steht ausgeschrieben darunter. „Bitte nicht stören“ und Schlafenszeit gelten wie
  eingestellt, bei „Bitte nicht stören“ kein Regenhinweis. Geprüft wird etwa alle 15–30 Minuten der
  zuletzt angezeigte Ort, ohne Standortabfrage im Hintergrund. Kein Ersatz für NINA oder Cell
  Broadcast.
- **Widget für den Startbildschirm** („Uhr & Wetter“, auch für den Sperrbildschirm, wo das System
  es anbietet): oben Datum und Ort, darunter Uhrzeit und Wetter (Symbol, Temperatur, Höchst- und
  Tiefstwert, bei Niederschlagssymbol die Wahrscheinlichkeit), unter der Uhr der nächste Wecker;
  darunter über die ganze Breite die nächsten zwei Stunden auf den Viertelstunden der Uhr – ein
  Diagramm mit Sonne (Anteil der Viertelstunde in %, hinten) und Niederschlag (mm/h, davor; linear ab 0, oben
  der stärkste Balken aufgerundet auf volle mm/h, mindestens 1), nur
  wenn es etwas zu zeichnen gibt, sonst eine Zeile („Kein Niederschlag, keine Sonne“, ohne Uhrzeit) –
  mit dem Satz der Niederschlagskarte („Leichter Regen ab etwa 11:00“), die Wahrscheinlichkeit
  seiner Stunde unter dem Wettersymbol, und die gewählten Pollenarten, die heute fliegen, die stärkste zuerst: als Balken mit
  Zwischenstufen rechts neben dem Diagramm (ein Drittel der Breite), wo das nicht passt darunter,
  bei wenig Platz nur die nennenswert fliegenden als farbige Punkte. Datum mit ausgeschriebenem
  Monat (Wochentag, wo Platz ist) oder in Ziffern mit Kalenderwoche. Jedes Teil abschaltbar; was
  nicht in die Größe passt, blendet es aus (ab Android 12 für jede Größe, in der der Launcher es
  zeigt – die wirkliche Größe ermittelt das Widget selbst, auch wo der Launcher andere Maße meldet), die übrige Höhe nimmt das Diagramm oder verteilt sich
  zwischen den Gruppen – die Zeile der nächsten zwei Stunden mittig zwischen Uhr oder Wecker und
  Diagramm, mit Wecker rechts in seiner Zeile, wo er dort ganz passt und keine Pollenpunkte stehen
  (das Diagramm bekommt die Zeile); die Zeile des Weckers dicht unter den Ziffern der Uhr, das
  Diagramm dicht darunter (ab Android 12); ↻ bei jeder Größe in der Ecke rechts unten, „Stand“ davor, wo Platz ist, neben dem
  Diagramm auf der Zeile seiner Uhrzeiten – ohne Pollen daneben „Stand“ und Uhrzeit rechts über ↻,
  ↻ auf der Zeile der Uhrzeiten des Diagramms, das bis unten reicht. Das Symbol zeigt Tag oder
  Nacht nach dem Sonnenstand am Ort, beim Zeichnen; zu Sonnenauf- und -untergang zeichnet sich das
  Widget neu (binnen 10 Minuten danach). Tippen auf die Uhrzeit öffnet den Wecker
  (auch wo die Uhr-App die Standardanfrage nicht oder nur Apps mit Weckerrecht beantwortet, etwa unter ColorOS), auf das
  Datum den Kalender; die übrigen Teile führen zu ihrer Stelle in Nimbus beim Ort des Widgets: das
  Wetter zur stündlichen Vorhersage, der Niederschlag zur Tagesvorhersage mit aufgeklapptem Heute,
  die Pollen zum Pollenflug (eingeklappt für den Moment geöffnet), alles andere – oder eine
  ausgeblendete Kachel – zum Kopf der Seite. Hintergrund in den Farben des Systems (hell/dunkel,
  ab Android 12 aus dem Hintergrundbild) oder in einer eigenen Farbe, Deckkraft einstellbar; die
  Schrift wird von selbst hell oder dunkel – passend zur Farbe und, je durchsichtiger, zum Hintergrundbild. Ort: „Mein Standort“ – wo die App
  das Handy zuletzt gefunden hat; das Widget sucht nicht selbst (keine Standortabfrage im
  Hintergrund), nach einem Ortswechsel einmal Nimbus öffnen oder aufs Wetter tippen –, ein
  gespeicherter Ort oder „Zuletzt in Nimbus angesehen“: der Ort, den die App zuletzt zeigte. Es holt das Wetter etwa alle 30 Minuten und auf ↻; was die App gerade geladen
  hat, übernimmt es sofort.
- **Modell je Ort**: In der Ortsliste (lange drücken) wählt man für jeden Ort zuerst „Wie in den
  App-Einstellungen“ oder „Eigenes Modell für diesen Ort“, dann das Modell – auch regionale wie MET
  Nordic (1 km) oder KNMI Harmonie (2 km); außerhalb ihres Gebiets und nach ihren letzten Stunden
  übernimmt „Automatisch“. ⧉ legt einen Ort ein weiteres Mal an, etwa um zwei Modelle nebeneinander zu
  sehen. Alle Modelle mit Gitter, Gebiet und Reichweite: [docs/MODELS.md](docs/MODELS.md).
- **Tablet, Querformat**: ab 600 dp Breite die Kacheln in zwei Spalten (eine Karte, die allein in ihrer
  Zeile stünde, über die volle Breite), quer gehaltene Handys in drei gleich breiten Spalten: der Kopf links, die Kacheln in den zwei anderen
  (nichts unter der Kamera-Aussparung), im Querformat großer Tablets links eine
  Ortsleiste; Einstellungen, Orte, Rückblick und Radar-Bedienung mittig in lesbarer Breite. Unter „Open-Source-Lizenzen“ stehen die Lizenzen
  von Nimbus und aller verwendeten Bibliotheken. Offline die zuletzt geladenen
  Daten.

## Datenquellen

| Zweck | Quelle |
|---|---|
| Vorhersage | [Open-Meteo](https://open-meteo.com): voreingestellt „best match“, wählbar DWD ICON, ECMWF IFS, Météo-France, MET Nordic (MET Norway), KNMI Harmonie, DMI Harmonie, UK Met Office, MeteoSwiss ICON-CH1/-CH2, GeoSphere AROME, ItaliaMeteo ICON-2I; Lücken aus „best match“ |
| Aktuelle Messwerte | DWD-Stationen via [Bright Sky](https://brightsky.dev), [GeoSphere Austria](https://data.hub.geosphere.at), [MeteoSwiss](https://opendatadocs.meteoswiss.ch), [DMI](https://www.dmi.dk/friedata), Flughäfen (METAR, [aviationweather.gov](https://aviationweather.gov)) |
| Sonne und Wolken der Vorhersage | Modell abgeglichen mit DWD MOSMIX (Stationsvorhersage, Europa) via Bright Sky |
| Warnungen, Rückblick | DWD-Warnungen und -Stationen via Bright Sky |
| Gemessen über dem Ort | Niederschlag: DWD-Radar RADOLAN (RW, RY), Deutschland; wo es keine Daten hat, das [KNMI-Radar](https://dataplatform.knmi.nl/dataset/radar-forecast-2-0) samt Vorhersage · Sonnenschein: DWD aus EUMETSAT-MTG-Satellitendaten via [Open-Meteo](https://open-meteo.com/en/docs/satellite-radiation-api), Europa |
| Radar, Warnkarte | DWD ([Open Data](https://opendata.dwd.de/weather/radar/composite/wn/), GeoServer), [KNMI](https://english.knmidata.nl/open-data) (Niederlande), [MET Norway](https://www.met.no/en/free-meteorological-data) (Nordic-Komposit); übriges Europa: [RainViewer](https://www.rainviewer.com/api.html) |
| Satellit | Meteosat (MTG, GeoColour) via [EUMETView](https://view.eumetsat.int) – „Contains modified EUMETSAT Meteosat data“, CC BY 4.0 |
| Blitze | DWD GeoServer: Blitze des Lightning Imagers von Meteosat Third Generation (EUMETSAT), Europa und Afrika |
| Luftqualität, Pollen Europa | Copernicus CAMS via Open-Meteo |
| Pollenflug Deutschland | [DWD-Pollenflug-Gefahrenindex](https://opendata.dwd.de/climate_environment/health/alerts/s31fg.json) |
| Bürger-Messnetz | [Sensor.Community](https://sensor.community) |
| Modellvergleich, Temperatur-/Windgitter | Open-Meteo |
| Streuung der Vorhersage | ECMWF-Ensemble (IFS, 0,25°) via Open-Meteo |
| Pegel, Gezeiten, Hochwasser | PEGELONLINE (WSV), NLWKN, LANUK NRW, LfULG Sachsen, HLNUG, Länderübergreifendes Hochwasserportal – Details in [docs/GAUGES.md](docs/GAUGES.md) |
| Badegewässer | Europäische Umweltagentur, LAGeSo Berlin, Schleswig-Holstein, Meerestemperatur Open-Meteo – Details in [docs/BATHING.md](docs/BATHING.md) |
| Ortsname des Standorts | System-Geocoder, sonst [Nominatim](https://nominatim.org) (OpenStreetMap) |
| Sonne und Mond | auf dem Gerät berechnet (nach SunCalc und J. Meeus) |
| Karte | [OpenFreeMap](https://openfreemap.org) · © OpenMapTiles · © OpenStreetMap-Mitwirkende |

Die freie Open-Meteo-API erlaubt 5.000 Aufrufe pro Stunde und 10.000 pro Tag je IP-Adresse. Die App
cacht deshalb Gitterdaten eine Stunde und zeigt bei Überschreitung die zuletzt gespeicherten Daten.

## Bauen

Voraussetzungen: JDK 21, Android SDK mit Plattform 37 und Build-Tools 36.

```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew testDebugUnitTest      # Unit-Tests, auch Screenshot-Vergleich der Diagramme
./gradlew assembleRelease        # APKs in app/build/outputs/apk/release/
```

Die Diagramme werden in den Tests aus festen Daten gerendert (Robolectric, Roborazzi) und mit den
Referenzbildern in `app/src/test/screenshots/` verglichen; zusätzlich prüft der Test im fertigen
Bild, dass der Cursor mittig auf seinem Balken steht. Nach einer gewollten Änderung des Aussehens
schreibt `./gradlew recordRoborazziDebug` neue Referenzbilder.

Signiert wird mit `keystore/keystore.properties` (nicht im Repository); fehlt die Datei, bleibt die
Release-APK unsigniert (`app-universal-release-unsigned.apk`), so wie F-Droid sie erwartet.

Technik: Kotlin, Jetpack Compose (Material 3), OkHttp, kotlinx.serialization, DataStore, WorkManager,
MapLibre Android, AboutLibraries (Lizenzliste, beim Bauen erzeugt).

### F-Droid

Store-Texte, Bildschirmfotos und Änderungshinweise liegen im F-Droid-Format unter
`fastlane/metadata/android/` (Deutsch und Englisch). Der Entwurf des Build-Rezepts für das
fdroiddata-Repository steht in `docs/fdroid/dev.nimbus.weather.yml`.

### Demo-Modus für visuelle Tests

```bash
adb shell am start -S -n dev.nimbus.weather/.MainActivity \
  --es demo_condition THUNDERSTORM --ez demo_night true \
  --es demo_season AUTUMN --es demo_wind 0.8 --es demo_pollen 0.5
```

`demo_condition`: CLEAR … THUNDERSTORM (siehe `Condition`) · `demo_season`: SPRING, SUMMER, AUTUMN,
WINTER · `demo_wind`: −1…1 · `demo_screen`: radar, places, settings · `demo_radar_temp`:
Temperatur-Verschiebung für die Radarfärbung.

### Projektstruktur

```
app/src/main/java/dev/nimbus/weather/
  data/model      Domänenmodell, WMO-Codes, Einstellungen
  data/remote     Open-Meteo, Bright Sky (DWD), Stationsnetze (GeoSphere, MeteoSwiss, DMI, METAR),
                  Pollen, Sensor.Community, Rückblick, Radar und Satellit über dem Ort
  data/repo       Repository, Wetter jetzt (Messung und Modell), Standort, Speicher,
                  Haltbarkeit der Daten
  ui/background   Animierter Himmel, Jahreszeiten-Partikel
  ui/main         Wetterseite, Karten, Meteogramm, Rückblick
  ui/radar        Radar: Komposite von DWD, KNMI und MET Norway, RainViewer, Radarspeicher, Vorschau,
                  Farbskala, Temperatur-/Windebene
  ui/places, ui/settings, ui/components, ui/theme
  widget          Widget für den Startbildschirm: Inhalt, Ansicht, Einrichtung, Abruf
  util            Einheiten und Formatierung, Sonne und Mond
```

## Lizenz

Nimbus ist freie Software unter der **GNU General Public License, Version 3 oder später**
(`LICENSES/GPL-3.0-or-later.txt`). Es gibt keine Gewährleistung, soweit gesetzlich zulässig.

Jede Datei trägt ihren Lizenzhinweis im Kopf oder in `REUSE.toml` (geprüft mit
[`reuse lint`](https://reuse.software)). Abweichend davon:

- Sonnen- und Mondberechnung in `util/Moon.kt`: teilweise nach SunCalc, © 2026 Volodymyr Agafonkin,
  BSD-2-Clause
- Gradle-Wrapper: Apache-2.0
- Aufgezeichnete API-Antworten in `app/src/test/resources/fixtures/`: Daten von Open-Meteo (auch
  MET Norway), DWD, Copernicus, GeoSphere Austria, MeteoSwiss, DMI und KNMI unter CC BY 4.0, METAR
  (US-Regierung) gemeinfrei, Sensor.Community und Nominatim unter ODbL 1.0, Pegeldaten nach den
  Bedingungen ihrer Herausgeber – im Einzelnen in `REUSE.toml`
- Screenshots in `docs/screenshots/`: CC BY 4.0, mit Wetter-, Radar-, Satelliten- und Kartendaten von
  DWD (Sonnenschein aus EUMETSAT-Daten), Open-Meteo, RainViewer, OpenFreeMap, OpenMapTiles und
  OpenStreetMap-Mitwirkenden (ODbL)

Idee, Entscheidungen und Tests: Thorsten Schnebeck. Geschrieben von Anthropic Claude Opus 5.5
(KI-generierter Inhalt).
