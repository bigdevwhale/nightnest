<p align="center"><img src="docs/icon-512.png" width="128" alt=""></p>

<h1 align="center">Nightnest</h1>

<p align="center">Every night someone new hatches in the nest – and who it is depends on how you slept.<br>
<a href="https://bigdevwhale.github.io/stillcraft/apps/nightnest/">Website</a> · <a href="https://github.com/bigdevwhale/nightnest/releases/latest/download/Nightnest.apk">Download APK</a> · <a href="README.ru.md">Русский</a></p>

In the evening you lay an egg in the nest and go to bed. In the morning you note when you fell asleep and woke, how you slept and what you dreamt – and someone hatches. The night decides who: go to bed on time and a moonlet hatches, sleep enough and it's a puffkin, write down a dream and a driftkin comes. Even a hard night brings its own resident, warm and knitted. Nobody goes hungry or runs away here, and the nest grows for years.

<p align="center">
<img src="docs/screenshots/en/1-nest.png" width="200" alt="The nest">
<img src="docs/screenshots/en/0-hatch.png" width="200" alt="Someone hatched">
<img src="docs/screenshots/en/3-evening.png" width="200" alt="Evening">
<img src="docs/screenshots/en/2-creature.png" width="200" alt="A resident">
</p>

## What's inside

- **355 creatures in eight night families.** Every kind of night has its own: a steady bedtime, enough sleep, an evening ritual, a dream written down, a late but calm night, a daytime nap, a hard night and a lucid dream. Species you haven't met yet hatch first.
- **Evening.** Pick an egg and go through a short ritual: caffeine-free tea, phone away, dim lights, a paper book. Rain, surf or wind noise can play – made on the phone itself, fading out at the end. A reminder comes half an hour before bedtime.
- **Morning.** Sleep times can fill in by themselves: from Health Connect, where a watch, a band or a sleep app keeps them, or from the longest stretch the screen was off. Write down a dream and what it was about; if in the dream you knew you were dreaming, mark it lucid – clearlings come for those nights.
- **Residents.** Each has a nature and a gift. They grow, go on journeys and come back with postcards, trinkets and eggs. Two residents can have young.
- **Dream islands.** Written dreams build a map: water, home, road, flight and more.
- **The sky.** 57 constellations light up for nights, dreams and creatures found. Statistics live there too: how long you sleep, when you go to bed, how steady your routine is.
- **Postcards.** Share a resident or your week of sleep as a postcard.
- **Naps.** The timer is set in the phone's clock, and every third nap brings a dozer egg.
- **No rush, no blame.** A week short of sleep brings fog over the nest; a couple of good nights clear it. There is a mode for shift work.
- **Lingvale.** The residents also live in the Lingvale village, in the Roost.
- A «?» with explanations on every screen. No account, no ads, no internet; everything stays on the phone, and the nest can be saved to a file. English and Russian.

<p align="center">
<img src="docs/screenshots/en/4-book.png" width="200" alt="Book of creatures">
<img src="docs/screenshots/en/5-dreams.png" width="200" alt="Dream islands">
<img src="docs/screenshots/en/6-stats.png" width="200" alt="Statistics">
<img src="docs/screenshots/en/8-postcard.png" width="200" alt="A postcard">
</p>

## Install

1. Download [Nightnest.apk](https://github.com/bigdevwhale/nightnest/releases/latest/download/Nightnest.apk) on your phone.
2. Open it and allow installs from this source when Android asks.
3. In the evening, lay the first egg.

Needs Android 9 or newer.

## Build

```
./gradlew assembleDebug              # app.nightnest.dev
./gradlew assembleDebug -Pdemo       # app.nightnest.demo with a two-year nest
```

All art was drawn with Codex (tools/gen_art.py) and cut from sheets by tools/cut.py.

Part of [StillCraft](https://bigdevwhale.github.io/stillcraft/) – small free apps without ads. MIT license.
