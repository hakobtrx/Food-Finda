from __future__ import annotations
from pathlib import Path

def main() -> int:
    try:
        from PIL import Image
        import pillow_avif  # noqa: F401
    except Exception as exc:
        print('Missing dependency:', exc)
        print('Install with: py -3.13 -m pip install pillow pillow-avif-plugin')
        return 2
    root = Path('src/main/resources/images/food/mang-inasal')
    converted = skipped = 0
    for p in sorted(root.rglob('*.avif')):
        out = p.with_suffix('.jpg')
        if out.exists() and out.stat().st_size > 0:
            skipped += 1
            continue
        with Image.open(p) as im:
            im.convert('RGB').save(out, format='JPEG', quality=92, optimize=True)
        converted += 1
        print('converted', p.relative_to(root))
    print(f'summary converted={converted} skipped={skipped}')
    return 0

if __name__ == '__main__':
    raise SystemExit(main())
