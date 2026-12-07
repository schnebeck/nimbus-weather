<!--
  Nimbus - docs/STATIONS.md
  Measured values now: which station networks Nimbus uses, which station stands for a place, and why.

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

<p align="right"><a href="STATIONS.en.md">English</a></p>

# Messwerte – Stationsnetze

Stand: **5. Oktober 2026** (Nimbus 1.34.1).

Mit der Einstellung „Aktuelle Werte: Messung statt Modell“ (voreingestellt an) zeigt die Wetterseite
oben die Werte der nächsten Wetterstation statt der Modellwerte für den Ort. Der Hinweis
„Gemessen an DWD-Station Norderney (13,5 km)“ nennt die Station der Temperatur; ⓘ daran listet für
jeden Wert, ob er gemessen ist (und an welcher Station) oder vom Modell kommt.

<p align="center"><img src="screenshots/station.png" width="300" alt="Herkunft der Werte: gemessen an der Station oder vom Modell"></p>

## Netze

| Gebiet | Netz | Takt | Messwerte | Lizenz |
|---|---|---|---|---|
| Deutschland | DWD über [Bright Sky](https://brightsky.dev) | 10 Minuten | Temperatur, Taupunkt, Feuchte, Luftdruck, Wind, Böen, Sichtweite, Bewölkung, Niederschlag, Wetter (Regen, Schnee, Nebel, Gewitter), Sonnenschein | CC BY 4.0 (DWD) |
| Österreich | [GeoSphere Austria](https://data.hub.geosphere.at), TAWES | 10 Minuten | Temperatur, Taupunkt, Feuchte, Luftdruck, Wind, Böen, Niederschlag | CC BY 4.0 |
| Schweiz | [MeteoSwiss](https://opendatadocs.meteoswiss.ch), SwissMetNet | 10 Minuten | Temperatur, Taupunkt, Feuchte, Luftdruck, Wind, Böen | CC BY 4.0 |
| Dänemark | [DMI](https://www.dmi.dk/friedata), metObs | 10 Minuten | Temperatur, Taupunkt, Feuchte, Luftdruck, Wind, Böen, Sichtweite, Bewölkung, Niederschlag | CC BY 4.0 |
| weltweit | Flughäfen (METAR) über [aviationweather.gov](https://aviationweather.gov) | 30 Minuten, Temperatur in ganzen Grad | Temperatur, Taupunkt, Luftdruck, Wind, Böen, Sichtweite (bis 10 km), Bewölkung, Wetter | gemeinfrei (US-Regierung) |

Alle Netze kommen ohne Konto und ohne Schlüssel aus. Die Stationslisten von GeoSphere und
MeteoSwiss hält die App eine Woche, „Neu laden“ holt sie frisch; beim DMI fragt sie nur die
Stationen um den Ort ab.

## Welche Station für den Ort steht

1. **Nah:** höchstens 30 km entfernt, die Messung höchstens zwei Stunden alt.
2. **Netz vor Flughafen:** Ein nationales 10-Minuten-Netz geht vor; ein Flughafen nur, wo keines
   misst. Darunter die nächste Station.
3. **In der Höhe des Ortes:** Jeder Wert zählt nur von einer Station, die höchstens 300 m höher
   oder tiefer liegt als der Ort – 300 m machen etwa 2 K und entscheiden zwischen Regen und Schnee,
   Nebel und Sonne. Die Talstation misst nicht den Gipfel, die Gipfelstation nicht das Tal. Nur der
   auf Meereshöhe umgerechnete Luftdruck gilt in jeder Höhe.
4. **Nahe am Modell:** Weicht die gemessene Temperatur mehr als 10 K vom Modell ab, gehört die
   Messung zu einem anderen Ort; die Station gibt dann nichts.
5. **Jeder Wert mit seiner Station:** Bright Sky füllt Werte, die die Hauptstation gerade nicht
   meldet, von anderen Stationen auf. Für jeden solchen Wert gelten 3. und 4. mit dessen eigener
   Station; fehlt er, nimmt die App zuerst den letzten Stundenwert der Hauptstation selbst.

## Der Himmel „jetzt“

Was über dem Ort selbst gemessen wird, geht jeder Station vor – die Station kann 5 bis 30 km entfernt
stehen. Die Bewölkung der Modelle zählt auch dünne, hohe Schleierwolken mit, durch die die Sonne
scheint; deshalb entscheidet der Sonnenschein. Der Reihe nach:

- **Satellit über dem Ort:** Der Sonnenschein seiner letzten Stunde (höchstens 90 Minuten nach ihrem
  Ende – die nächste kommt erst 20 bis 25 Minuten nach ihrem eigenen) entscheidet: ab 45 Minuten
  sonnig, ab 15 Minuten teils bewölkt, (fast) keiner bei hoher Sonne (ab 10°) bewölkt. Nur eine
  Station innerhalb seines Pixels (2,5 km) misst den Ort selbst und behält ihren Himmel.
  Niederschlag misst über dem Ort das Radar (unten).
- Sonst: Beobachtet die Station Regen, Schnee, Nebel oder Gewitter, gilt das.
- Sonst hellt der **gemessene Sonnenschein** der Station (letzte halbe Stunde, sonst letzte Stunde)
  den Himmel auf: ab 45 Minuten je Stunde sonnig, ab 15 Minuten teils bewölkt. Wenig gemessene Sonne
  lässt den Himmel, wie er ist.
- Misst die Station den Himmel **bedeckt** (7/8), scheint jetzt keine Sonne. Einen klaren Messwert
  nimmt die App nicht: Das Wolkenmessgerät sieht dünne hohe Wolken nicht.
- Ohne Messung gilt die laufende Stunde der Vorhersage – Sonne und Wolken des Modells mit DWD MOSMIX
  abgeglichen ([MODELS.md](MODELS.md)).
- Nachts gibt es keinen Sonnenschein zu messen; der Himmel bleibt der der Vorhersage.

Die laufende Stunde im Tagesdiagramm zeigt dasselbe Wetter wie die Kopfzeile.

## Gemessen über dem Ort: Radar und Satellit

Eine Station liegt oft 20–40 km entfernt – ein Schauer dazwischen fällt durchs Raster. Für
Niederschlag, Sonnenschein und Blitze der Tagesdiagramme (heute und Rückblick) misst Nimbus deshalb
über dem Ort selbst:

| Größe | Quelle | Gebiet | Verzug |
|---|---|---|---|
| Niederschlag | DWD-Radar RADOLAN RW (Stundensumme, an Bodenmessungen angeglichen, 1 km) | Deutschland | ca. 30 min |
| Niederschlag, jüngste Stunde | DWD-Radar RADOLAN RY (5-Minuten-Summen) | Deutschland | wenige Minuten |
| Schauer über dem Ort | DWD-Radarbild (WN-Analyse, Reflektivität alle 5 Minuten – dasselbe Bild wie im Radar), etwa 3½ Tage zurück | Deutschland | wenige Minuten |
| Sonnenschein | DWD aus EUMETSAT-MTG-Satellitendaten, über Open-Meteo (2,5 km) | Europa | ca. 20 min |
| Blitze | DWD aus dem Lightning Imager von MTG; Blitze im Umkreis von etwa 15 km machen eine Stunde zum Gewitter | Europa, Afrika | wenige Minuten |

Eine Station innerhalb eines Radarpixels (1 km) misst den Ort selbst: Ihr Niederschlag bleibt, das
Radar füllt nur ihre Lücken. Das Wettersymbol einer Stunde folgt der Menge, die gilt: Sieht eine
entfernte Station Regen, den das Radar über dem Ort nicht misst, bleibt die Stunde trocken; misst
das Radar Regen, wo die Station nichts fallen sah, zeigt sie Regen. Ohne Menge kein Regensymbol.

Die Stundensummen des Radars zählen in Zehntelmillimetern: Ein Schauer von wenigen Minuten ergibt
dort 0,0. Ob einer über dem Ort fiel, zeigen die 5-Minuten-Schritte des Radarbilds: Ein Schritt ab
etwa 12 dBZ (0,2 mm/h, ab hier malt die Karte deckend) ist Niederschlag, der den Boden erreicht;
schwächere Echos verdunsten oft auf dem Weg nach unten. Fiel ein Schauer, löscht eine Radarsumme
unter einem Zehntel die Menge einer Station nicht – sie bleibt stehen –, und hat keine Station etwas
gemessen, steht „>0 mm“ mit Nieselsymbol. Sah das Radarbild nichts über dem Ort, bleibt eine Stunde
trocken, auch wenn eine entfernte Station Regen maß. Sind die Schritte nicht bekannt, bleibt die
Menge der Station ebenfalls stehen.

Dasselbe gilt für das Wetter jetzt: Die jüngste Viertelstunde des Radars (RY) über dem Ort
entscheidet, ob und wie es gerade fällt – vor einer entfernten Station und vor dem Modell. Ein
einzelner 5-Minuten-Schritt ab 0,2 mm/h darin genügt: Ein kurzer Schauer fällt jetzt, auch wenn
der Mittelwert der Viertelstunde darunter bleibt. Die Seite
wartet nicht darauf, das Radar kommt nach. Bleibt eine Antwort aus, gilt die letzte noch eine halbe
Stunde: Der Himmel wechselt seine Quelle nicht mit jedem Laden.

Misst kein DWD-Radar über dem Ort – etwa wenn eines ausgefallen ist –, meldet der DWD „keine Daten“
(RY −1, Analyse und Vorhersage −999 dBZ; trocken ist rund −64 dBZ). Das zählt nirgends als
trocken. Wo dann das Radar des KNMI misst (die Niederlande und ihre Nachbarn, der Nordwesten
Deutschlands bis etwa 9,5° Ost), springt es ein: seine Reflektivität alle 5 Minuten (1 km,
gleiche Regeln wie beim DWD; trocken −32 dBZ, „keine Daten“ 95,5) für jetzt und den Rückblick,
seine Radarvorhersage (pySTEPS, 1 km, 5-Minuten-Schritte für zwei Stunden) für die nächsten
Stunden. Ohne Schlüssel erlaubt der KNMI für alle zusammen 1000 Anfragen pro Stunde; Nimbus fragt
ihn deshalb nur in diesem Fall. Wo auch er nicht misst, nehmen Station und Modell die Stelle ein.
Die Niederschlagskarte sagt es dann („DWD-Radar hier ausgefallen – Niederschlag vom KNMI-Radar“
bzw. „… Werte von Station und Modell, weniger genau“), die Datenquellen nennen das KNMI.

Für die nächsten zwei Stunden nimmt Nimbus die Radarvorhersage des DWD (WN, Reflektivität alle
5 Minuten, in Regen umgerechnet nach Marshall–Palmer, Z = 200·R^1,6; schwächer als 8 dBZ: nichts).
Mit den gemessenen Schritten der laufenden Stunde ersetzt sie das Modell in den Viertelstunden und
Stunden, die sie ganz abdeckt: Menge und Symbol nach dem Radar, statt der Wahrscheinlichkeit steht
im Stundenstreifen die Menge („>0 mm“, wo ein Schauer weniger als einen Zehntelmillimeter bringt).
Eine Viertelstunde gilt als nass, wenn ihre Summe 0,05 mm erreicht oder einer ihrer
5-Minuten-Schritte 0,2 mm/h – so meldet der Niederschlagshinweis auch einen Schauer von fünf
Minuten. Zeigen die nächsten Viertelstunden nur schwächere Echos, heißt es „Vielleicht etwas
Niesel“. Danach gilt wieder das Modell. Der Rückblick zeigt die kommenden
Stunden von heute ebenso.

Was das Radar jetzt über dem Ort misst (RY) und seine Vorhersage (WN) liest Nimbus aus den
Radardateien des DWD auf seinem Dateiserver (opendata.dwd.de): RY als eine Datei von 20 bis 30 kB je
5 Minuten, WN als ein Archiv von 0,8 bis 1,6 MB (je nach Wetter) mit der Analyse und den 24 Schritten ihrer Vorhersage –
beide auf demselben 1-km-Raster (1100 × 1200 Zellen), aus dem der Wert der Zelle über dem Ort
genommen wird. Der Server liefert gespeicherte Dateien aus, wie sie sind; einmal geholt, dienen
sie allen Orten.

Der DWD benennt einen 5-Minuten-Schritt seines Radars nach der Zeit des Radarumlaufs und zählt ihn
zu den 5 Minuten danach: Der Umlauf von 12:55 ist der Niederschlag von 12:55 bis 13:00 und der
letzte Schritt der Stunde bis 13:00. Kartendienst und Vorhersage (WN) nennen den Schritt nach
seinem Umlauf, eine RY-Datei trägt das Ende der 5 Minuten im Namen und liegt etwa 20 Sekunden
danach bereit. Nimbus führt jeden Schritt unter dem Ende seiner 5 Minuten; Viertelstunden und
Stunden bestehen aus den Schritten, die in ihnen enden. Die Stundensummen des DWD (RW) belegen die
Zuordnung: Am 07.12.2026 stimmten die Summen bis 15:20 und 15:30 UTC am besten mit den zwölf
RY-Dateien überein, die in der jeweiligen Stunde enden (Korrelation 0,96 und 0,97; um einen
Schritt verschoben 0,93 bis 0,96).

Der Kartendienst des DWD (maps.dwd.de) berechnet jede Antwort einzeln und ist nicht dafür gemacht,
dass jedes Gerät ihn alle paar Minuten fragt. Nimbus fragt ihn für Messung und Vorhersage über dem
Ort nur, wenn die Dateien nichts bringen. Er beantwortet die Anfragen reihum von mehreren Servern;
einer davon meldet zeitweise bei jeder Anfrage nach der Radarvorhersage einen Fehler
(„InvalidDimensionValue“) statt der Werte. Nimbus fragt ihn deshalb bis zu dreimal, jeden Versuch
höchstens 7 Sekunden – der nächste erreicht einen anderen Server. Bleibt die Vorhersage trotzdem aus, gelten
ihre Schritte aus dem letzten Abruf weiter, solange sie höchstens eine halbe Stunde alt ist; die
Karten mit den kommenden Stunden (Stundenstreifen, Tagesdiagramm, Niederschlag heute) zeigen das mit
gelbem Punkt, nach 2 Minuten wird neu gefragt. So springt die Anzeige nicht mit jedem Abruf zwischen
Radar und Modell hin und her. Für „Mein Standort“ gilt die letzte Antwort auch, wenn die neue
Position im selben Radarpixel liegt (höchstens 1 km entfernt).

Dieselbe Regel gilt für die übrigen Quellen der Seite. Antwortet eine nicht, steht ihre letzte
Antwort ein, solange sie noch für jetzt steht: die Messwerte der Station 30 Minuten, die Stunden
des Satelliten 90 Minuten, die Regenwahrscheinlichkeit von ICON-D2 3 Stunden (ein Lauf alle
3 Stunden), MOSMIX 6 Stunden (der lange Lauf alle 6 Stunden), die Warnungen des DWD bis zu ihrem
Ende – eine Warnung verschwindet nicht für einen Abruf. Die Kacheln mit den Werten von jetzt, die
Stundenkarten (MOSMIX), die Warnungen und die Zeile „Gemessen an …“ (Station und Satellit) zeigen
das mit gelbem Punkt; nach 2 Minuten wird neu gefragt. Ist keine letzte Antwort da (der erste
Abruf eines Ortes), gelten die Werte des Modells – ebenfalls gelb.

Temperatur und Wind kommen weiter von der Station. Unter dem Diagramm steht, woher die Messungen
stammen. Eine Stunde, für die es keine Messung gibt, zeigt keinen Balken; die Prognose steht in der
Werte-Tabelle in der Spalte „erwartet“.

### Sonnenschein: aus der Wetterlage der Stunde gelernt

Die Sonnenscheindauer, die Open-Meteo aus den Satellitendaten ableitet, zählt eine Stunde mit
durchziehenden Schauern schon als voll sonnig, sobald das Stundenmittel der direkten Strahlung
hoch genug ist. Nimbus schätzt die Sonnenminuten deshalb aus dem, was der Satellit und das Modell
über die Stunde sagen – ohne Monat und ohne Ort:

| Merkmal | Herkunft |
|---|---|
| Sonnenscheindauer von Open-Meteo (als „Sonne ja oder nein“ wertvoll) | Satellit |
| direkte und globale Strahlung im Verhältnis zum klaren Himmel | Satellit, Sonnenstand |
| Anteil der diffusen Strahlung (Dunst, Schleierwolken) | Satellit |
| Sonnenhöhe | berechnet |
| tiefe Wolken (Hochnebel, Stratus) | Vorhersagemodell |

Gelernt hat das ein Gradient-Boosting-Modell (100 kleine Entscheidungsbäume) aus 18 DWD-Stationen
mit Sonnenscheinmessung, von Arkona bis zur Zugspitze, vom 20. Februar (Beginn des
Satellitenarchivs) bis 9. Oktober 2026, der Satellit genau am Ort der Station – 59.000 Stunden mit
Sonne über dem Horizont. Geprüft wurde so, dass Ort und Jahreszeit nichts verraten: jeder Monat
einmal aus dem Lernen herausgenommen und nur an den 9 Stationen bewertet, die das Modell nie
gesehen hat.

| | Open-Meteo | Anteil der direkten Strahlung (1.37.6) | gelerntes Modell |
|---|---|---|---|
| mittlere Abweichung einer Stunde | 11,8 min | 8,7 min | 7,1 min |
| systematisch zu viel | +6,4 min/h | +0,7 min/h | −0,5 min/h |
| mittlere Abweichung eines Tages | 88 min | 61 min | 53 min |
| Schieflage der Monate Feb. … Okt. | +12 … +1 min/h | +6,5 … −4,0 min/h | +2,0 … −2,1 min/h |

Die Schieflage, die mit einem festen Anteil von Monat zu Monat wanderte, steckt in der Wetterlage:
klare Winterluft, dunstige Sommerluft, Hochnebel. Mit den tiefen Wolken von ICON statt des
voreingestellten Modells bleibt das Ergebnis gleich (7,0 min je Stunde). Für den Winter
(November bis Januar) gibt es noch keine Satellitendaten. Das Werkzeug, das die Daten holt, prüft
und das Modell schreibt: [tools/sunshine_calibration.py](../tools/sunshine_calibration.py).

### Sonnenschein der Vorhersage

Auch die Sonnenscheindauer, die Open-Meteo zu den Vorhersagemodellen liefert, stammt aus dem
Stundenmittel der direkten Strahlung – eine Stunde mit Schauer und Sonne dazwischen zählt dort
als voll sonnig. Nimbus liest sie deshalb mit dem Rest der Stunde: der Sonnenscheindauer des
Modells, seiner direkten Strahlung im Verhältnis zum klaren Himmel, der Sonnenhöhe, der Bewölkung
und dem Niederschlag. Gelernt an denselben 18 Stationen gegen die archivierten Vorhersagen von
Open-Meteo (best_match), genauso geprüft – jeder Monat einmal ausgelassen, nur an fremden
Stationen bewertet:

| | Open-Meteo | gelerntes Modell |
|---|---|---|
| mittlere Abweichung einer Stunde | 13,7 min | 8,9 min |
| systematisch zu viel | +9,3 min/h | +0,4 min/h |
| mittlere Abweichung eines Tages | 125 min | 72 min |

Mit ICON statt best_match: 13,5 → 8,7 min je Stunde. Das kostet ein Feld mehr in der Anfrage (die
direkte Strahlung); ohne es läge der Tagesfehler bei 83 min.

## Geprüft, aber nicht eingebaut

| Netz | Befund |
|---|---|
| KNMI (Niederlande) | Stationsdaten nur über die Open-Data-API mit persönlichem Schlüssel |
| MET Norway (Frost) | nur mit registrierter Client-ID |
| Météo-France | nur mit persönlichem API-Schlüssel |

Für diese Netze müsste jede Nutzerin und jeder Nutzer einen eigenen Schlüssel beantragen, den die
App verschlüsselt auf dem Gerät speichert. Das ist noch offen. Die Niederlande, Norwegen und
Frankreich bekommen bis dahin die Werte der Flughäfen.
