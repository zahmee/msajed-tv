# Third-party notices

## Places list

- File: `app/src/main/assets/places_sa.tsv`
- Source: [GeoNames](https://www.geonames.org/), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), taken from the phone app's list (GeoNames files of 19 November 2026).
- Changes: only places in Saudi Arabia were kept; spelling and regions were corrected; repeated entries were removed; districts were linked to their city; and the main places in `tools/places_main.tsv` were added. Positions of the main places were checked against GeoNames, [Wikidata](https://www.wikidata.org/) (CC0) and OpenStreetMap search.
- Added or moved to another region: 574 centres and villages in `tools/places_centres.tsv`. Names come from [Wikidata](https://www.wikidata.org/) (CC0) and the list of official centres on [Arabic Wikipedia](https://ar.wikipedia.org/). Positions are Wikidata's, of the place or of a mosque in it, or those of the GeoNames file for Saudi Arabia of 30 December 2026. They were compared with [OpenStreetMap](https://www.openstreetmap.org/copyright), © OpenStreetMap contributors, [ODbL](https://opendatacommons.org/licenses/odbl/); for 77 centres OpenStreetMap alone showed where the place is, and the position stored is that of the nearest mosque in Wikidata.
- Built by `tools/build_places.py`.

## Font

- Files: `app/src/main/res/font/noto_naskh_arabic_regular.ttf`, `app/src/main/res/font/noto_naskh_arabic_bold.ttf`
- Noto Naskh Arabic 1.08, copyright 2014 Google Inc., licensed under the [SIL Open Font License 1.1](docs/licenses/noto-naskh-arabic-OFL.txt). Taken unchanged from Android; only the file names differ.
