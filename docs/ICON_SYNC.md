# Category and account icon sync

Category and account icons are stored in Actual's synced `preferences` table, so they follow the budget to every device and are shared with [Actuali](https://github.com/MattFaz/actuali). Actual ignores ids it doesn't know, so its own apps are unaffected. This is the contract both apps follow.

## Rows

| Row id | Item |
| --- | --- |
| `actuali:icon:category:<categoryId>` | a category |
| `actuali:icon:account:<accountId>` | an account |

The value is JSON:

```json
{"icon": "emoji:🏠", "color": "3478F6"}
```

- `icon` is `<source>:<value>`:
  - `emoji:<emoji>`, a single emoji
  - `lucide:<name>`, a [Lucide](https://lucide.dev) icon by its name
  - `symbol:<name>`, an SF Symbol name from Actuali's picker (Actua shows the closest bundled Lucide icon and doesn't offer SF Symbols itself)
- `color` is an optional `RRGGBB` hex tint. Actua doesn't use it, but keeps it when it rewrites a row.
- A cleared icon writes a null value (or JSON without `icon`). It stays a row, so the clear syncs and wins over an older local choice.

## Reading

Skip a row whose value isn't JSON, has no `icon`, or whose `icon` isn't `<source>:<value>`. Show nothing for a source or name the app doesn't have (Actua shows a `symbol:` name only if it is one of Actuali's picker symbols, as the Lucide icon in `SymbolIconMap.kt`; Actuali skips names missing from its Lucide set). Don't delete such rows; another device may show them.

## Writing

Read the existing row, set or remove only `icon`, and write back the rest unchanged, through the normal synced writer. Photos on Actuali accounts stay on the device.

## Migration

Icons chosen before this existed were device-local. On first open of a budget each app copies them into rows that don't exist yet (a row that does exist always wins), then drops the local copy. Actuali's bare emoji or SF Symbol names become `emoji:<emoji>` or `symbol:<name>`; `lucide:<name>` is unchanged.
