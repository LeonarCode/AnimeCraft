# AnimeCraft

A Minecraft (Fabric) mod inspired by shonen anime — original items, abilities, and (soon) mobs built around five power "styles," each echoing a different series without copying its characters or names directly.

> Built by Leonard as a personal learning/modding project.

## Tech Stack

| Component       | Version        |
|-----------------|----------------|
| Minecraft       | 26.3           |
| Mod Loader      | Fabric Loader 0.19.5 |
| Fabric API      | 0.163.0+26.3   |
| Loom            | 1.17           |
| Java            | 25             |
| Mappings        | Mojang (unobfuscated, per Minecraft 26.x) |

## Power Styles

Five original "styles," each loosely inspired by a different anime, with its own energy type:

| Style         | Inspired by     | Energy          |
|---------------|------------------|------------------|
| Shinobi Arts  | Naruto           | Chakra           |
| Breathing Styles | Demon Slayer  | Stamina          |
| Soul Reaper   | Bleach           | Spirit Pressure  |
| Guild Magic   | Fairy Tail       | Mana             |
| Titan Shifter | Attack on Titan  | Titan Power      |

Each style has a starter ability defined in `AbilityRegistry` (energy cost + cooldown), though abilities aren't wired to real gameplay effects yet — see **Roadmap**.

## Features So Far

### Items

- **Twin Fang Kunai** (`twin_fang_kunai`) — Shinobi Arts. Three-pronged golden kunai with a paper seal on the grip.
  - **Left-click:** wide yellow slash (5 damage, 3-hit combo).
  - **Right-click:** throw (6 damage). On impact you warp there in a yellow flash and strike the mob again with a crossed slash (6 damage). If your other hand holds an ability item (e.g. Rasengan), that is used instead of the second strike.
- **Vertical Gear** (`vertical_gear`) — Titan Shifter. Worn in the chest slot. While worn, both hands hold blades and other held items cannot be used; they come back when the blades are sheathed (**G**) or the gear is taken off.
  - **Right-click:** fire a cable at a block up to 40 blocks away. A second shot repositions you between two anchors; a third replaces the oldest.
  - **R:** release the oldest cable. **Sneak:** release all and keep your momentum.
  - **G:** sheathe or draw the blades. While sheathed you can use items normally, but the cables are off. You must land before sheathing.
  - **Space (in the air):** gas boost toward where you look. **WASD** steers slightly.
  - Flying through a mob slashes it for 6–20 damage, depending on speed.
  - Speed lines, camera tilt and the wider view follow the game's *FOV Effects* setting.

### Ability System

- `PowerStyle` enum — the five styles above.
- `Ability` record — id, display name, style, energy cost, cooldown (in ticks).
- `AbilityRegistry` — central registry; `bootstrap()` seeds one starter ability per style.

## Project Structure

```
src/main/java/com/leonard/animecraft/
├── Animecraft.java              # Main mod entrypoint (ModInitializer)
├── ability/
│   ├── PowerStyle.java
│   ├── Ability.java
│   └── AbilityRegistry.java
├── item/
│   ├── ModItems.java            # Item registry
│   ├── KunaiItem.java           # Twin Fang Kunai behavior
│   ├── OdmBladeItem.java        # Blade shown while the Vertical Gear is worn
├── gear/                        # Vertical Gear: physics, cables, damage
├── mixin/                       # Hand lock and server hooks
├── entity/
│   ├── ModEntityTypes.java      # Entity type registry
│   └── KunaiEntity.java         # Thrown kunai projectile
└── client/
    ├── AnimecraftClient.java    # Client entrypoint (entity renderers, etc.)
    ├── gear/                    # Flight, controls and visuals of the gear
    └── mixin/                   # Client-side hooks

src/main/resources/
├── fabric.mod.json
└── assets/animecraft/
    ├── lang/en_us.json
    ├── items/                   # Client item model definitions
    ├── models/item/             # Item models
    └── textures/item/           # Item textures (placeholder art — see Notes)
```

## Running the Mod

From the project root, in PowerShell:

```powershell
.\gradlew runClient
```

First run takes a while (downloads Minecraft assets + decompiles sources). Subsequent runs are much faster.

To build a distributable jar:

```powershell
.\gradlew build
```

Output lands in `build/libs/`.

## Roadmap

