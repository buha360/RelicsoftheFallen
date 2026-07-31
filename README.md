
# Relics of the Fallen

An action-adventure mod for Minecraft 26.1.2 and NeoForge. Ancient maps lead players to forgotten structures, fallen guardians, and dormant weapons inspired by legends from around the world.

## Current prototype

- `Ancient Map` is registered as a real map item and can be obtained from the creative tab or with `/give @s relicsofthefallen:ancient_map`.
- Right-clicking an undeciphered map searches for one of three legend destinations and turns the same item into a filled explorer map.
- Each player receives all three available legends before maps begin repeating.
- The selected legend, dimension, and destination position are stored on the item in a persistent, network-synchronized data component.
- Ancient Maps have a 1% chance to appear in selected village/adventure chests and archaeology loot.
- `Hall of the Fallen King` is now a custom surface structure generated in forests and taigas. It does not replace or remove any vanilla structure.
- The hall is assembled from three jigsaw modules: entrance, antechamber, and boss room.
- Entering the boss room wakes a persistent Arena Controller. The ruined masonry is restored in four visible waves, followed by the future boss-focus beat.

Only the first custom destination is active in this vertical slice:

- Hall of the Fallen King → `relicsofthefallen:fallen_king_hall`
- Stormbound Sanctum → reserved custom ID; no vanilla fallback
- Drowned Palace → reserved custom ID; no vanilla fallback

Undiscovered custom destinations are preferred over repeats. Until the other two structures exist, additional maps safely point to another Fallen King Hall.

## Development

This project targets Java 25, Minecraft 26.1.2, and NeoForge 26.1.2.84.

```powershell
.\gradlew.bat runData
.\gradlew.bat runGameTestServer
.\gradlew.bat build
```
