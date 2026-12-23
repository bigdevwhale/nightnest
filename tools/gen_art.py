"""Draws the Nightnest's art with the Codex CLI image tool.

Codex saves images into ~/.codex/generated_images/<session>/; the image of the session named in
the run's output is copied to art/sheets/<id>.png. Already present sheets are skipped. Jobs run 4 at a time.
tools/cut.py then cuts the sheets into the app's drawables.

    python tools/gen_art.py               # everything missing
    python tools/gen_art.py dormouse eggs # only these
"""
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from species import SPECIES  # noqa: E402

OUT = ROOT / "art" / "sheets"
GEN = Path.home() / ".codex" / "generated_images"

HEAD = "Use your image generation tool to create ONE image. Do nothing else (no file copying, no code).\n\n"

PALETTE = ("Muted night palette: slate blue, dusty indigo, soft teal, sage, warm amber, honey, rust, cream and warm grey; "
           "faded and gentle like an old printed bedtime book, never neon, never candy-bright, not glossy, not 3D.")

STYLE = (
    "Style: a gentle hand-painted bedtime picture-book illustration in gouache and soft coloured pencil, like a fine classic children's book about sleep. "
    "Soft round shapes, kind and calm, a little sleepy. " + PALETTE + " "
    "The creature is cute but believable, with small dark gentle eyes with one tiny highlight, painted by a skilled human illustrator, not a mascot and not a generated picture. "
    "IMPORTANT for cutting out: every figure has a clean continuous dark outline and all paint stays strictly inside it; "
    "no glow or halo outside the outline, no paint splashes, no ground shadow, no grass, no texture on the background."
)

GRID = (
    "Layout: 3 columns x 2 rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. "
    "One figure per cell, centred, about 75% of the cell, with clear margin; nothing touches the cell borders. "
    "No text, no letters, no numbers, no grid lines, no frames, nothing else in the picture."
)

FRAMES = """1) hatchling: a tiny newborn, very round and soft, sitting, blinking sleepily
2) young: a little bigger, sitting up, curious
3) grown: sitting calmly and contentedly, three-quarter view
4) asleep: curled up fast asleep, eyes closed, peaceful
5) morning: stretching happily, as if it just woke up after a very good sleep
6) traveller: walking along, carrying a tiny paper lantern on a short stick, setting off on a journey"""

GREAT_FRAMES = """1) hatchling: a tiny newborn, very round and soft, blinking sleepily
2) young: a little bigger, curious
3) grown: calm and majestic, three-quarter view
4) asleep: curled up fast asleep, eyes closed, peaceful
5) morning: stretching happily, as if it just woke up after a very good sleep
6) floating: drifting peacefully, as if through the night sky"""


GRID4 = GRID.replace("3 columns x 2 rows", "2 columns x 2 rows")

FRAMES4 = """1) hatchling: a tiny newborn, very round and soft, sitting, blinking sleepily
2) grown: sitting calmly and contentedly, three-quarter view
3) asleep: curled up fast asleep, eyes closed, peaceful
4) traveller: walking along, carrying a tiny paper lantern on a short stick, setting off on a journey"""


def creature(k, s):
    if s.get("four"):
        return HEAD + f"""Image: a character sheet of a little creature for a cosy sleep app where creatures hatch from eggs after the owner's nights: {s['desc']}.
{STYLE}
{GRID4}
Cells, left to right, top to bottom:
{FRAMES4}
The SAME character with the same colours and markings in every cell (only its size grows from cell 1 to cell 2), facing three-quarters right.
Correct anatomy: {s['anatomy']} Objects (the lantern) have no faces."""
    great = s.get("great")
    who = "a legendary creature that hatches once a year" if great else "a little creature"
    return HEAD + f"""Image: a character sheet of {who} for a cosy sleep app where creatures hatch from eggs after the owner's nights: {s['desc']}.
{STYLE}
{GRID}
Cells, left to right, top to bottom:
{GREAT_FRAMES if great else FRAMES}
The SAME character with the same colours and markings in every cell (only its size grows from cell 1 to cell 3), facing three-quarters right.
Correct anatomy: {s['anatomy']} Objects (the lantern) have no faces."""


