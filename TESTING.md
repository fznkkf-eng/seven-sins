# Seven Sins: multiplayer test checklist

Use 3 survival players: **A** and **B** with the same sin, **C** with another.
Change sins with `/sin set`. Watch the server console for errors throughout.

## Start and saving
- [ ] Server starts with no errors and creates `config/sevensins.json`
- [ ] A new player gets the resource pack, the menu and one book
- [ ] All seven cards can be browsed, confirmed and cancelled
- [ ] Closing the menu, then `/sin choose`, reopens it
- [ ] Sin, team colour, hearts and gem survive relog and server restart

## Friendly fire (A hits B: no damage. A hits C: damage)
- [ ] Sword, arrow, trident
- [ ] Splash and lingering harmful potions (no damage and no effect on B)
- [ ] TNT lit by A, end crystal hit by A
- [ ] A's tamed wolf
- [ ] Every gem ability used next to B and C

Not covered by the code, so expect damage: lava or fire placed by a teammate, beds and
respawn anchors. Decide whether your rules need to mention this.

## Gems
- [ ] Cannot be dropped, put in a chest, hopper, bundle, pot, item frame or armour stand
- [ ] Exactly one gem after death, with keepInventory both off and on
- [ ] Cooldown continues after relog, death and restart
- [ ] Countdown and ready message appear

## Each sin (buffs, passive, debuffs, gem)
- [ ] Pride: 12 hearts; more damage at full health; less below 30%; Royal Pressure
- [ ] Lust: 9 hearts; heals near others and on hit; villager discount; Charm
- [ ] Wrath: damage rises when hurt; takes more damage; fire resistance; Berserk
- [ ] Greed: 9 hearts; ore, crop and mob drop bonus; more XP; item pull; Ore Sight
- [ ] Envy: 9 hearts; night vision; water breathing; bonus vs healthier player; Mimic
- [ ] Sloth: 13 hearts; resistance sneaking; regen standing still; slower mining; Heavy Slumber
- [ ] Gluttony: 12 hearts; extra food; no poison or hunger; kill heal; Devouring Bite

## Reroll
- [ ] Recipe crafts one Soul of Rebirth
- [ ] Current sin cannot be picked
- [ ] Cancel, Escape and disconnecting keep the sin and the item
- [ ] Confirm uses one item, swaps gem, hearts, effects and team, and starts the cooldown
- [ ] Spam-clicking Confirm with one Soul changes sin only once

## Admin
- [ ] Non-operators cannot use `set`, `reset` or `reload`
- [ ] `/sin set` and `/sin reset` work while the target has a menu open
- [ ] A changed number applies after `/sin reload`
- [ ] A bad value is rejected and old numbers stay

## Load
- [ ] 10+ players: check `/tick query`, then use Ore Sight several times underground
