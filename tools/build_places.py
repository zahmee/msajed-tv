"""Builds app/src/main/assets/places_sa.tsv, the offline list of Saudi places.

    python -I tools/build_places.py "D:/new project/tasbih/app/src/main/assets/places_ar.tsv"

Merges three lists:
  * tools/places_main.tsv - governorates and main towns, checked by hand. It wins every conflict.
  * the phone app's places_ar.tsv - towns, villages and districts from GeoNames (CC BY 4.0).
  * tools/places_centres.tsv - official centres and villages the phone list lacks; its header tells where they
    come from. Added only where the other two have no place of that name in the region.

Each line of the result:  latitude, longitude, name, region number, kind, extra
  kind   g = governorate or region seat, t = town, v = village, d = district of a city
  extra  the city of a district; other names of a main place (comma separated)
Lines are ordered by region, then kind, then name, which is the order the picker shows.
"""
import collections
import io
import math
import os
import re
import sys
import unicodedata

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = os.path.join(HERE, "places_main.tsv")
CENTRES = os.path.join(HERE, "places_centres.tsv")
OUTPUT = os.path.join(HERE, "..", "app", "src", "main", "assets", "places_sa.tsv")

# Same order as Region in Places.kt.
REGIONS = ["الرياض", "مكة المكرمة", "المدينة المنورة", "القصيم", "الشرقية", "عسير", "تبوك", "حائل",
           "الحدود الشمالية", "جازان", "نجران", "الباحة", "الجوف"]

# Big cities reach farther when looking for the city a district belongs to (km).
CITY_REACH = {"الرياض": 45, "جدة": 40, "مكة المكرمة": 25, "المدينة المنورة": 25, "الدمام": 12, "نجران": 25,
              "بريدة": 15, "الطائف": 20, "تبوك": 20, "حائل": 20}
# Inside this distance of their own centre these towns keep their districts, though a big city is near.
OWN_KM = {"الدرعية": 4, "الجموم": 4, "بحرة": 4, "الخبر": 8, "الظهران": 5}


def clean(name):
    name = unicodedata.normalize("NFC", name)
    name = re.sub("[\u064b-\u0652\u0670\u0640]", "", name)  # vowel marks, tatweel
    name = name.replace("ٲ", "أ").replace("ٱ", "ا").replace("اْ", "أ").replace("_", " ")
    name = re.sub(r"\([^)]*\)", " ", name)
    name = re.sub(r"\s+و\s?تشمل$", "", name)  # "X, which includes", cut off at the source
    name = re.sub(r"\s*-\s*", " - ", name)
    name = re.sub(r"\s+", " ", name).strip(" -،,.")
    return " ".join(spelled(w) for w in name.split(" "))


# Words GeoNames writes without their hamza. Unclear local names are left as they are.
WORDS = {"ال": "آل", "إبن": "ابن", "ابى": "أبي", "ابار": "آبار", "الاسكان": "الإسكان", "الاله": "الإله"}
UNCLEAR = {"ابن", "الاقتصادية", "انحابة", "انشيفة", "اخفة", "ادثة", "ابضة", "اضفر", "ابديعة"}


# Misspelt in the phone list; GeoNames' Latin name, OpenStreetMap and the official list agree on these.
RENAMED = {"القويلق": "الفويلق", "الشغلانية": "الشعلانية"}


def spelled(word):
    if word in WORDS or word in UNCLEAR:
        return WORDS.get(word, word)
    if word.startswith("الا"):
        return "الأ" + word[3:]
    return "أ" + word[1:] if word.startswith("ا") and not word.startswith("ال") else word


def key(name):
    """Spelling-insensitive form, only for comparing."""
    name = re.sub("[أإآ]", "ا", clean(name)).replace("ة", "ه").replace("ى", "ي").replace("ؤ", "و").replace("ئ", "ي")
    return re.sub(r"\bال", "", name.replace("ء", "")).strip()


def km(a, b):
    la1, lo1, la2, lo2 = map(math.radians, (a["lat"], a["lon"], b["lat"], b["lon"]))
    h = math.sin((la2 - la1) / 2) ** 2 + math.cos(la1) * math.cos(la2) * math.sin((lo2 - lo1) / 2) ** 2
    return 12742 * math.asin(math.sqrt(h))


def region_of(text):
    text = re.sub("^(المنطقة|منطقة) ", "", clean(text))
    return REGIONS.index(text) if text in REGIONS else None


def read_main():
    places = []
    with io.open(MAIN, encoding="utf-8") as lines:
        for line in lines:
            if line.startswith("#") or not line.strip():
                continue
            name, region, lat, lon, kind, aliases = line.rstrip("\n").split("\t")
            places.append(dict(name=name, region=REGIONS.index(region), lat=float(lat), lon=float(lon), kind=kind,
                               extra=aliases, keys={key(n) for n in [name] + [a for a in aliases.split(",") if a]}))
    return places


def read_phone(path):
    places = []
    with io.open(path, encoding="utf-8") as lines:
        for line in lines:
            lat, lon, name, region, country, flags = line.rstrip("\n").split("\t")
            if country != "SA" or float(lat) > 32.2:  # one entry lies in Iraq
                continue
            kind = "d" if "x" in flags else "t" if "t" in flags else "v"
            places.append(dict(name=RENAMED.get(clean(name), clean(name)), region=region_of(region), lat=float(lat), lon=float(lon), kind=kind,
                               extra="", raw=name))
    return places


