# JEI Spawns
JEI Spawns is an addon mod for Just Enough Items (JEI) and Roughly Enough Items (REI) that adds information on mob spawning and mob loot in a very complete and compatible way.

## Download
You can download JEI WorldGen from the following links:
 - [Modrinth](https://modrinth.com/mod/jei-spawns)
 - [CurseForge](https://www.curseforge.com/minecraft/mc-mods/jei-spawns)

This mod depends on [DDRVPCore](https://github.com/Larsens-Mods/DDRVPCore):
 - [Modrinth](https://modrinth.com/mod/ddrvpcore)
 - [CurseForge](https://www.curseforge.com/minecraft/mc-mods/ddrvpcore)

On your client you need to additionally install either Just Enough Items (JEI):
 - [Modrinth](https://modrinth.com/mod/jei)
 - [CurseForge](https://www.curseforge.com/minecraft/mc-mods/jei)

Or Roughly Enough Items (REI):
- [Modrinth](https://modrinth.com/mod/rei)
- [CurseForge](https://www.curseforge.com/minecraft/mc-mods/roughly-enough-items)

If you use the Fabric version of JEI Spawns, you also need to install FabricAPI:
 - [Modrinth](https://modrinth.com/mod/fabric-api)
 - [CurseForge](https://www.curseforge.com/minecraft/mc-mods/fabric-api)

![Drop overview example](https://cdn.modrinth.com/data/NMcrVNkx/images/933e2a04112f995aeb001c606306e2aed634b333.png)

## How does it work?
JEI Spawns allows you to view spawn and loot information for almost all mobs in the world, including those of other mods.
It reads the information directly from the biome and loot data of the (integrated) server, so it is based on the actual configuration used in the save.
This makes the shown information very complete and JEI Spawns able to show information for all mods that use the standard Minecraft registry system, without needing specific support for each mod.

## Multiplayer and Servers
As JEI Spawns reads the ore generation information directly from the biome and loot data and this data is only available on the server side,
it is recommended to install JEI Spawns on the server as well.

If you cannot install JEI Spawns on the server, the information can not be received from the server, so the client will not show any Spawning information.
You can however join a singleplayer save before joining the server; in this case JEI Spawns will keep the cached information from the singleplayer save and show it while you are on the server.

As JEI Spawns is entirely optional, you can join servers with JEI Spawns even if you don't have the mod yourself.