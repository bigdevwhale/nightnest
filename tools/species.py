"""The creatures of the Nightnest, for tools/gen_art.py and tools/cut.py.

Every creature is made up for this app (no ordinary animals: those live in the other Stillcraft apps).
Each family is made of its own stuff: moonlight, pillow down, a little light, mist, night velvet, moss, knitted wool.
Keys match app/src/main/java/app/nightnest/domain/Species.kt.
"""

SPECIES = {
    # ——— moonlets: a regular bedtime. Pale silver-blue, crescent shapes ———
    "sicklet": dict(desc="a tiny round creature of soft silver-white fur whose two long ears curve towards each other above its head, forming a crescent moon shape; a pale blue nose", anatomy="exactly four short legs, two long curved ears, two eyes, one short tail."),
    "tocklet": dict(desc="a small pale-blue furry creature with a round cream patch on its belly shaped like a plain clock dial (no numbers) and two long thin dark whiskers that point like clock hands", anatomy="exactly four short legs, two small round ears, two eyes, one short tail."),
    "pendulet": dict(desc="a slender silver-grey creature with a very long thin tail ending in a round weighty tuft, like a pendulum; big soft ears", anatomy="exactly four slim legs, two ears, two eyes, one long tail."),
    "phaselet": dict(desc="a round plump creature whose fur is split down the middle: one half pale moon-cream, the other half deep slate blue, like a half moon", anatomy="exactly four short legs, two ears, two eyes, one tail."),
    "fullmoon": dict(desc="a larger soft creature with smoky blue-grey fur and a big round patch of pale glowing cream fur on its back like a full moon; long gentle ears", anatomy="exactly four legs, two long ears, two eyes, one tail."),
    # ——— puffkins: long sleep. Made of pillow down and feathers ———
    "featherbed": dict(desc="a flat, round, very fluffy cream creature like a small feather mattress, with tiny paws, two soft feather tufts on top and quilted dimples in its fur", anatomy="exactly four tiny paws, two feather tufts, two eyes."),
    "bolster": dict(desc="a long cylindrical fluffy creature like a soft bolster pillow, pale blue with cream stripes, short stubby legs and a tassel on the end of its tail", anatomy="exactly four short legs, two small ears, two eyes, one tasselled tail."),
    "downy": dict(desc="a perfectly round ball of fluffy white down, like a dandelion clock, with tiny feet and a small sleepy face", anatomy="two tiny feet, two eyes, no ears."),
    "snorelet": dict(desc="a round honey-coloured creature with heavy sleepy eyelids and a long droopy tail shaped like a nightcap ending in a white pompom", anatomy="exactly four short legs, two ears, two eyes, one nightcap-shaped tail."),
    "yawnkin": dict(desc="a big soft round grey-lilac creature with thick fluffy fur and enormous soft ears; the rarest puffkin", anatomy="exactly four short legs, two big ears, two eyes, one fluffy tail."),
    # ——— glimmers: the evening ritual. Each carries a little warm light of its own ———
    "wick": dict(desc="a small wax-cream creature with a tiny warm flame-shaped tuft of glowing amber fur on top of its head", anatomy="exactly four short legs, two ears, two eyes, one short tail."),
    "shade": dict(desc="a small brown creature with a wide frilled ruff of cream fur around its neck shaped like a lampshade, softly lit from inside with warm light", anatomy="exactly four legs, two ears, two eyes, one tail."),
    "sparkit": dict(desc="a small soot-dark fluffy creature with tiny glowing orange speckles in its fur like sparks from a stove", anatomy="exactly four legs, two pointed ears, two eyes, one bushy tail."),
    "splint": dict(desc="a thin long-legged twig-brown creature, like a stick insect but furry and round-faced, whose tail tip glows warm like a lit splinter", anatomy="exactly four long thin legs, two antennae, two eyes, one tail with a glowing tip."),
    "glowbelly": dict(desc="a round creature with a soft translucent belly that glows warm amber like a paper lantern; honey and cream fur", anatomy="exactly four short legs, two ears, two eyes, one tail."),
    # ——— driftkin: dreams written down. Translucent, floating ———
    "shimmer": dict(desc="a small translucent pale-blue floating creature with a round head and a soft trailing tail of mist instead of legs", anatomy="no legs, two small fin-like arms, two eyes, one misty tail."),
    "bubbly": dict(desc="a tiny round teal creature with frilly fins floating inside a large soft clear bubble", anatomy="two frilly fins, two eyes, one small tail."),
    "ribbon": dict(desc="a long, slim, eel-like floating creature with wavy ribbon fins in faded rose and blue", anatomy="two long ribbon fins, two eyes, no legs."),
    "pearlet": dict(desc="a small round creature with a pearly iridescent shell on its back like a little snail-less dome, peeking out with soft lilac-grey fur", anatomy="exactly four short legs, one dome shell, two eyes."),
    "kaleido": dict(desc="a floating creature with a clear glassy round body; inside it faint tiny shapes of a dream drift (a small island, a boat, a cloud); soft fins", anatomy="two soft fins, two eyes, one small tail."),
    # ——— midnighters: a late but steady rhythm. Night velvet with stars ———
    "stargazer": dict(desc="a small deep-indigo furry creature with tiny pale star speckles, very large round eyes and tall upright ears", anatomy="exactly four legs, two tall ears, two eyes, one tail."),
    "dusky": dict(desc="a slinky dusky-blue creature with a long tail whose tip curls into a pale crescent", anatomy="exactly four slim legs, two ears, two eyes, one long tail."),
    "velvet": dict(desc="a round soft blue-black creature wrapped in two wide velvety wing-flaps like a cloak", anatomy="two wing-flaps, two small feet, two ears, two eyes."),
    "eclipse": dict(desc="a round black fluffy creature with a thin bright golden ring of fur all around its outline, like an eclipse", anatomy="exactly four short legs, two ears, two eyes, one tail."),
    "cometkin": dict(desc="a small dark indigo creature with a long streaming tail of pale glowing fur like a comet; the rarest midnighter", anatomy="exactly four legs, two ears, two eyes, one long streaming tail."),
    # ——— dozers: naps. Afternoon sun, leaves, moss and tea ———
    "leafnap": dict(desc="a small green-brown creature curled under a big soft leaf that it wears like a blanket", anatomy="exactly four short legs, two ears, two eyes, one tail."),
    "mossback": dict(desc="a round, slow, earth-brown creature with soft green moss and a tiny sprout growing on its back", anatomy="exactly four short legs, two small ears, two eyes."),
    "teaflake": dict(desc="a small honey-coloured creature with a curled tail like a rolled tea leaf and curly whiskers like rising steam", anatomy="exactly four legs, two ears, two eyes, one curled tail."),
    "sunpatch": dict(desc="a flat, soft, golden creature that loves to lie in a patch of sun, with warm stripes and short legs", anatomy="exactly four short legs, two ears, two eyes, one tail."),
    "cocoonet": dict(desc="a small cream creature with enormous long soft ears that it wraps around itself like a cocoon to nap", anatomy="exactly four short legs, two very long ears, two eyes."),
    # ——— knitkins: hard nights. Made of soft knitted wool ———
    "yarnball": dict(desc="a round creature made of soft wound oatmeal-coloured yarn, with a loose thread for a tail and tiny knitted feet", anatomy="two tiny feet, two eyes, one thread tail."),
    "mitten": dict(desc="a small knitted creature shaped like a soft mitten with a thumb-like ear, in faded red wool with a white snowflake knit pattern (pattern without faces)", anatomy="two short legs, one thumb-ear and one ear, two eyes."),
    "scarfkin": dict(desc="a long knitted creature like a striped scarf in sage and cream wool with fringe at its tail", anatomy="exactly four short legs, two ears, two eyes, one fringed tail."),
    "patchy": dict(desc="a soft creature sewn of faded quilt patches in blue, ochre and rose with visible stitched seams and a button nose", anatomy="exactly four legs, two ears, two eyes, one tail."),
    "hugwool": dict(desc="a big, cuddly creature knitted in thick cream cable-knit wool with wide open soft arms ready for a hug; the rarest knitkin", anatomy="exactly two arms and two legs, two ears, two eyes."),
    # ——— wanderers: from journeys and weekly guests, one from each far place ———
    "reedwalker": dict(desc="a tall thin creature with long stilt legs and fur like dry marsh reeds in ochre and grey-green", anatomy="exactly two long legs, two small arms, two eyes."),
    "ripple": dict(desc="a sleek water creature with a flat paddle tail and soft fur patterned like river pebbles", anatomy="exactly four short webbed legs, two eyes, one paddle tail."),
    "mistgoat": dict(desc="a small sure-footed goat-like creature with soft cream wool and two spiral horns made of curling mist", anatomy="exactly four legs, two misty horns, two ears, two eyes, one short tail."),
    "aurorakin": dict(desc="a fluffy white creature whose long fur shimmers with faint green and violet bands like northern lights", anatomy="exactly four legs, two ears, two eyes, one bushy tail."),
    "dunekin": dict(desc="a small sand-coloured creature with huge ears and fur rippled like wind-blown dunes", anatomy="exactly four legs, two huge ears, two eyes, one thin tail."),
    "peakling": dict(desc="a sturdy creature with grey fur patterned like snowy rocks and a little wisp of cloud wrapped around its neck like a scarf", anatomy="exactly four legs, two ears, two eyes, one thick tail."),
    "floe": dict(desc="a round pale-blue creature with clear icy plates along its back and frosty white fur", anatomy="exactly four short legs, two ears, two eyes, one short tail."),
    # ——— the great ones: one egg a year ———
    "moonkeeper": dict(desc="a large gentle long-necked creature with smoky blue fur that carries a glowing pearly moon on its back", anatomy="exactly four legs, two ears, two eyes, one tail.", great=True),
    "hillsleeper": dict(desc="a huge gentle creature asleep so long that soft grass, moss and a small tree grow on its round back like a hill", anatomy="exactly four short legs, two ears, two eyes.", great=True),
    "starfall": dict(desc="a long luminous creature with a slender body of deep blue and a flowing tail that sheds tiny falling stars", anatomy="exactly four slim legs, two ears, two eyes, one long tail.", great=True),
    "dawnmane": dict(desc="a graceful creature with a long flowing mane in dawn colours: pale gold, apricot and soft rose fading to grey-blue", anatomy="exactly four legs, two ears, two eyes, one long tail.", great=True),
    "hush": dict(desc="a huge velvety creature of deep night blue with enormous soft ears that fold down over the world to make it quiet", anatomy="exactly four legs, two huge ears, two eyes, one tail.", great=True),
}

# ——— the newer species (tools/new/*.json): four frames each – hatchling, grown, asleep, traveller ———
import json as _json
from pathlib import Path as _Path

NEW = {}
for _f in sorted((_Path(__file__).resolve().parent / "new").glob("*.json")):
    for _s in _json.loads(_f.read_text(encoding="utf-8")):
        NEW[_s["key"]] = dict(desc=_s["desc"], anatomy=_s["anatomy"], four=True)
for _k, _v in NEW.items():
    SPECIES.setdefault(_k, _v)
