# ![Pack Up](docs/assets-for-readme/pack-up.png)

**Pack Up** lets you empty a loot chest with **X**, browse your loot from anywhere with **P**, and pass selected pages to another player in a single package.

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/pack-up) · [Modrinth](https://modrinth.com/mod/bWs6chBX) · [Controls](#controls) · [Installation](#installation) · [Changelog](docs/changelog/)

## Pack a chest in one keystroke

Open a generated loot chest and press **X**. Its remaining loot becomes a page in your personal **Loot Space**. Press **P** to open it anywhere. Click the sort icon above the top left corner to merge compatible stacks and tidy the page.

![Press X in a desert pyramid chest, open Loot Space with P, then sort the scattered loot into five stacks.](docs/assets-for-readme/pack-and-sort.gif)

Want a package you can hand to a friend? Press **Shift + X** in the chest instead. The **Loot Package** goes into your inventory, or into the chest’s first slot if your inventory is full.

## Find every diamond

Click the magnifying glass in Loot Space or an open package. Search by item name, custom name, or registry ID. Matches light up, and the search arrows skip pages with no matches. Try `minecraft:` to highlight vanilla items.

![Search for diamond, jump from page 1 to page 3, then collect three diamonds and seven more in one action.](docs/assets-for-readme/search-and-take.gif)

**Shift + right-click** a stack to take every item with the same registry ID across all pages. Collection stops when your inventory fills up.

## Share the treasure, keep the food

Say you want to give a friend the loot on pages 1 and 3. In Loot Space, **right-click the package icon** to start selecting. **Left-click** it on each page you want, then **right-click** it again. The checked pages go into one package in their original order. Page 2 stays with you.

![Select pages 1 and 3, leave the food on page 2, then open the two-page package and name it Expedition supplies.](docs/assets-for-readme/choose-pages.gif)

- **Shift + right-click** a package in either hand to browse, sort, or take items. Click its title to rename it and press **Enter** to save.
- **Right-click** a held package to move its remaining contents into your own Loot Space. This works for whoever holds it.
- **Inventory full?** Free a slot without closing Loot Space and try again. Your check marks stay in place.

## What can go back?

Each page remembers its original items, variants, and counts. If a page started with ten diamonds and you took seven, you can put up to seven back. You can move, split, or merge stacks within that page. The same rule applies inside a package.

**Light green** means you can return an item. **Light red** means the return is blocked. Hold an item over a loot slot to check it, or hold **Shift** over an inventory stack with an empty cursor to preview a quick return on the first empty loot slot.

You can also rearrange a generated chest before packing it. If you put extra items in the chest, take them back out first.

## Controls

| Where | Action | Result |
| --- | --- | --- |
| Loot chest | **X** / **Shift + X** | Send the loot to Loot Space / make a package directly |
| In game | **P** | Open Loot Space |
| Page number | Click, type a number, press **Enter** | Jump to that page |
| Page arrows | Click / **Shift + click** | Move one page / jump to the first or last page |
| Sort icon | Left-click / **Shift + left-click** | Sort this page / sort each page independently |
| Sort icon | Right-click | Switch between registry name and stack count. JEI adds two modes that put bookmarks first |
| Loot stack | **Shift + right-click** | Collect the same registry ID across pages |
| Inventory stack | **Shift + left-click** | Return matching items to this page |
| Package icon | Left-click / **Shift + left-click** | Pack this page / pack all pages |
| Package icon | Right-click, left-click to mark pages, right-click again | Pack only the checked pages |
| Held package | **Shift + right-click** / right-click | Open in hand / restore to Loot Space |

<details>
<summary>Package limits, cleanup and dropped items</summary>

- Packing all pages can produce several packages. A selection must fit in one package. If it’s too large, uncheck some pages and retry.
- Closing Loot Space or a package removes empty pages. A completely empty package disappears when closed. Click the package icon on an empty Loot Space page to clear it immediately.
- Hover over a package to see its page and item counts. While renaming, press **Escape** to cancel or save a blank name to restore the default.
- Dropped packages survive fire, lava, cacti, and explosions.

</details>

## Mod compatibility

**Lootr** gives each player separate loot. Packing your share leaves the same chest available to other players.

**Create** lets a filtered belt funnel take matching items as a package passes. A smart chute feeding directly into an inventory above it can also unload multiple stacks at once. Other chute outputs use the normal one-stack buffer. Exact-count filters transfer complete batches, and anything the destination can’t accept stays in the package.

You can still open the package and return items up to the original page limits. Restoring it to Loot Space creates new pages based on what’s left.

- **Create 6** on Forge 1.20.1 and NeoForge 1.21.1
- **Create Fly** on Fabric 1.21.11 and 26.3

## Installation

Place the matching JAR in the `mods` folder on **both the client and server**. Fabric builds also need [Fabric API](https://modrinth.com/mod/fabric-api). Lootr, JEI, Create, and Create Fly are optional.

| Minecraft | Loader | Java | Additional dependency |
| --- | --- | --- | --- |
| 1.21.1 | NeoForge 21.1.235 | 21 | — |
| 26.1.2 | NeoForge 26.1.2.130 | 25 | — |
| 1.20.1 | Forge 47.3.22 | 17 | — |
| 1.21.1 | Fabric 0.20.1 | 21 | Fabric API 0.116.17+1.21.1 |
| 1.21.11 | Fabric 0.20.1 | 21 | Fabric API 0.141.6+1.21.11 |
| 26.3 | Fabric 0.20.1 | 25 | Fabric API 0.165.2+26.3 |
| 26.4 | Fabric 0.20.1 | 25 | Fabric API 0.169.3+26.4 |

## Changelog

See the [version history](docs/changelog/).

## License

[All Rights Reserved](LICENSE.md)
