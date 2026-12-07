<!--
  Nimbus - docs/STATIONS.en.md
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

<p align="right"><a href="STATIONS.md">Deutsch</a></p>

# Measured values – station networks

As of **5 October 2026** (Nimbus 1.34.1).

With the setting "Current values: measured, not modelled" (on by default) the top of the
weather page shows the values of the nearest weather station instead of the model's for the place.
The note "Measured at DWD station Norderney (13.5 km)" names the station of the temperature; its ⓘ
lists for each value whether it was measured (and at which station) or comes from the model.

<p align="center"><img src="screenshots/en/station.png" width="300" alt="Source of the values: measured at the station or from the model"></p>

## Networks

| Area | Network | Interval | Values | Licence |
|---|---|---|---|---|
| Germany | DWD via [Bright Sky](https://brightsky.dev) | 10 minutes | temperature, dew point, humidity, pressure, wind, gusts, visibility, cloud cover, precipitation, weather (rain, snow, fog, thunder), sunshine | CC BY 4.0 (DWD) |
| Austria | [GeoSphere Austria](https://data.hub.geosphere.at), TAWES | 10 minutes | temperature, dew point, humidity, pressure, wind, gusts, precipitation | CC BY 4.0 |
| Switzerland | [MeteoSwiss](https://opendatadocs.meteoswiss.ch), SwissMetNet | 10 minutes | temperature, dew point, humidity, pressure, wind, gusts | CC BY 4.0 |
| Denmark | [DMI](https://www.dmi.dk/friedata), metObs | 10 minutes | temperature, dew point, humidity, pressure, wind, gusts, visibility, cloud cover, precipitation | CC BY 4.0 |
| worldwide | airports (METAR) via [aviationweather.gov](https://aviationweather.gov) | 30 minutes, temperature in whole degrees | temperature, dew point, pressure, wind, gusts, visibility (up to 10 km), cloud cover, weather | public domain (US government) |

None of them needs an account or a key. The station lists of GeoSphere and MeteoSwiss are kept for
a week, "reload" fetches them anew; of the DMI's the app asks only for the stations around the
place.

## Which station stands for the place

1. **Near:** at most 30 km away, the reading at most two hours old.
2. **Network before airport:** a national 10-minute network goes first; an airport only where none
   measures. Among them, the nearest station.
3. **At the place's height:** each value counts only from a station at most 300 m higher or lower
   than the place – 300 m make about 2 K and decide between rain and snow, fog and sun. The valley
   station does not measure the summit, nor the summit station the valley. Only the pressure reduced
   to sea level holds at any height.
4. **Near the model:** a measured temperature more than 10 K off the model's belongs to another
   place; the station gives nothing then.
5. **Each value with its own station:** Bright Sky fills values the main station does not report
   right now from other stations. Each such value is held to 3. and 4. with its own station; if it
   fails, the app first takes the main station's own latest hourly value.

## The sky "now"

What is measured over the place itself goes before any station – the station may stand 5 to 30 km
away. The models' cloud cover counts thin high veil clouds too, through which the sun shines; so
the sunshine decides. In order:

- **The satellite over the place:** the sunshine of its newest hour (at most 90 minutes after its
  end – the next one comes only 20 to 25 minutes after its own) decides: from 45 minutes sunny, from
  15 minutes partly cloudy, (almost) none under a high sun (from 10°) cloudy. Only a station within
  its pixel (2.5 km) measures the place itself and keeps its sky. Precipitation over the place is
  the radar's (below).
- Otherwise: if the station observes rain, snow, fog or thunder, that holds.
- Otherwise the station's **measured sunshine** (last half hour, else last hour) brightens the sky:
  from 45 minutes per hour sunny, from 15 minutes partly cloudy. Little sun measured leaves the sky
  as it is.
- Where the station measures the sky **overcast** (7/8), no sun shines now. A clear reading is not
  taken: the ceilometer does not see thin high cloud.
- Without a measurement the forecast's running hour counts – the model's sun and cloud weighed with
  DWD MOSMIX ([MODELS.en.md](MODELS.en.md)).
- At night there is no sunshine to measure; the sky stays the forecast's.

The running hour in the day chart shows the same weather as the header.

## Measured over the place: radar and satellite

A station often lies 20–40 km away – a shower in between slips through. For precipitation,
sunshine and lightning of the day charts (today and the look-back) Nimbus therefore measures over
the place itself:

| Quantity | Source | Area | Delay |
|---|---|---|---|
| Precipitation | DWD radar RADOLAN RW (hourly sum, adjusted to the rain gauges, 1 km) | Germany | about 30 min |
| Precipitation, the newest hour | DWD radar RADOLAN RY (5-minute sums) | Germany | a few minutes |
| Showers over the place | DWD radar map (WN analysis, reflectivity every 5 minutes – the picture the radar shows), about 3½ days back | Germany | a few minutes |
| Sunshine | DWD from EUMETSAT MTG satellite data, via Open-Meteo (2.5 km) | Europe | about 20 min |
| Lightning | DWD from MTG's Lightning Imager; flashes within about 15 km make an hour a thunderstorm | Europe, Africa | a few minutes |

A station within one radar pixel (1 km) measures the place itself: its precipitation stays, the
radar only fills its gaps. An hour's weather symbol follows the amount that holds: rain a distant
station saw and the radar did not measure over the place leaves the hour dry; rain the radar
measured where the station saw nothing fall shows as rain. No amount, no rain symbol.

The radar's hourly sums count in tenths of a millimetre: a shower of a few minutes sums to 0.0
there. Whether one fell over the place, the radar map's 5-minute steps tell: a step from about
12 dBZ (0.2 mm/h, where the map paints opaque) is precipitation reaching the ground; weaker echoes
often evaporate on the way down. When a shower fell, a radar sum below a tenth does not wipe out a
station's amount – it stays – and where no station measured anything the hour reads ">0 mm" with a
drizzle symbol. When the radar map saw nothing over the place, an hour stays dry even if a distant
station measured rain. Where the steps are not known, the station's amount stays as well.

The same holds for the weather now: the radar's (RY) latest quarter of an hour over the place
decides whether and how it falls just now – before a distant station and before the model. A
single 5-minute step from 0.2 mm/h in it is enough: a short shower falls now even when the quarter
hour's average stays below. The page
does not wait for it, the radar follows. When an answer does not come, the last one holds for
another half hour: the sky does not change its source with every load.

When no DWD radar measures over the place – one out of service, say – the DWD answers "no data"
(RY −1, analysis and nowcast −999 dBZ; dry is about −64 dBZ). That counts as dry nowhere. Where
the KNMI's radar measures then (the Netherlands and their neighbours, north-western Germany to
about 9.5° east), it stands in: its reflectivity every 5 minutes (1 km, the same rules as the
DWD's; dry −32 dBZ, "no data" 95.5) for now and the look-back, its radar nowcast (pySTEPS, 1 km,
5-minute steps for two hours) for the hours ahead. Without a key the KNMI allows 1000 requests an
hour for everybody together, so Nimbus asks it in this case only. Where it does not measure
either, the station and the model take the place. The precipitation card says so ("DWD radar out
of service here – precipitation from the KNMI radar" or "… values from station and model, less
precise"), the data sources name the KNMI.

For the next two hours Nimbus takes the DWD's radar nowcast (WN, reflectivity every 5 minutes,
turned into rain by Marshall–Palmer, Z = 200·R^1.6; weaker than 8 dBZ: none). With the measured
steps of the running hour it replaces the model in the quarter hours and hours it covers in full:
amount and symbol by the radar, and in the hourly strip the amount instead of the chance (">0 mm"
where a shower brings less than a tenth of a millimetre). A quarter hour counts as wet when its
sum reaches 0.05 mm or one of its 5-minute steps 0.2 mm/h – so the precipitation notice tells of a
shower of five minutes too. When the next quarter hours show only weaker echoes, it says "Possibly
some drizzle". After that the model holds again. The look-back shows today's hours to come the same way.

What the radar measures over the place now (RY) and its nowcast (WN) are read from the DWD's
radar files on its file server (opendata.dwd.de): RY as one file of 20 to 30 kB for every 5
minutes, WN as one archive of 0.8 to 1.6 MB (depending on the weather) with the analysis and the 24 steps of its nowcast – both
on the same 1 km grid (1100 × 1200 cells), from which the value of the cell over the place is
taken. The server hands out stored files as they are; fetched once, they serve all places.

The DWD names a 5-minute step of its radar by the time of the radars' scan and counts it into the
5 minutes that follow: the scan of 12:55 is the precipitation from 12:55 to 13:00 and the last
step of the hour to 13:00. The map service and the nowcast (WN) name the step by its scan, an RY
file carries the end of the 5 minutes in its name and is there some 20 seconds after it. Nimbus
keeps every step under the end of its 5 minutes; quarter hours and hours are made of the steps
that end in them. The DWD's hourly sums (RW) show the assignment: on 7 December 2026 the sums to
15:20 and 15:30 UTC agreed best with the twelve RY files that end in the hour (correlation 0.96
and 0.97; shifted by one step 0.93 to 0.96).

The DWD's map service (maps.dwd.de) computes every answer and is not made for a request from
every device every few minutes. Nimbus asks it for the measurement and the nowcast over the place
only where the files bring none. It answers from several servers in turn; one of them at times
fails every request for the nowcast with an error ("InvalidDimensionValue") instead of the
values. So Nimbus asks it up to three times, each try at most 7 seconds – the next one reaches
another server. If the nowcast still does not come, its steps from the last load hold on while it
is at most half an hour old; the cards of the hours ahead (hourly strip, day chart, precipitation
today) show this with a yellow dot, and it is asked for again after 2 minutes. So the display does
not jump between radar and model with every load. For "My location" the last answer holds too when
the new position lies in the same radar pixel (at most 1 km away).

The same rule holds for the page's other sources. When one does not answer, its last answer
stands in while it still stands for now: the station's readings 30 minutes, the satellite's hours
90 minutes, ICON-D2's chance of precipitation 3 hours (a run every 3 hours), MOSMIX 6 hours (the
long run every 6 hours), the DWD's warnings until their end – a warning does not vanish for one
load. The tiles with the values of now, the cards of the hours (MOSMIX), the warnings and the line
"Measured at …" (station and satellite) show this with a yellow dot; it is asked for again after
2 minutes. Without a last answer (a place's first load) the model's values hold – yellow as well.

Temperature and wind still come from the station. Below the chart it says where the measurements
come from. An hour without a measurement shows no bar; the forecast stands in the value table's
"expected" column.

### Sunshine: learnt from the weather of the hour

The sunshine duration Open-Meteo derives from the satellite data counts an hour with passing
showers as fully sunny once the hour's mean direct irradiance is high enough. Nimbus therefore
estimates the minutes of sunshine from what the satellite and the model say of the hour – with
no month and no place:

| Feature | From |
|---|---|
| Open-Meteo's sunshine duration (of worth as "sun or not") | satellite |
| direct and global irradiance against a clear sky's | satellite, the sun's height |
| share of diffuse irradiance (haze, veils of cloud) | satellite |
| height of the sun | computed |
| low cloud (fog, stratus) | forecast model |

A gradient-boosting model (100 small decision trees) learnt it from 18 DWD stations measuring
sunshine, from Arkona to the Zugspitze, from 20 February (the start of the satellite archive) to
9 October 2026, the satellite right at each station – 59,000 hours with the sun above the
horizon. It was checked so that neither place nor season give anything away: every month left
out of the learning once and judged only on the 9 stations the model never saw.

| | Open-Meteo | share of the direct irradiance (1.37.6) | learnt model |
|---|---|---|---|
| mean error of an hour | 11.8 min | 8.7 min | 7.1 min |
| systematically too much | +6.4 min/h | +0.7 min/h | −0.5 min/h |
| mean error of a day | 88 min | 61 min | 53 min |
| bias of the months Feb … Oct | +12 … +1 min/h | +6.5 … −4.0 min/h | +2.0 … −2.1 min/h |

The bias that moved from month to month with a fixed share lies in the weather: clear winter
air, hazy summer air, fog. With ICON's low cloud instead of the preset model the result stays
the same (7.0 min an hour). There are no satellite data for the winter (November to January) yet.
The tool that fetches the data, checks and writes the model:
[tools/sunshine_calibration.py](../tools/sunshine_calibration.py).

### Sunshine of the forecast

The sunshine duration Open-Meteo gives with the forecast models comes from the hour's mean direct
irradiance too – an hour of a shower with sun around it counts as fully sunny there. Nimbus
therefore reads it with the rest of the hour: the model's sunshine duration, its direct irradiance
against a clear sky's, the sun's height, the cloud cover and the precipitation. Learnt from the
same 18 stations against Open-Meteo's archived forecasts (best_match), checked the same way –
every month left out once, judged only on stations not learnt from:

| | Open-Meteo | learnt model |
|---|---|---|
| mean error of an hour | 13.7 min | 8.9 min |
| systematically too much | +9.3 min/h | +0.4 min/h |
| mean error of a day | 125 min | 72 min |

With ICON instead of best_match: 13.5 → 8.7 min an hour. It costs one more field in the request
(the direct irradiance); without it the error of a day would be 83 min.

## Checked, not built in

| Network | Finding |
|---|---|
| KNMI (Netherlands) | station data only through the Open Data API with a personal key |
| MET Norway (Frost) | only with a registered client ID |
| Météo-France | only with a personal API key |

For these, every user would have to apply for a key of their own, which the app would keep
encrypted on the device. That is still open; until then the Netherlands, Norway and France get the
airports' values.
