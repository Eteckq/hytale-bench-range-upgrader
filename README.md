<img src="logo.png" width="96" alt="Bench Range Upgrader logo">

# Bench Range Upgrader

Hytale server plugin to upgrade and preview the range at which crafting benches use items from nearby chests, and to lock the chests they must not use.

## Usage

Crouch + interact with a crafting bench to open the range page:

- **Upgrade**: spend materials to increase the range.
- **Eye**: show the range for 10 seconds.

| Level | Horizontal | Vertical | Voidhearts | Void Crystal Shards |
|---|---|---|---|---|
| 0 | 12 | 4 | - | - |
| 1 | 17 | 9 | 1 | 5 |
| 2 | 22 | 14 | 2 | 10 |
| 3 | 27 | 19 | 3 | 15 |

The unmodified game uses 14 × 6 at all times. The range of furnaces and other processing benches is not affected.

### Locking chests

Crouch + interact with a chest to lock or unlock it. A notification shows the new state. No bench, furnaces included, takes items from a locked chest. Players can still open it.

## Configuration

Edit `mods/eteck_BenchRangeUpgrader/BenchRange.json`, then restart the server. Ranges, costs, number of levels and preview duration are configurable.

## Development

Requires Hytale 0.8.3 and Java 17+ to run Gradle, which downloads JDK 25 for the build.

```sh
./gradlew build      # build/libs/BenchRangeUpgrader-<version>.jar
./gradlew runServer  # local server on 127.0.0.1:5520
```
