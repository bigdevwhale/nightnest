"""Cuts the Codex sheets in art/sheets into the app's pictures (res/drawable-nodpi).

    python tools/cut.py            # everything
    python tools/cut.py sicklet    # only these sheets

Creatures (3x2): pet_<species>_<0..5> – hatchling, young, grown, asleep, morning stretch, traveller (great ones: floating).
Eggs (4x3): egg_<kind>; egg_plain is the honey egg washed to cream. Decor, ritual (4x3): decor_<i>, ritual_<i>. Islands (2 sheets 4x2): isle_<0..15>.
Postcards (4x3 with magenta gutters): postcard_<i>. Icons: ic_<name>. Backgrounds: nest_<season>, bg_*.
The magenta background is flood-filled from the edges, plus enclosed pure-magenta holes; each frame is cropped to its picture.
The icon goes to the mipmaps by tools/icon.py.
"""
import sys
from pathlib import Path

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from species import SPECIES  # noqa: E402

SHEETS = ROOT / "art" / "sheets"
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
MAX = 360
MAX4 = 300  # the newer four-frame species: a little smaller, to keep the app light


def dist(arr):
    """How far each pixel is from pure magenta (0 = exactly #FF00FF)."""
    r, g, b = arr[..., 0].astype(float), arr[..., 1].astype(float), arr[..., 2].astype(float)
    return np.sqrt((255 - r) ** 2 + g ** 2 + (255 - b) ** 2)


def key(im, flood=True):
    arr = np.array(im.convert("RGBA"))
    d = dist(arr)
    near = d < 100          # could be background (tighter than Inkling's: lavender and pink fur sit near magenta)
    if flood:
        lab, _ = ndimage.label(near)
        edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
        bg = np.isin(lab, list(edge))
        # background shut inside a shape (between an arm and a bag): pure magenta patches of some size
        lab2, n2 = ndimage.label(d < 32)
        if n2:
            sizes = ndimage.sum(np.ones_like(lab2), lab2, range(n2 + 1))
            holes = np.isin(lab2, [k for k in range(1, n2 + 1) if sizes[k] >= 25])
            bg = bg | ndimage.binary_dilation(holes, iterations=2) & near
    else:
        bg = d < 110
    alpha = arr[..., 3].astype(float)
    alpha[bg & (d < 65)] = 0
    fringe = bg & (d >= 65)
    # pull the pink out of the fringe and fade it
    k = np.clip((100 - d) / 35, 0, 1)
    for c in (0, 2):
        ch = arr[..., c].astype(float)
        arr[..., c] = np.where(fringe, ch - (ch - arr[..., 1]) * k, ch).astype(np.uint8)
    alpha = np.where(fringe, alpha * (1 - k), alpha)
    # pixels next to the cut-out that still look pink lose their tint too
    grown = ndimage.binary_dilation(alpha == 0, iterations=1) & (alpha > 0) & (d < 120)
    for c in (0, 2):
        ch = arr[..., c].astype(float)
        arr[..., c] = np.where(grown, np.minimum(ch, arr[..., 1] + 40), ch).astype(np.uint8)
    # watercolour edges keep a pink cast: within a few pixels of the cut, pull magenta-ish pixels to grey and fade them
    arr[..., 3] = alpha.astype(np.uint8)
    r, g, b = (arr[..., i].astype(float) for i in range(3))
    m = np.minimum(r, b) - g
    band = ndimage.binary_dilation(arr[..., 3] < 20, iterations=6) & (arr[..., 3] > 0)
    # near the cut any pink cast goes; inside a figure only strong magenta (lilac fur and rosy cheeks stay)
    pink = (band & (m > 18)) | ((arr[..., 3] > 0) & (m > 48))
    k = np.clip((m - 18) / 70, 0, 1)
    for c, ch in ((0, r), (2, b)):
        arr[..., c] = np.where(pink, ch - (ch - g) * np.maximum(k, 0.6), ch).astype(np.uint8)
    a = arr[..., 3].astype(float)
    arr[..., 3] = np.where(pink, a * (1 - 0.85 * k), a).astype(np.uint8)
    # bits of pure background shut inside a figure (a lens, a gap under an arm)
    left = (r > 190) & (b > 190) & (g < 100)
    arr[..., 3] = np.where(left, 0, arr[..., 3]).astype(np.uint8)
    return Image.fromarray(arr)


def border_clean(cell):
    """Drops bits of the neighbouring cells: anything opaque that touches the cell's edge."""
    import numpy as np
    from scipy import ndimage
    arr = np.array(cell)
    lab, n = ndimage.label(arr[:, :, 3] > 30)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    sizes = ndimage.sum(np.ones_like(lab), lab, range(n + 1))
    big = max(range(1, n + 1), key=lambda k: sizes[k]) if n else 0
    for k in edge:
        if k != big:
            arr[lab == k, 3] = 0
    return Image.fromarray(arr)


def frames(sheet, cols, rows):
    im = key(Image.open(sheet))
    w, h = im.size
    cw, ch = w / cols, h / rows
    out = []
    for j in range(rows):
        for i in range(cols):
            cell = border_clean(im.crop((int(i * cw), int(j * ch), int((i + 1) * cw), int((j + 1) * ch))))
            box = cell.getchannel("A").point(lambda v: 255 if v > 30 else 0).getbbox()
            cell = cell.crop(box) if box else cell
            s = MAX / max(cell.size)
            if s < 1:
                cell = cell.resize((max(1, round(cell.width * s)), max(1, round(cell.height * s))), Image.LANCZOS)
            out.append(cell)
    return out