OBJ = (
    "Style: a gentle hand-painted bedtime picture-book illustration in gouache and soft coloured pencil. " + PALETTE + " "
    "Clean continuous dark outline around each object, paint strictly inside it; no glow outside the outline, no shadow, no ground."
)


def sheet(title, items, cols, rows, extra=""):
    listed = "\n".join(f"{i + 1}) {t}" for i, t in enumerate(items))
    return HEAD + f"""Image: {title}
{OBJ}
These are plain objects: NO faces, NO eyes, NO mouths, nothing alive about them. {extra}
Layout: {cols} columns x {rows} rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. One object per cell, centred, about 70% of the cell, with clear margin; no text, no letters, no numbers, no grid lines.
Objects in order (left to right, top to bottom):
{listed}"""


EGGS = [
    "an egg of pale moon-green with faint soft wing-like patterns",                 # moths
    "an egg of warm honey-brown, soft and speckled like a sleepy dormouse",        # sleepy
    "an egg of warm amber with a faint glowing band like lamplight",               # lamp
    "an egg of pale misty blue, slightly translucent with soft wavy lines",        # mist
    "an egg of deep indigo with tiny pale star speckles",                          # night
    "an egg of soft sage green with a gentle leaf pattern",                        # nap
    "an egg of soft cream wrapped in a tiny knitted woollen scarf",                # comfort
    "a travel-worn egg in sandy grey with brown speckles and a tiny tied string",  # wander
    "a large pearly egg glowing faintly silver-white, like the moon",              # great
    "an egg of pale gold with a thin red festive ribbon tied around it",           # festival
    "an egg marbled in two soft colours, rose and blue",                           # kin
    "two halves of a broken empty eggshell, cream, lying side by side",            # shell
]

DECOR = [
    "a short string of three small warm paper lanterns",
    "a small wind chime of brass tubes and a wooden disc",
    "a small round teapot and a cup on a little tray",
    "a small folded patchwork quilt in muted blues and ochres",
    "a tiny striped cloth hammock between two twigs",
    "a little lamp made of a glowing mushroom",
    "a glass jar with a few tiny glowing fireflies inside and a cloth lid",
    "a small wooden music box with the lid open",
    "a stack of three soft pillows",
    "a stack of two old books with a lit candle on top",
    "a small brass telescope on a wooden tripod",
    "a small bell hanging from a curved twig",
]

TILES1 = [
    "a little bay with calm water and a tiny wooden rowing boat",
    "a big soft cloud with a small kite flying above it",
    "a small cosy cottage with a lit window",
    "a small old schoolhouse with a bell tower",
    "a few dark fir trees and ferns",
    "a cluster of small town rooftops and chimneys",
    "two small snowy mountain peaks",
    "a tiny railway with a small steam locomotive",
    "a long table with lanterns hanging above it",
    "a small red barn with a wooden fence",
    "a dark tangled thicket with a crooked bare tree",
    "a small hedge maze seen from above",
    "a picnic blanket with a pie and a basket",
    "a snowy fir tree and a small wooden sled",
    "a bench under a blossoming tree",
    "an old tree with a rope swing",
]


def tiles(items):
    listed = "\n".join(f"{i + 1}) {t}" for i, t in enumerate(items))
    return HEAD + f"""Image: a sheet of eight small floating dream islands for a cosy sleep app: each is a small chunk of earth with grass on top and soft roots and stones hanging below it, floating in the air, with ONE small scene on top.
{OBJ}
No people, no animals, NO faces anywhere.
Layout: 4 columns x 2 rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. One island per cell, centred, about 75% of the cell width, with clear margin; no text, no letters, no grid lines.
Islands in order (left to right, top to bottom):
{listed}"""


