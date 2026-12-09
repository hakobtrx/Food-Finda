from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CATALOG = ROOT / 'src/main/resources/data/menu-catalog.tsv'
RES = ROOT / 'src/main/resources'

ALLOWED_RESTAURANTS = {'Jollibee', "McDonald's", 'Mang Inasal'}
DRINK_CATEGORIES = {'Drinks & Desserts', 'McCafe Drinks'}
MOJIBAKE = ('\u00e2', '\u00c3', '\u00f0', '\u00c2', '\ufffd')


def main() -> int:
    rows = []
    errors = []
    for i, raw in enumerate(CATALOG.read_text(encoding='utf-8').splitlines(), 1):
        if not raw.strip():
            continue
        fields = raw.split('\t')
        if len(fields) != 6:
            errors.append(f'line {i}: expected 6 tab-separated fields, got {len(fields)}')
            continue
        restaurant, category, name, desc, price, image = fields
        rows.append((i, restaurant, category, name, desc, price, image))
        if not all(field.strip() for field in fields):
            errors.append(f'line {i}: empty field')
        if any(ch in (name + desc + category) for ch in MOJIBAKE):
            errors.append(f'line {i}: mojibake/stray chars in text: {name}')
        if re.search(r'\(\d+\)\s*$', name):
            errors.append(f'line {i}: duplicate suffix in name: {name}')
        if re.search(r'\bitem\s+\d+\b', name, re.I) or re.fullmatch(r'[0-9a-f]{8,}.*', name.strip(), re.I):
            errors.append(f'line {i}: placeholder/hashed name: {name}')
        if name != name.strip() or '  ' in name:
            errors.append(f'line {i}: untidy whitespace in name: {name!r}')
        if not price.strip().isdigit() or int(price) <= 0:
            errors.append(f'line {i}: price must be positive integer PHP: {price}')
        if not image.startswith('/images/'):
            errors.append(f'line {i}: image must be classpath /images/... path: {image}')
        if image.lower().endswith('.avif'):
            errors.append(f'line {i}: AVIF not supported by Swing ImageIO: {image}')
        img_path = RES / image.lstrip('/').replace('/', '\\')
        if not img_path.exists():
            errors.append(f'line {i}: missing image: {image}')

        # Meal contents must be declared consistently: a menu entry that
        # mentions fries or a drink in its description must say so in its name,
        # and a "with Fries & Drink" item must describe both components.
        lower_name = name.lower()
        lower_desc = desc.lower()
        if category not in DRINK_CATEGORIES:
            if 'fries' in lower_desc and 'fries' not in lower_name:
                errors.append(f'line {i}: description mentions fries but name does not: {name}')
            if 'drink' in lower_desc and 'drink' not in lower_name and 'mcfloat' not in lower_name:
                errors.append(f'line {i}: description mentions a drink but name does not: {name}')
            if 'fries' in lower_name and 'drink' in lower_name:
                if 'fries' not in lower_desc or 'drink' not in lower_desc:
                    errors.append(f'line {i}: name promises fries and drink but description omits them: {name}')

    seen = {}
    for i, restaurant, category, name, *_ in rows:
        key = (restaurant.lower(), category.lower(), name.lower())
        if key in seen:
            errors.append(f'line {i}: duplicate item key also at line {seen[key]}: {restaurant} | {category} | {name}')
        else:
            seen[key] = i

    for i, restaurant, *_rest in rows:
        if restaurant not in ALLOWED_RESTAURANTS:
            errors.append(f'line {i}: unexpected restaurant {restaurant}')

    print(f'rows={len(rows)} errors={len(errors)}')
    for error in errors:
        print('ERROR:', error)
    return 1 if errors else 0


if __name__ == '__main__':
    raise SystemExit(main())
