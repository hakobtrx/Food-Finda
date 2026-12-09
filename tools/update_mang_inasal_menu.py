"""Rebuild Mang Inasal's catalog entries from the supplied price-list PDF."""

from __future__ import annotations

import base64
import re
import zlib
from pathlib import Path


PDF = Path(r"C:\Users\Ramuel James\Downloads\food_prices_minus_7.pdf")
CATALOG = Path("src/main/resources/data/menu-catalog.tsv")
IMAGE_ROOT = Path("src/main/resources/images/food/mang-inasal")


def pdf_pages() -> list[str]:
    data = PDF.read_bytes()
    pages = []
    for match in re.finditer(rb"/Filter \[ /ASCII85Decode /FlateDecode \].*?stream\r?\n", data, re.S):
        start = match.end()
        end = data.find(b"endstream", start)
        stream = data[start:end].rstrip(b"\r\n")
        pages.append(zlib.decompress(base64.a85decode(stream, adobe=True)).decode("latin1"))
    return pages


def decode_pdf_string(value: str) -> str:
    return value.replace(r"\(", "(").replace(r"\)", ")").replace(r"\\", "\\")


def extract_items() -> dict[str, dict[str, int]]:
    result: dict[str, dict[str, int]] = {}
    for page in pdf_pages():
        category = ""
        row_name = None
        row_prices = []
        for line in page.splitlines():
            # PDF generators sometimes include a prefix text-state operator
            # before the string, so find the final parenthesized text run.
            matches = re.findall(r"\(((?:\\.|[^)])*)\)\s*Tj", line)
            value = decode_pdf_string(matches[-1]) if matches else None
            if "/F2 13 Tf" in line and value:
                category = value.title()
                continue
            if not value or "9.5 Tf" not in line:
                continue
            if value in {"Item", "Original", "New Price"}:
                continue
            if re.fullmatch(r"[\d,]+\.\d{2}", value):
                number = int(value.replace(",", "").split(".")[0])
                row_prices.append(number)
                if len(row_prices) == 2 and row_name is not None:
                    result.setdefault(category, {})[row_name] = row_prices[1]
                    row_name = None
                    row_prices = []
            else:
                # Repeated section headings in the document are intentional. A
                # standalone name after a partial page header begins a new row.
                row_name = value
                row_prices = []
    return result


def norm(value: str) -> str:
    value = value.lower().replace("&", " and ").replace("w/", "with")
    value = value.replace("halo - halo", "halo-halo").replace("halo -halo", "halo-halo")
    value = value.replace("chicken oil sachet", "chicken oil")
    value = value.replace("with drink", "with drink")
    value = re.sub(r"[^a-z0-9]+", "", value)
    return value