POSTCARDS = [
    "a misty marsh at night with reeds, still water and a few fireflies",
    "a slow wide river under the moon with willows on the banks",
    "a deep old forest at night with huge mossy trunks and a soft light between them",
    "a lavender field under a deep blue evening sky",
    "terraced tea hills in the soft blue hour",
    "a lighthouse on a rocky cape at night, its beam across a calm sea",
    "a snowy tundra under soft green northern lights",
    "sand dunes under a full moon",
    "mountain peaks above a sea of clouds at dawn",
    "a calm sea with the dark backs of whales and a crescent moon",
    "a frozen sea with ice floes under a pale night sky",
    "a waterfall falling from a cliff under a sky full of stars",
]


# two more views of every place (#27), in the order of POSTCARDS: postcard_<place>_1 and postcard_<place>_2
POSTCARDS_1 = [
    "a misty marsh at early dawn: a narrow old plank walkway leading away through the reeds, pale fog over still water",
    "a slow river at dusk seen from its bank: a small empty wooden rowing boat moored among water lilies, low hills behind",
    "a clearing in a deep old forest at night: a fallen mossy log with small pale mushrooms, a shaft of moonlight on ferns",
    "an old stone well at the edge of a lavender field in the evening, a low dry-stone wall, one round tree",
    "a tea house porch on a hill at night with one lit paper lantern, tea terraces below in the mist",
    "a lighthouse seen from far away across a shingle beach at dusk, an upturned old boat in the foreground",
    "a tiny wooden hut with one warm window in a snowy tundra at night, soft green northern lights low above it",
    "a small oasis among sand dunes at night: three palms by a still pool that reflects the moon",
    "a narrow stone path winding up to a mountain pass above the clouds in blue evening light, a small cairn beside it",
    "a calm night sea seen from a pebble beach, one whale's tail raised from the water far away, stars above",
    "a frozen sea seen from the shore: a great blue ice arch, soft pink dusk light on the snow",
    "a view from behind a waterfall at night: a thin curtain of water, a mossy cave edge, stars beyond",
]
POSTCARDS_2 = [
    "a misty marsh under a thin crescent moon: a lone crooked willow on a small islet and its reflection in still water",
    "a small arched stone bridge over a slow river at night, light fog on the water, tall grass on the banks",
    "an old forest in light rain at dusk: a small stream over round mossy stones between tall trunks",
    "a lavender field at dawn with low mist, a dirt path between the rows, a few beehives painted white far away",
    "tea hills in the rain at dusk, a winding wet path with stone steps, soft clouds between the hills",
    "a lighthouse on a cape on a snowy winter night, its lamp glowing, snow on the rocks, dark calm sea",
    "a frozen lake in a tundra under a clear starry sky, dwarf birches with frost in the foreground",
    "sand dunes just before sunrise, long soft shadows, a line of old wooden poles half buried in sand",
    "a quiet mountain lake high among snowy peaks at night, the moon reflected in it",
    "a whale's dark back and its soft spout far out on a sea at dawn, pale gold horizon, calm water",
    "a small wooden pier with a lantern on a frozen sea at night, ice floes and gentle snowfall",
    "a wide still pool at the foot of a distant waterfall at night, a few falling stars above and their reflections",
]


def postcards_more(items):
    listed = "\n".join(f"{i + 1}) {t}" for i, t in enumerate(items))
    return HEAD + f"""Image: a sheet of six square landscape paintings, like a set of old travel postcards from a land of dreams.
Style: gentle hand-painted gouache landscapes from a classic bedtime picture book. {PALETTE} Calm, quiet, believable light, one clear subject each, not every surface decorated, no swirls, no sparkles.
No people, no animals except where named (whales), NO faces on anything, no text, no letters, no frames, no borders drawn on the paintings.
Layout: a landscape picture with 3 columns x 2 rows of equal square paintings that fill their cells edge to edge, separated by thin straight gutters of flat pure magenta (#FF00FF); also a thin magenta margin around the whole sheet.
Paintings in order (left to right, top to bottom):
{listed}"""