def save(im, name, q=90):
    im.save(OUT / f"{name}.webp", "WEBP", quality=q, method=6)


def grid(name, cols, rows, prefix, size, want):
    f = SHEETS / f"{name}.png"
    if not f.exists() or (want and name not in want):
        return
    for n, fr in enumerate(frames(f, cols, rows)):
        fr.thumbnail((size, size), Image.LANCZOS)
        save(fr, f"{prefix}{n}")
    print(name)


EGG_KINDS = ["lune", "down", "glim", "mist", "night", "nap", "knit", "wander", "great", "festival", "kin", "shell"]
BGS = ["nest_spring", "nest_summer", "nest_autumn", "nest_winter", "bg_morning", "bg_sky", "bg_stars", "bg_map", "bg_book"]


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    want = set(sys.argv[1:])
    for p in SPECIES:
        f = SHEETS / f"{p}.png"
        if want and p not in want:
            continue
        if not f.exists():
            print("missing", p)
            continue
        if SPECIES[p].get("four"):
            # hatchling, grown, asleep, traveller → the same numbers as the six-frame sheets
            for n, fr in zip((0, 2, 3, 5), frames(f, 2, 2)):
                fr.thumbnail((MAX4, MAX4), Image.LANCZOS)
                save(fr, f"pet_{p}_{n}")
        else:
            for n, fr in enumerate(frames(f, 3, 2)):
                save(fr, f"pet_{p}_{n}")
        print("pet", p)
    f = SHEETS / "eggs.png"
    if f.exists() and (not want or "eggs" in want):
        for kind, fr in zip(EGG_KINDS, frames(f, 4, 3)):
            fr.thumbnail((300, 300), Image.LANCZOS)
            save(fr, f"egg_{kind}")
        # the plain everyday egg: the speckled honey one, washed to cream
        down = Image.open(OUT / "egg_down.webp").convert("RGBA")
        lum = np.array(down.convert("L")).astype(float) / 255
        a = np.array(down)
        lo, hi = np.array([150, 128, 104]), np.array([250, 240, 222])
        t = np.clip((lum - 0.35) / 0.55, 0, 1)[..., None]
        a[..., :3] = (lo + (hi - lo) * t).astype(np.uint8)
        save(Image.fromarray(a), "egg_plain")
        print("eggs")
    f = SHEETS / "clear_extras.png"
    if f.exists() and (not want or "clear_extras" in want):
        egg, key = frames(f, 2, 1)
        egg.thumbnail((300, 300), Image.LANCZOS); save(egg, "egg_clear")
        key.thumbnail((200, 200), Image.LANCZOS); save(key, "ritual_12")
        print("clear_extras")
    grid("decor", 4, 3, "decor_", 240, want)
    grid("ritual", 4, 3, "ritual_", 200, want)
    for sheet, start in (("tiles1", 0), ("tiles2", 8)):
        f = SHEETS / f"{sheet}.png"
        if f.exists() and (not want or sheet in want):
            for n, fr in enumerate(frames(f, 4, 2)):
                fr.thumbnail((300, 300), Image.LANCZOS)
                save(fr, f"isle_{start + n}")
            print(sheet)
    f = SHEETS / "isle_empty.png"
    if f.exists() and (not want or "isle_empty" in want):
        fr = frames(f, 1, 1)[0]; fr.thumbnail((300, 300), Image.LANCZOS); save(fr, "isle_empty")
        print("isle_empty")
    f = SHEETS / "postcards.png"
    if f.exists() and (not want or "postcards" in want):
        for n, fr in enumerate(frames(f, 4, 3)):
            fr = fr.convert("RGB")
            fr.thumbnail((480, 480), Image.LANCZOS)
            save(fr, f"postcard_{n}", 85)
        print("postcards")
    for v in (1, 2):
        for h, half in enumerate("ab"):
            sheet = f"postcards_{v}{half}"
            f = SHEETS / f"{sheet}.png"
            if f.exists() and (not want or sheet in want):
                for n, fr in enumerate(frames(f, 3, 2)):
                    fr = fr.convert("RGB")
                    fr.thumbnail((480, 480), Image.LANCZOS)
                    save(fr, f"postcard_{h * 6 + n}_{v}", 85)
                print(sheet)
    from gen_art import ICONS1, ICONS2
    for sheet, names, rows in (("icons1", ICONS1, 4), ("icons2", ICONS2, 3)):
        f = SHEETS / f"{sheet}.png"
        if f.exists() and (not want or sheet in want):
            for (name, _), fr in zip(names, frames(f, 4, rows)):
                fr.thumbnail((160, 160), Image.LANCZOS)
                save(fr, f"ic_{name}")
            print(sheet)
    for bg in BGS:
        f = SHEETS / f"{bg}.png"
        if f.exists() and (not want or bg in want):
            g = Image.open(f).convert("RGB")
            if g.width > 1080:
                g = g.resize((1080, round(1080 * g.height / g.width)), Image.LANCZOS)
            save(g, bg, 80)
            print(bg)


if __name__ == "__main__":
    main()
