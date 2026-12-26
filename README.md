# Meanwhile

![A waypoint over a distant house, showing that the iron is ready](docs/assets/wide.webp)

**One menu for everything you left running.** Load a furnace, start some potions, plant a field, then walk away. Meanwhile keeps track, shows how long is left, and tells you when it's done.

## What it does

- **Furnaces, blast furnaces and smokers:** exact time left for the whole batch, not just the current item.
- **Brewing stands:** time left and how many bottles.
- **Crops:** how far your field has grown, counted from the plants themselves. Growth is random, so there is no fake countdown.
- **Warns you before you leave:** if the fuel won't last or the output will fill up, the time in the menu turns orange, and hovering tells you how many items will be left over.
- **Knows when things pause:** the game stops furnaces that are too far away. Meanwhile stops their timer too, so "ready" means ready.
- **Shows the way:** when a furnace or brewing stand is done, its item floats above it, through walls and from any distance. Look at it to see how far away it is. You can turn this off.
- **Stays out of the way:** you get a sound and one short message when something ends, and a clean menu when you want to look. A row of eight furnaces smelting iron is one line and one alert.
- **Remembers:** leave the world and come back, and the list is still there.

## How to use it

Just play. Anything you open or plant is tracked automatically.

- Press **K** for the menu. Hover over an item for its coordinates and other details.
- To track a field that was already there, look at one of its crops, press **K** and choose **Track this field**.
- You can change the keys under Options > Controls > Key Binds > Meanwhile.

## Download

For Fabric, Forge and NeoForge, Minecraft 1.16.5 to 26.4.1. Get the file for your version and loader from [the project page](https://im4theone.github.io/meanwhile/#download).

## Good to know

- Meanwhile is for singleplayer. It stays off on servers.
- It learns about a furnace when you open it. If a hopper adds items later, open it again to update the time.
- A datapack that changes fuel times can make the "not enough fuel" warning wrong.

Fabric needs [Fabric API](https://modrinth.com/mod/fabric-api). Forge and NeoForge need nothing else. In English, Bulgarian and Russian.

## The source

Every version is the same mod, written from one shared source:

- `generator/master` is the code. Lines like `//#if MC>=12000` say which Minecraft versions and loaders get the lines below them (1.20 is 12000, 26.4.1 is 260401).
- `generator/gen.py` writes a complete project for each version and loader, listed in `generator/versions.py`.
- `versions/<Minecraft>/<loader>` is what it wrote. Each folder builds on its own.
- `generator/master/harness` is a tester that plays the game by itself. It is never part of a release.

## Building

Needs JDK 25.

    cd versions/1.21.11/fabric
    sh gradlew build

The mod ends up in `build/libs`. Use the jar without `-sources` in its name. Forge needs about 4 GB of free memory the first time it builds a version.

To change the mod, edit `generator/master` and write the projects again:

    cd generator
    python3 gen.py ../out/fabric
    python3 gen.py ../out/neoforge
    python3 gen.py ../out/forge

Add versions at the end to write only those: `python3 gen.py ../out/fabric 1.20.1 1.21.11`.

The idea and direction are mine, and the code was written with Claude.

MIT licensed.
