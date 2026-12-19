# Pack Up

Pack generated loot into a personal, paged storage space.

## Installation

Install the JAR for your Minecraft version and mod loader. Install the matching Fabric API for Fabric builds.

| Minecraft | Loader | Java | Additional dependency |
| --- | --- | --- | --- |
| 1.21.1 | NeoForge 21.1.235 | 21 | — |
| 26.1.2 | NeoForge 26.1.2.130 | 25 | — |
| 1.20.1 | Forge 47.3.22 | 17 | — |
| 1.21.1 | Fabric 0.20.1 | 21 | Fabric API 0.116.17+1.21.1 |
| 1.21.11 | Fabric 0.20.1 | 21 | Fabric API 0.141.6+1.21.11 |
| 26.3 | Fabric 0.20.1 | 25 | Fabric API 0.165.2+26.3 |
| 26.4 | Fabric 0.20.1 | 25 | Fabric API 0.169.3+26.4 |

Install Pack Up on both the client and server in multiplayer. Lootr, Create, and JEI are optional.

## Controls

- Open a generated loot chest and press **X** to move its remaining loot to your personal Loot Space. Reordering and splitting stacks are allowed. Take out any extra items before packing. Item variants and total counts must fit the chest's original loot.
- Press **Shift + X** in an eligible loot chest to pack its loot into a Loot Package. With a full inventory, the package goes in the chest's first slot.
- Press **P** to open Loot Space. Use the arrows above the chest to browse, or **Shift + left-click** an arrow to jump to the first or last page. Click the page number, type a page, and press Enter to jump directly.
- Take items normally, or **Shift + right-click** a stack to collect items with the same registry ID across all pages while your inventory has room for them.
- Move or split stacks within a page using normal inventory controls. Return items to a page by clicking a slot or Shift-clicking from your inventory. Each page accepts the original item variants up to their original counts. Closing Loot Space removes empty pages and preserves the limits of the remaining pages.
- Left-click the sort icon to sort the current page, or **Shift + left-click** to sort each page independently. Sorting merges compatible stacks within each page before ordering them. Right-click the icon to switch between registry name and stack count. JEI adds two modes that put bookmarked items first.
- Left-click the package icon to pack the visible page or clear it if empty. **Shift + left-click** the icon to pack all pages and clear empty pages. Large exports split across multiple packages. Right-click a package to return its remaining items to Loot Space as new pages.
- Right-click the package icon to enter page selection. Left-click the icon to toggle the current page, then navigate to any other pages you want to select. A small check mark shows whether the current page is selected. Right-click the icon again to pack the selected pages into one package in their original order. If the selection exceeds a single package's capacity, adjust the selection and retry.
- **Shift + right-click** a held Loot Package to open it directly. Browse and sort its pages, take items, or return matching items up to each page's original counts. Closing the interface removes empty pages and consumes the package if all its pages are empty. Right-click a package with remaining loot to send its contents to Loot Space.
- Click an opened package's name to rename it. Press Enter to save or Escape to cancel. Saving an empty name restores the default.
- Hover over a loot slot with an item on the cursor to preview whether it can be returned. With an empty cursor, hold **Shift** over an inventory stack to preview a quick return on the first empty loot slot. Light green means the page can accept the item and light red means the selected return is blocked.

Lootr packing follows the inventory Lootr opens for each player. Create support covers Create 6 on Forge 1.20.1 and NeoForge 1.21.1, and Create Fly on Fabric 1.21.11 and 26.3. A filtered belt funnel or a smart chute with an inventory directly above it unloads matching items in one encounter, up to the destination's capacity. Exact counts unload in complete batches. A chute with another output uses its normal one-stack buffer. The package carries any remaining contents.

## Changelog

See the [version history](docs/changelog/).

## License

See [LICENSE.md](LICENSE.md).