def postcards():
    listed = "\n".join(f"{i + 1}) {t}" for i, t in enumerate(POSTCARDS))
    return HEAD + f"""Image: a sheet of twelve small square landscape paintings, like a set of old travel postcards from a land of dreams.
Style: gentle hand-painted gouache landscapes from a classic bedtime picture book. {PALETTE} Calm, quiet, believable light, one clear subject each, not every surface decorated, no swirls, no sparkles.
No people, no animals except where named (whales), no text, no letters, no frames, no borders drawn on the paintings.
Layout: 4 columns x 3 rows of equal square paintings that fill their cells edge to edge, separated by thin straight gutters of flat pure magenta (#FF00FF); also a thin magenta margin around the whole sheet.
Paintings in order (left to right, top to bottom):
{listed}"""


RITUAL = [
    ("tea", "a cup of herbal tea with a little steam"),
    ("stretch", "a rolled-up exercise mat"),
    ("shower", "a shower head with a few falling drops"),
    ("read", "an open book"),
    ("phone", "a smartphone lying face down on a small wooden shelf"),
    ("breathe", "a dandelion clock with a few seeds blowing away"),
    ("journal", "a small notebook with a pencil"),
    ("lavender", "a sprig of lavender"),
    ("window", "an open window with a light curtain"),
    ("socks", "a pair of warm knitted socks"),
    ("lamp", "a small bedside lamp, switched off"),
    ("mask", "a soft sleep mask"),
]

ICONS1 = [
    ("help", "a small round wooden sign with a big question mark burnt into it (the only mark in the whole picture)"),
    ("book", "a thick old book with a crescent moon on its cover"),
    ("isles", "a tiny floating island with a little tree"),
    ("map", "a folded old map"),
    ("sky", "three small golden stars joined by thin lines like a constellation"),
    ("calendar", "a small paper calendar page with a crescent moon printed on it"),
    ("gear", "a small brass cog wheel"),
    ("moon", "a crescent moon"),
    ("sun", "a half sun rising over a line of hills"),
    ("nap", "a small soft pillow"),
    ("sound", "a small seashell"),
    ("travel", "a tiny paper lantern on a short stick"),
    ("kin", "a small woven twig nest"),
    ("star", "a single golden five-pointed star"),
    ("egg", "a single cream egg"),
    ("share", "a folded paper letter with a red wax seal"),
]

ICONS2 = [
    ("import", "a wicker basket full of rolled letters"),
    ("export", "a leather satchel with a buckle"),
    ("globe", "a small old desk globe on a wooden stand"),
    ("bug", "a small brown beetle seen from above"),
    ("idea", "a small lit lantern"),
    ("chat", "a grey pigeon carrying a tiny letter"),
    ("heart", "a small leather coin pouch tied with string"),
    ("bell", "a small brass hand bell"),
    ("mic", "an old-fashioned round microphone"),
    ("pen", "a goose quill pen"),
    ("trash", "a snuffed-out candle with a thin curl of smoke"),
    ("home", "a small round wooden door in a mossy hill"),
]


def icons(items, cols, rows):
    listed = "\n".join(f"{i + 1}) {t}" for i, (_, t) in enumerate(items))
    return HEAD + f"""Image: a sheet of small interface icons for a cosy night-time sleep app, painted like tiny spot illustrations in an old bedtime storybook.
Style: bold, simple, instantly readable at a very small size (32 pixels): ONE object per icon, big clear silhouette, strong dark outline, flat soft gouache fill in a muted palette (honey, amber, cream, slate blue, sage, rust, warm brown), very little inner detail, no background, no shadow, no ground.
These are objects: NO faces and NO eyes on any object (the beetle and the pigeon are ordinary animals). No text, no letters, no numbers anywhere except the single question mark on the first sign.
Layout: {cols} columns x {rows} rows of equal square cells on ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background. One icon per cell, centred, about 70% of the cell, with clear margin; no grid lines.
Icons in order (left to right, top to bottom):
{listed}"""