- [ ] Link abilities in `AbilityRegistry` to real in-game effects (energy bar, cooldown HUD, keybinds)
- [ ] More items for the remaining styles (Breathing Styles sword, Soul Reaper blade, Guild Magic item)
- [x] First custom mob (Shinobi)
- [x] Night Demon and Mask Wraith
- [x] Stonehide Titan and Sky Corps
- [x] Guild Mage
- [x] Boss mob (Pale Empress)
- [ ] Replace placeholder textures with real pixel art

## Notes

- Items and abilities use **original names** (e.g. "Twin Fang Kunai," "Vertical Gear") rather than direct character names from the source anime, to keep the project safe to share/publish without trademark issues. The mechanics and vibe are the inspiration — not a 1:1 recreation of any copyrighted character or technique.
- Minecraft 26.3 is new enough that some Fabric API class names/packages differ from older modding tutorials (e.g. `Identifier` instead of `ResourceLocation` in places, `CreativeModeTabEvents` lives under `creativetab.v1`). If you're following along with older guides, expect some naming differences.

## Mga mob

**Shinobi** (`shinobi`): villager na naka-itim, may maskara, headband at katana. 40 HP.

- Pumapatay ng masasamang mob maliban sa creeper. Hindi nangunguna sa player, pero gaganti kapag sinaktan (hindi sa creative).
- Nagte-teleport habang gumagala (bawat 10-20 segundo), sa likod ng malayong kalaban, at bilang iwas sa mga pana.
- Bihirang lumabas sa forest, taiga, jungle, plains at cherry grove. May spawn egg din sa creative.
- Minsan nahuhulog ang **Shinobi Katana** niya (kasing-lakas ng iron sword).

**Night Demon** (`night_demon`): oni na lumalabas sa gabi. 30 HP. Tumatalon sa player, villager at iron golem.

- Gumagaling ng 3 HP bawat segundo. Humihinto ito nang 10 segundo kapag tinamaan ng Hanamai Blade, Flame Fang o apoy.
- Nasusunog sa araw. Nahuhulugan ng **Demon Horn**.

**Mask Wraith** (`mask_wraith`): nakakubang espiritu na may basag na maskara. 36 HP. Lumalabas din sa gabi.

- Sa malayo, nag-iipon nang mga 1 segundo saka umuungol ng tuwid na sinag (8 damage, 16 blocks). Tumabi bago ito pumutok.
- Nahuhulugan ng **Mask Shard**.

**Stonehide Titan** (`stonehide_titan`): higanteng bato na 8.5 blocks ang taas. 160 HP. Bihirang lumabas sa gabi.

- Kalahati lang ang tama sa balat nito. Ang umiilaw na **core sa likod** ang kahinaan (2.5x): lumipad, umakyat o pumana.
- Itinataas nito ang paa bago tumadyak (9 damage, 6 blocks). Hindi tinatamaan ang nasa ere.
- Isang **Titan Core** ang nahuhulog kapag player ang pumatay o tumulong sa huli.

**Sky Corps Soldier** (`sky_corps`): sundalong may Vertical Gear at dalawang blade. 30 HP. Lumalabas nang 2-3 sa kapatagan.

- Titan lang ang tinutugis: kakabit ng cable, iikot sa likod, at hihiwa sa core. Gaganti sa iba kapag inatake.

**Guild Mage** (`guild_mage`): salamangkerong villager na naka-asul na amerikana. 40 HP. Kaugali ng Shinobi: halimaw lang ang kalaban, at gaganti lang sa player kapag sinaktan.

- Bumibira ng random na elemento mula sa magic circle: **apoy** (sunog), **yelo** (bagal), **hangin** (tilapon), **tubig** (tulak), **lupa** (sibat mula sa ilalim) at **kidlat** (gulat). Hindi nauulit nang magkasunod.
- Hindi nadadamay ang mga hayop at villager. Bihirang lumabas sa forest, taiga at kapatagan.

**Pale Empress** (`pale_empress`): kalabang puting babae na lumilipad at may mahabang buhok. 200 HP, may boss bar. Napakabihirang lumabas sa gabi.

- Limang sunod-sunod na **itim na tungkod** (6 damage bawat isa, may bagal at hina).
- Humahaba ang **buhok** para hulihin, sakalin at ihagis ka. Tamaan siya ng 6 pataas na damage para mapabitaw.

**Vertical Gear**: Titan Core sa gitna, piston sa itaas, lead sa magkabilang gilid, iron ingot sa apat na sulok.

