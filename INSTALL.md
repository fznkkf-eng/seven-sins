# Seven Sins: install guide

Players need no mods. They only have to accept the server resource pack.

## 1. Build the jar
1. Push this whole folder, including `.github`, to a GitHub repository.
2. Open **Actions**, wait for the **build** run to go green, and download `seven-sins-jar`.
3. Unzip it to get `seven-sins-0.1.0.jar`.

To build on your own PC instead: install JDK 25 and Gradle 9.8.0, then run `gradle build`.
The jar appears in `build/libs/`.

## 2. Set up the server
1. Install a Fabric server for Minecraft **1.21.11** with Fabric Loader **0.20.1 or newer**
   (from fabricmc.net), using Java 21 or newer.
2. Put these two files in `mods/`: `seven-sins-0.1.0.jar` and Fabric API for 1.21.11
   (built against 0.141.6+1.21.11). Polymer is already inside our jar.
3. Start the server once. Keep its internet connection on, because Polymer needs to download
   files to make the resource pack. Then stop it.

## 3. Turn on the resource pack (required)
Without this, players see a broken menu and plain items.
1. Open `config/polymer/auto-host.json`.
2. Change `"enabled": false` to `"enabled": true`.
3. Start the server again.

Behind a proxy, tunnel or unusual domain, also set `forced_address` in that file to an address
players can reach.

## Player commands
- `/string` fills empty inventory slots with string (2 uses per 15 seconds).

## 4. Admin
- Make yourself an operator: `op YourName` in the console.
- `/sin set <player> <sin>`, `/sin reset <player>` (online players only), `/sin reload`.
- Balance numbers: `config/sevensins.json`. Edit, then `/sin reload`.

Back up your world before adding the mod to an existing server.