SCENE = (
    "Style: a gentle hand-painted bedtime picture-book illustration in gouache, calm and quiet, painted by a skilled human illustrator, not a generated picture. "
    + PALETTE + " Believable soft night light. Nothing random added for decoration: no swirls, no sparkles, no sun rays, not every surface decorated."
)

SEASON = {
    "spring": "a spring night: fresh pale green grass, a few white blossoms on the tree",
    "summer": "a warm summer night: deep green leaves, tall grass, a few fireflies far away",
    "autumn": "an autumn night: ochre and rust leaves on the tree and on the grass",
    "winter": "a winter night: soft snow on the ground and on the branches, the tree bare",
}


def nest(season):
    return HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge (no frame, no border).
Scene: {SEASON[season]} on a gentle hill. A big old tree stands a little to the left of the centre; its thick trunk rises from the bottom and its crown spreads over the upper part of the picture. In a wide fork of the tree, in the very CENTRE of the picture (at about 50% of the height), sits a large round cosy nest woven of twigs and lined with moss and wool; the nest is EMPTY. Two or three small warm paper lanterns hang from the branches. The lower part of the picture (from 70% to 100% of the height) is a calm soft hillside meadow with gentle tone and a few tufts of grass, open and fairly flat, so small creatures can be placed on it later. The upper right part of the sky is calm and open, deep blue with a few faint stars and NO moon (a moon will be drawn later).
{SCENE}
No animals, no creatures, no people, no houses, no text, no letters, no signature."""


BGS = {
    "bg_morning": HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge.
Scene: early dawn over a gentle hill with a big old tree on the left edge; the sky turns from soft grey-blue at the top to pale gold and apricot near the horizon; mist lies in the valley. The CENTRE of the picture is calm open sky and soft mist with almost no detail – a hatching egg will be drawn over it. The bottom 20% is a calm dewy meadow.
{SCENE}
No animals, no creatures, no people, no sun disc, no text.""",
    "bg_sky": HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge.
Scene: a calm deep night sky above a soft sea of clouds, seen from high above the clouds; a few faint stars; the clouds lie in the lower third, soft and pale blue-grey in the moonlight. The whole picture is calm and low in contrast, mostly empty – small floating islands will be drawn over it.
{SCENE}
No moon, no islands, no animals, no text.""",
    "bg_stars": HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge.
Scene: a deep velvet night sky over the dark silhouette of a gentle hill at the very bottom with one big old tree; a faint milky way; the sky is mostly calm and empty, deep indigo, with only a few faint stars – constellations will be drawn over it.
{SCENE}
No moon, no animals, no text.""",
    "bg_map": HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge.
Scene: an old hand-painted map of a land of dreams at night, seen from straight above, like a page of a storybook atlas painted in gouache on dark blue paper: a winding river through the middle, a forest, a misty marsh, lavender fields, tea hills, snowy mountains at the top, a frozen sea at the top right, a calm sea with a lighthouse cape on the right, sand dunes at the bottom right, a tundra at the top left, a waterfall cliff on the left. In the centre at the bottom a small old tree on a hill (home).
Muted night colours, calm. NO text, NO letters, NO labels, NO compass rose, no paths drawn, no frame.""",
    "bg_book": HEAD + f"""Image: a background for a calm mobile app screen, portrait 9:16, filling the whole image edge to edge.
Scene: ONE single large page of warm cream paper, seen from straight above, filling almost the whole picture, with a faint deckled edge and gentle old-paper tone; NO fold, NO second page, NO spine; a thin strip of dark blue cloth binding shows only at the very edges; soft warm lamplight from the top left. The page is EMPTY – no text, no pictures, no lines, no letters.
{SCENE}""",
    "icon": HEAD + """Image: an app icon, square 1:1, the picture fills the whole square edge to edge (no border, no rounded corners, no text, no letters).