Pang-craft ng espada (E sa magkabilang itaas, 3 Demon Horn o Mask Shard, netherite ingot sa gitna, diamond sword sa ibaba):

| Espada | Drop | E |
|---|---|---|
| Hanamai Blade | Demon Horn | Prismarine Crystals |
| Flame Fang | Demon Horn | Blaze Powder |
| Crescent Reaver | Mask Shard | Obsidian |

## Mga jutsu

Hawakan ang item at i-right-click. Iipunin muna sa palad; hindi ito matutuloy kapag nagpalit ng item habang nag-iipon.

| Item | Takbo |
|---|---|
| Rasengan (`rasengan`) | Iipunin (0.7s), susugod hanggang 12 blocks, ididikdik sa target, saka sasabog at itatapon ito. Kapag nasa kabilang kamay ng Twin Fang Kunai, halos agad itong tatama pagdating. |
| Chidori (`chidori`) | Iipunin (0.8s), saka mabilis na sugod na tumatagos sa mga mob (12 damage), mapaparalisa sila, at puputok ang naiwang kidlat (8 damage). |
| Wind Blade Bomb (`wind_blade_bomb`) | Itataas (1.2s) hanggang lumabas ang apat na talim, ihahagis nang diretso, at magiging bolang hangin (7 blocks) na 10 beses humihiwa bago sumabog. |

**Shadow Clone Seal**: walang cooldown. Bawat right click ay isang clone na kamukha mo at tumatagal ng 30 segundo (hanggang 20 nang sabay; ang pinakaluma ang napapalitan).

- Parang alagang wolf: laging nakasunod, nagte-teleport kapag naiwan, umaatake sa inaatake mo, at ipinagtatanggol ka.
- Kapag may hawak kang jutsu (Rasengan, Chidori o Wind Blade Bomb) sa alinmang kamay, random din itong gagamitin ng mga clone habang umaatake. Hindi kayo nasasaktan nito, at hindi ito nakakasira ng block.
- Nagiging usok kapag namatay o naubos ang oras.

## Mga ki skill

| Item | Takbo |
|---|---|
| Turtle Wave (`turtle_wave`) | Hawakan ang right-click para mag-ipon sa tagiliran (puno sa 2s), bitawan para ibuga. Mas matagal na ipon, mas malakas. Humahaba ang sinag hanggang 40 blocks, sumusunod nang dahan-dahan sa tingin, tinatangay ang tinatamaan (hanggang 54 damage), at sumasabog sa dulo. Hindi lalabas kapag pinitik lang. Gumagana sa kabilang kamay ng Twin Fang Kunai. |
| Spirit Bomb (`spirit_bomb`) | Hawakan ang right-click nang 5s habang iniipon sa itaas ang enerhiya ng paligid; kusa itong ihahagis sa tinitingnan. Mabagal itong babagsak, babaon sa lupa, saka sasabog (20 blocks ang hukay, 40 blocks ang pinsala). |

## Mga espadang anime

Bawat left-click ay malapad na hiwang may effect (3-hit combo). Ang right-click ay signature move.

| Espada | Combo | Right-click |
|---|---|---|
| Crescent Reaver (Ichigo) | Itim-pulang hiwa; may lumilipad na wave ang pangatlo | **Getsuga Tensho**: iipunin sa nakataas na espada, saka lilipad at tatagos sa mga mob |
| Hanamai Blade (Tanjiro) | Hiwang tubig; buong bilog ang pangatlo | **Constant Flux**: susugod kasama ang water dragon, palakas nang palakas ang 5 tama |
| Flame Fang (Rengoku) | Hiwang apoy na nakakasunog | **Flame Tiger**: tumatakbong tigreng apoy na sumasabog sa dulo |
| Hagoromo Blade (Boruto) | Hiwang purple na kidlat; tumatalon sa ibang mob ang pangatlo | **Hagis**: lilipad ang espada na parang trident, at lilipat ka sa tinamaan o binagsakan nito |
| Kusanagi Blade (Sasuke) | Hiwang kidlat; tumatalon sa ibang mob ang pangatlo | **Chidori blade**: saksak na tumatagos, saka sabay-sabay na puputok ang kidlat sa mga natamaan |

Kasing-lakas ng netherite sword ang mga ito at hindi nasisira. Walang sinisirang block ang mga move.
Ang tama at oras ay nasa `sword/`, at ang itsura ay nasa `client/sword/`.