def read_centres():
    with io.open(CENTRES, encoding="utf-8") as lines:
        rows = [line.rstrip("\n").split("\t") for line in lines if line.strip() and not line.startswith("#")]
    return [dict(name=clean(n), region=REGIONS.index(region), lat=float(lat), lon=float(lon), kind=kind, extra="")
            for n, region, lat, lon, kind, *_ in rows]


def same_as_main(place, main):
    """The phone entry is a main place under the same or another of its names."""
    k = key(place["name"])
    reach = 5 if place["kind"] == "d" else 12
    if k == key("وادي الدواسر"):
        reach = 60  # the governorate's middle, not the town
    return any(k in m["keys"] and km(place, m) <= reach for m in main)


def main(phone_path):
    main_places = read_main()
    phone = read_phone(phone_path)
    report = collections.Counter(phone=len(phone))

    kept = []
    for p in phone:
        if len(p["name"]) < 2:
            report["unusable name"] += 1
        elif same_as_main(p, main_places):
            report["already a main place"] += 1
        elif any(key(q["name"]) == key(p["name"]) and km(p, q) < 1.5 for q in kept if abs(q["lat"] - p["lat"]) < 0.02):
            report["repeated"] += 1
        else:
            kept.append(p)

    # The region of the governorates around is trusted over a missing or lone different one.
    everything = main_places + kept
    changed = []
    for p in kept:
        near = sorted((q for q in everything if q is not p and q["region"] is not None and
                       abs(q["lat"] - p["lat"]) < 1.5 and abs(q["lon"] - p["lon"]) < 1.5), key=lambda q: km(p, q))[:9]
        votes = collections.Counter()
        for q in near:
            votes[q["region"]] += 3 if q["kind"] == "g" else 1
        if not votes:
            continue
        best, score = votes.most_common(1)[0]
        if p["region"] is None or (votes[p["region"]] == 0 and score >= 6):
            changed.append((p["name"], p["region"], best, round(p["lat"], 2), round(p["lon"], 2)))
            p["new_region"] = best
    for p in kept:
        p["region"] = p.pop("new_region", p["region"])
    # GeoNames puts whole clusters under the wrong region, such as the villages of Ranyah under Asir.
    # Next to one region's seat and far from every place of its own region: it belongs to the seat.
    for p in kept:
        nearest = min(main_places, key=lambda m: km(p, m))
        if p["region"] is None or nearest["region"] == p["region"] or nearest["kind"] != "g":
            continue
        there = km(p, nearest)
        own_region = min(km(p, m) for m in main_places if m["region"] == p["region"])
        if there <= 60 and own_region > 60 and own_region > 2.5 * there:
            changed.append((p["name"], p["region"], nearest["region"], round(p["lat"], 2), round(p["lon"], 2)))
            p["region"] = nearest["region"]
    report["region set or corrected"] = len(changed)
    kept = [p for p in kept if p["region"] is not None]

    towns = main_places + [p for p in kept if p["kind"] == "t"]
    known = {(k, m["region"]) for m in main_places for k in m["keys"]} | {(key(p["name"]), p["region"]) for p in kept}
    centres = []
    for p in read_centres():
        k = key(p["name"])
        if (k, p["region"]) in known:
            continue
        # The same place under a neighbouring region: the official list of centres decides.
        same = [q for q in kept if q["kind"] != "d" and key(q["name"]) == k and km(p, q) <= 8]
        for q in same:
            q["region"] = p["region"]
        report["moved to the region of the official list"] += len(same)
        if not same:
            centres.append(p)
    report["centres added"] = len(centres)
    kept += centres

    cities = {m["name"]: m for m in main_places}
    for p in kept:
        if p["kind"] != "d":
            continue
        own = [t for t in main_places if t["name"] in OWN_KM and km(p, t) <= OWN_KM[t["name"]]]
        big = [cities[c] for c, reach in CITY_REACH.items() if km(p, cities[c]) <= reach]
        parent = min(own or big or towns, key=lambda t: km(p, t))
        if km(p, parent) > 40:
            p["kind"] = "v"  # not near any city: a settlement, whatever the source called it
        else:
            p["extra"], p["region"] = parent["name"], parent["region"]

    result = main_places + kept
    result.sort(key=lambda p: (p["region"], "gtvd".index(p["kind"]), key(p["name"]), p["lat"]))
    # Governorates keep the hand-made order: the region's capital first, then the larger ones.
    order = {id(p): i for i, p in enumerate(main_places)}
    # Districts are grouped by their city, in the same order.
    city_order = {m["name"]: i for i, m in enumerate(main_places)}
    result.sort(key=lambda p: (p["region"], "gtvd".index(p["kind"]), order[id(p)] if p["kind"] == "g" else
                               city_order.get(p["extra"], 999) if p["kind"] == "d" else 0))
    os.makedirs(os.path.dirname(OUTPUT), exist_ok=True)
    with io.open(OUTPUT, "w", encoding="utf-8", newline="\n") as out:
        for p in result:
            out.write("%.4f\t%.4f\t%s\t%d\t%s\t%s\n" % (p["lat"], p["lon"], p["name"], p["region"], p["kind"], p["extra"]))
    report["main"], report["result"] = len(main_places), len(result)
    print(dict(report))
    print(dict(collections.Counter(p["kind"] for p in result)), "bytes", os.path.getsize(OUTPUT))
    if "-v" in sys.argv:
        for name, old, new, lat, lon in changed:
            print(name, REGIONS[old] if old is not None else "-", "=>", REGIONS[new], lat, lon)


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    main(sys.argv[1])