Subject: a small invented creature fast asleep in a small round woven twig nest: a flat, round, very fluffy cream creature like a tiny feather mattress, with quilted dimples in its fur, two soft feather tufts on top, eyes closed, tiny paws tucked in (not a mouse, not any real animal), in a gentle hand-painted bedtime picture-book style (gouache, soft muted colours); the nest is centred and fits inside the middle 60% of the square, big clear shapes that read at small size.
Background: a flat deep slate-indigo background with a very soft warm amber glow behind the nest.
Correct anatomy: two closed eyes, two feather tufts, no ears, no tail. No sparkles, no stars, no rays, nothing else in the picture.""",
}

JOBS = {k: creature(k, s) for k, s in SPECIES.items()}
JOBS["eggs"] = sheet("a sheet of twelve eggs for a cosy sleep app where creatures hatch after good nights. All eggs the same size and the same upright egg shape except where said.", EGGS, 4, 3)
# lucid dreams: the clearlings' egg and the evening intention (ritual_12)
JOBS["clear_extras"] = sheet("two small things for a cosy sleep app, painted like the other eggs and ritual pictures.", [
    "an upright egg with a clear pale-lilac glassy shell, softly glowing, a faint silver crescent moon visible inside it",
    "a small silver key lying on a soft pale-blue pillow",
], 2, 1)
JOBS["decor"] = sheet("a sheet of twelve small cosy things to decorate a nest in a tree at night, for a sleep app.", DECOR, 4, 3)
JOBS["tiles1"] = tiles(TILES1[:8])
JOBS["tiles2"] = tiles(TILES1[8:])
JOBS["postcards"] = postcards()
for v, views in ((1, POSTCARDS_1), (2, POSTCARDS_2)):
    for half in (0, 1):
        JOBS[f"postcards_{v}{'ab'[half]}"] = postcards_more(views[half * 6:half * 6 + 6])
# «nothing was dreamt» (#10): the same island with nothing on it
JOBS["isle_empty"] = HEAD + f"""Image: ONE small floating dream island for a cosy sleep app, painted exactly like a set of other islands: a small chunk of earth with soft short grass on top and soft roots and stones hanging below it, floating in the air.
On top there is NOTHING at all: just the bare quiet grass with two or three tiny pale wildflowers – an empty, peaceful island waiting for a dream.
{OBJ}
No people, no animals, no buildings, no trees, NO faces anywhere.
Layout: ONE flat, solid, perfectly uniform pure magenta (#FF00FF) background, square picture. The island centred, about 75% of the width, with clear margin; no text, no letters, no frames."""
JOBS["ritual"] = icons(RITUAL, 4, 3)
JOBS["icons1"] = icons(ICONS1, 4, 4)
JOBS["icons2"] = icons(ICONS2, 4, 3)
for s in SEASON:
    JOBS["nest_" + s] = nest(s)
JOBS.update(BGS)


def image_of(output):
    m = re.search(r"session id:\s*([0-9a-f-]+)", output)
    if not m:
        return None
    pngs = sorted((GEN / m.group(1)).glob("*.png"), key=lambda p: p.stat().st_mtime)
    return pngs[-1] if pngs else None


def run(name):
    dst = OUT / f"{name}.png"
    if dst.exists():
        print("skip", name, flush=True)
        return
    cmd = [shutil.which("codex.cmd") or shutil.which("codex") or "codex", "exec", "--skip-git-repo-check", "--sandbox", "read-only", "-"]
    r = None
    for _ in range(2):
        r = subprocess.run(cmd, input=JOBS[name], text=True, encoding="utf-8", errors="replace", capture_output=True, cwd=str(ROOT))
        p = image_of((r.stdout or "") + (r.stderr or ""))
        if p is not None:
            shutil.copy(p, dst)
            print("ok", name, flush=True)
            return
    print("FAIL", name, (r.stdout or "")[-300:], (r.stderr or "")[-300:], flush=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    want = sys.argv[1:]
    names = [k for k in JOBS if k in want] if want else list(JOBS)
    with ThreadPoolExecutor(4) as ex:
        list(ex.map(run, names))


if __name__ == "__main__":
    main()