def main() -> None:
    extracted = extract_items()
    # Section names and exact PDF item names are retained in the app's menu.
    catalog_categories = {
        "Buddy Fiesta": "Buddy Fiesta",
        "Chicken Inasal": "Chicken Inasal",
        "Family Fiesta": "Family Fiesta",
        "Grilled For Sharing": "Grilled Favorites for Sharing",
        "Grilled Liempo": "Grilled Liempo",
        "Halo-Halo": "Halo-Halo",
        "Inumin Atbp": "Inumin Atbp",
        "Lumpia": "Lumpia",
        "Must Try!": "Must Try",
        "Palabok": "Palabok",
        "Party Size": "Party Size",
        "Pork Bbq": "Pork BBQ",
        "Sisig": "Sisig",
        "Sulit Bowls": "Sulit Bowls",
    }
    items: list[tuple[str, str, int]] = []
    for pdf_category, prices in extracted.items():
        category = catalog_categories.get(pdf_category)
        if not category:
            continue
        for name, price in prices.items():
            # Must Try is a curated placement list. Add its entries to their
            # actual sections below instead of duplicating products in the menu.
            if pdf_category == "Must Try!":
                continue
            if pdf_category == "Party Size":
                category = "Pork BBQ"
            if name.startswith("BUDDY FIESTA: ") or name.startswith("FAMILY FIESTA: "):
                name = name.split(": ", 1)[1]
            items.append((category, name, price))

    # PDF omits these names from their home sections while listing them in its
    # recommended / specials blocks. Preserve the listed prices and place them
    # with their matching product categories.
    special_category = {
        "Chicken Inasal & Pork BBQ Family Fiesta with FREE 4 Soups": "Family Fiesta",
        "SOLO FIESTA: Chicken Inasal Paa & 1 pc Pork BBQ (with drink)": "Must Try",
        "Pork Sisig Rice Bowl Solo": "Sisig",
        "Pork Sisig Rice Bowl with Drink": "Sisig",
        "Soy Garlic Chicken Rice Bowl with Drink": "Sulit Bowls",
        "Soy Garlic Chicken Rice Bowl Solo": "Sulit Bowls",
        "Chicken Oil Sachet": "Inumin Atbp",
        "Paa Large - PM1": "Chicken Inasal",
        "Spicy Paa Large - PM1": "Chicken Inasal",
        "Spicy Paa Large - PM1 (with drink)": "Chicken Inasal",
        "Spicy Paa Large - PM1": "Chicken Inasal",
        "Spicy Paa Large - PM1": "Chicken Inasal",
        "Spicy Paa Large - PM1": "Chicken Inasal",
        "Spicy Paa Large - PM1": "Chicken Inasal",
    }
    known_names = {norm(name) for _, name, _ in items}
    for source_category in ("Must Try!", ""):
        for name, price in extracted.get(source_category, {}).items():
            if norm(name) in known_names:
                continue
            category = special_category.get(name)
            if category:
                name = name.replace("BUDDY FIESTA:", "").replace("SOLO FIESTA:", "").strip()
                items.append((category, name, price))
                known_names.add(norm(name))

    replacements = {"Chicken Oiil": "Chicken Oil Sachet"}
    items = [(category, replacements.get(name, name), price) for category, name, price in items]

    # A few names are printed in the PDF with punctuation/case variation.
    # These match existing packaged assets by normalized food name.
    existing = []
    for row in CATALOG.read_text(encoding="utf-8").splitlines():
        fields = row.split("\t")
        if len(fields) == 6:
            existing.append(fields)
    old_mang = [r for r in existing if r[0] == "Mang Inasal"]
    available = {}
    for asset in IMAGE_ROOT.rglob("*"):
        if asset.is_file() and asset.suffix.lower() in {".jpg", ".jpeg", ".png", ".avif"}:
            key = norm(asset.stem)
            value = "/" + asset.relative_to("src/main/resources").as_posix()
            # Swing ImageIO does not decode AVIF by default; prefer standard
            # raster variants when the same food photo is available.
            if key not in available or asset.suffix.lower() in {".jpg", ".jpeg", ".png"} and Path(available[key]).suffix.lower() == ".avif":
                available[key] = value
    photo_aliases = {
        "Paa Large - PM1": "Paa Large - PM1 (with drink)",
        "Spicy Paa Large - PM1": "Spicy Paa Large - PM1 (with drink)",
        "4 pcs Spicy Paa": "Spicy Paa Large - PM1",
        "2 pcs Spicy Paa & 2 pcs Spicy Pecho": "2 pcs Spicy Paa & 2 pcs Spicy Pecho",
        "Salo-Sarap Ihaw Duo (Spicy)": "Salo-Sarap Ihaw Duo",
        "2 pcs Pecho Spicy": "2 pcs Spicy Pecho",
        "Paa Large Family Size + Palabok Family Size": "Pecho Large Family Size + Palabok Family Size",
        "BUDDY FIESTA: Chicken Inasal Paa & Pork BBQ": "Chicken Inasal Paa & Pork BBQ",
        "Chicken Inasal Pecho & Pork BBQ": "Chicken Inasal Paa & Pork BBQ",
        "2pcs Spicy Pork BBQ w/ Drinks": "2pcs Spicy Pork BBQ w Drinks",
        "Chicken Oil Sachet": "Chicken Oil",
        "Palabok with Crema de Leche Small (with drink)": "Palabok with Crema De leche (with small drink)",
    }

    updated_rows = []
    used = set()
    for category, name, price in items:
        key = (category, norm(name))
        if key in used:
            continue
        used.add(key)
        image = available.get(norm(name))
        if image is None and name in photo_aliases:
            image = available.get(norm(photo_aliases[name]))
        if image is None:
            # Try the original names, which may carry standard spelling variants.
            candidates = [r for r in old_mang if norm(r[2]) == norm(name)]
            image = candidates[0][5] if candidates else None
        if image is None:
            raise ValueError(f"No existing food photo matches {name!r} ({category})")
        description = f"{name} from Mang Inasal's {category} menu."
        updated_rows.append("\t".join(["Mang Inasal", category, name, description, str(price), image]))

    other_rows = ["\t".join(row) for row in existing if row[0] != "Mang Inasal"]
    CATALOG.write_text("\n".join(other_rows + updated_rows) + "\n", encoding="utf-8")
    print(f"Updated Mang Inasal entries: {len(updated_rows)}")
    print(f"PDF categories extracted: {', '.join(extracted)}")


if __name__ == "__main__":
    main()
