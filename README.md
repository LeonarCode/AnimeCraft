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
- **Elemental Amulets** (`fire_amulet`, `ice_amulet`, `wind_amulet`, `water_amulet`, `earth_amulet`, `lightning_amulet`) — Guild Magic. The Guild Mage's spells, cast from your own magic circle. Works in either hand.
  - **Right-click:** quick spell where you aim. Fire, Ice, Wind and Water fly (5 damage); Earth and Lightning strike the mob or ground you point at, up to 28 blocks away (7 damage).
  - **Hold 1 s, then release:** great spell, 2.5x the damage and 2.2x the size. 3 s cooldown. All amulets share one cooldown.
  - **While held:** Fire Resistance (Fire), Resistance (Ice), Jump Boost II (Wind), Water Breathing (Water), Haste (Earth), Speed (Lightning).
  - Your pets, dragons and clones are never hurt.
- **Shifter Ring** (`shifter_ring`) — Titan Shifter. Right-click to bite your hand and become a 9-block titan until you press **G** or its 200 HP run out. You need 9 blocks of free height.
  - **Left-click (hold to repeat):** punch, 18 damage up to 12 blocks away; breaks blocks where it lands.
  - **Right-click:** crystal fist smash, 40 damage in a 5.5-block radius and a crater. 5 s cooldown.
  - Your own hearts are safe inside. The body takes half damage, but the **nape** takes 2.5x. It heals 2 HP/s after 5 s without a hit.
  - Leaves break as you walk, small monsters get trampled, and falls do no damage. Items cannot be used while shifted.
  - **The catch:** the Sky Corps hunts you while you are a titan. A squad of 3 arrives after 10 s, then about every 45 s. They stop when you turn back, unless you hurt them. Creative players are ignored.
  - If the titan is beaten you drop out alive, weakened, and the ring rests for 30 s.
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
- [x] Six tameable elemental dragons
- [x] Dragon riding for players and Guild Mages
- [x] Tenroot and the Ascended Pale Empress
- [x] Titan shifting
- [x] Elemental amulets
- [x] Six elemental slimes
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

**Sky Corps Soldier** (`sky_corps`): sundalong may Vertical Gear at dalawang blade. 30 HP. Lumalabas nang 2-3 sa kapatagan, kagubatan, taiga at windswept hills.

- Titan lang ang tinutugis: kakabit ng cable, iikot sa likod, at hihiwa sa core. Gaganti sa iba kapag inatake.
- Kapag walang titan, mahilig silang lumipad: kakabit ng cable sa mga puno at bangin (hanggang 28 blocks), magpapalipat-lipat nang 3-6 beses, saka dadapo sa tuktok para magbantay. Iiwan agad ito kapag may titan o umatake sa kanila.
- Tinutugis din ang player na nag-titan (Shifter Ring), at batok ang hinihiwa. Umaalis ang tinawag na squad 20 segundo matapos mawalan ng tinutugis.

**Guild Mage** (`guild_mage`): salamangkerong villager na naka-asul na amerikana. 40 HP. Kaugali ng Shinobi: halimaw lang ang kalaban, at gaganti lang sa player kapag sinaktan.

- Bumibira ng random na elemento mula sa magic circle: **apoy** (sunog), **yelo** (bagal), **hangin** (tilapon), **tubig** (tulak), **lupa** (sibat mula sa ilalim) at **kidlat** (gulat). Hindi nauulit nang magkasunod.
- Hindi nadadamay ang mga hayop at villager. Bihirang lumabas sa forest, taiga at kapatagan.

**Pale Empress** (`pale_empress`): kalabang puting babae na lumilipad at may mahabang buhok. 200 HP, may boss bar. Napakabihirang lumabas sa gabi.

- Limang sunod-sunod na **itim na tungkod** (6 damage bawat isa, may bagal at hina).
- Humahaba ang **buhok** para hulihin, sakalin at ihagis ka. Tamaan siya ng 6 pataas na damage para mapabitaw.

**Tenroot** (`tenroot`): higanteng halimaw na ugat na may sampung buntot at iisang pulang mata. 400 HP, may boss bar. Napakabihirang lumabas sa gabi sa mga gubat.

- Itinataas ang sampung buntot saka sabay na ihahampas sa paligid (14 damage, 10 blocks).
- Nag-iipon ng **itim na bomba** sa bibig (hanggang 24 damage, 5 blocks). Hindi nakakasira ng blocks; ligtas ang nasa likod ng pader.
- Kapag nakita ito ng **Pale Empress** (48 blocks), igagapos niya ito at gagawing **higanteng puno**, saka kakainin ang bunga.

**Ascended Pale Empress**: ang Empress na nakakain ng bunga. 500 HP, gumagaling ng 2 HP bawat segundo, may ikatlong mata, at dumidilim ang langit.

- Tigsasampung bugso ng tatluhang tungkod, mas masakit na buhok, at itim na bola (hanggang 28 damage, 6 blocks). Kusa niyang hinahabol at kayang patayin ang warden, Wither, Ender Dragon at mga elemental dragon (pati ang napaamo na).
- Para mapigilan: patayin ang Empress habang gumagapos (makakawala ang Tenroot), o putulin ang puno (150 HP na lang) bago maubos ang bunga.

### Elemental dragons

Anim na dragon, magkakaiba ang katawan. **Neutral** silang lahat: payapa hanggang saktan mo. **Tameable** din: pakainin ng paboritong pagkain (1 sa 5 ang tsansa bawat pakain, hindi puwede habang galit).

| Dragon | Anyo | HP | Atake | Pagkain | Saan |
|---|---|---|---|---|---|
| **Fire** (`fire_dragon`) | wyvern | 200 | buga ng apoy, pagsisid | Blaze Rod | badlands, savanna, desert |
| **Wind** (`wind_dragon`) | mahabang dragon ng Silangan | 180 | bugso ng hangin, ipo-ipo | Breeze Rod | windswept hills, meadow, cherry grove |
| **Water** (`water_dragon`) | sea serpent | 200 | sinag ng tubig, kagat at hila pailalim | Nautilus Shell | mga ocean |
| **Earth** (`earth_dragon`) | reptilyang apat ang paa, hindi lumilipad | 260 | suwag, mga batong tulis | Golden Carrot | plains, forest, taiga |
| **Ice** (`ice_dragon`) | may kristal na pakpak at korona | 190 | bugang nagpapayelo, bumabagsak na yelo | Blue Ice | snowy plains, ice spikes, matataas na bundok |
| **Lightning** (`lightning_dragon`) | payat, apat ang pakpak | 150 | tatlong sugod na parang kidlat, tama ng kidlat | Amethyst Shard | windswept savanna, matataas na bundok |

- Ang na-tame ay sumusunod sa iyo at lumalaban sa kaaway mo. Sneak + right-click nang walang hawak para umupo o tumayo; pakainin para gumaling (20 HP).
- Bumababa ang lumilipad paminsan-minsan, o kapag hawak mo ang paborito nito.

**Pagsakay**: i-right-click ang sarili mong dragon nang walang hawak.

| Pindot | Gawa |
|---|---|
| W/A/S/D | lipad, langoy o takbo papunta sa tinitingnan |
| Space | pataas (Earth: talon; Water: talon palabas ng tubig habang pasulong) |
| **V** / **B** | una at ikalawang atake, papunta sa tinitingnan |
| Shift | bumaba; may Slow Falling kapag nasa ere |

- Sa mga sugod (Fire, Water, Lightning, Earth), ang dragon ang nagmamaneho hanggang matapos ang atake.
- Hindi nalulunod ang nakasakay sa Water, player man o mage; may 10 segundo pang hininga pagbaba. Tago muna ang espada ng Vertical Gear (G) bago sumakay.

**Guild Mage at dragon**: kapag nakakita ang mage ng ligaw na dragon (32 blocks), tatawagin niya ito at aalukin ng paborito nitong pagkain. Kapag napaamo, nakasakay na agad siya at magkasama silang lalaban. Hindi nila inaagaw ang dragon mo. Kapag namatay ang mage, ligaw ulit ang dragon at puwede mo nang paamuin.

### Elemental slimes

Anim na slime na kagaya ng vanilla: tumatalon, may tatlong laki, at nahahati sa kapareho nilang elemento. Kalaban silang lahat. Lumalabas sa ibabaw kapag madilim.

| Slime | Kapag tinamaan ka | Saan |
|---|---|---|
| **Fire** (`fire_slime`) | nasusunog ka; hindi ito tinatablan ng apoy | desert, savanna, badlands |
| **Ice** (`ice_slime`) | bumabagal at nagyeyelo ka | mga lugar na may niyebe |
| **Wind** (`wind_slime`) | tumatalsik ka; mas mataas ang talon nito | windswept hills, meadow |
| **Water** (`water_slime`) | natutulak ka; mabilis ito sa tubig | swamp, beach, river |
| **Earth** (`earth_slime`) | mas masakit; 1.5x ang HP pero mabagal | plains, forest |
| **Lightning** (`lightning_slime`) | tumatalon ang kidlat sa katabi mo (4 blocks) | stony peaks, jagged peaks |

- Ang maliliit ay hindi nananakit. Slimeball ang hulog nila, at minsan (12%) **elemental jelly** kapag player ang pumatay.

**Vertical Gear**: Titan Core sa gitna, piston sa itaas, lead sa magkabilang gilid, iron ingot sa apat na sulok.

**Elemental Amulets**: 2 string sa itaas na sulok, 3 gold ingot (itaas at magkabilang gilid), lapis lazuli sa ibaba, at ang elemento sa gitna: blaze rod (Fire), blue ice (Ice), breeze rod (Wind), nautilus shell (Water), emerald (Earth), amethyst shard (Lightning). Puwede ring kapalit ng elemento ang jelly mula sa kaparehong elemental slime.

**Shifter Ring**: Titan Core sa itaas na gitna, at gold ingot sa kaliwa, kanan at ibaba ng bakanteng gitna.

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
| Dusk Lance (`dusk_lance`) | Hawakan ang right-click: magsasalpukan ang dalawang talim ng kristal at magiging prism (puno sa 1.5s). Bitawan para pumutok ang manipis na lilang laser: 45 damage sa lahat ng nasa linya, 64 blocks, at butas na mga 3 blocks ang lapad. Mas mahina kapag maagang binitawan. Humihinto sa bedrock. 20s cooldown. |
| Spirit Bomb (`spirit_bomb`) | Hawakan ang right-click nang 5s habang iniipon sa itaas ang enerhiya ng paligid; kusa itong ihahagis sa tinitingnan. Mabagal itong babagsak, babaon sa lupa, saka sasabog (20 blocks ang hukay, 40 blocks ang pinsala). |
| Supernova (`supernova`) | Hawakan ang right-click nang 5s: nakataas ang isang kamay habang lumalaki ang araw; kusa itong ihahagis sa tinitingnan. Tinutunaw nito ang nadadaanan, babaon, liliit, saka sasabog: hukay na 100 blocks mula gitna at 30 ang lalim (5x ng Spirit Bomb), pero 150 damage lang sa gitna at 40 sa gilid. Ligtas ka at ang mga alaga, dragon at clone mo. Permanente ang sira at walang item drops. 90s cooldown. |
| Divine Repulsion (`divine_repulsion`) | Right-click: iipunin nang 0.6s ang pwersa, saka kakawala ang bilog na alon hanggang 14 blocks. Tinatangay ang bawat maabutan (40 damage, hanggang 113 sa mismong tabi), ibinabalik ang mga palaso at iba pang bala, at nag-iiwan ng mababaw na hukay (hindi natitinag ang obsidian, walang item drops). Ligtas ang mga alaga at clone mo. 8s cooldown. Gumagana sa kabilang kamay ng Twin Fang Kunai. |

## Mga teknik ng mata

Hindi tinatamaan ang mga alaga, dragon at clone mo, at walang cooldown kapag walang tinamaan.

| Item | Takbo |
|---|---|
| Gravity Tomb (`gravity_tomb`) | Right-click sa target hanggang 24 blocks: itim na bola ang lilipad sa langit, hihigupin ang target, ang mga katabi nito at ang lupa sa paligid (10 blocks), saka mabubuo ang buwan mula sa mismong lupang iyon. 30 damage sa pagsara at nakakulong sila sa loob. Hindi natitinag ang bedrock at mga lalagyan gaya ng chest. 15s cooldown. **Sa Ascended Pale Empress**: doble ang laki (20 blocks), maseselyo siya kahit puno ang HP, at aakyat ang buwan hanggang maging permanenteng **pangalawang buwan** sa gabi ng Overworld. Sa paanan mo mapupunta ang drops at XP niya. |
| Kamui Shard (`kamui_shard`) | Right-click sa mob hanggang 16 blocks: pipilipitin ang espasyo at hihigupin siya sa ibang dimensyon (walang drops). Hindi tinatablan ang mga player. 7.5s cooldown. |
| Shadowflame Brand (`shadowflame_brand`) | Right-click sa target o sa lupa hanggang 20 blocks: sisiklab doon ang itim na apoy. Balot ang buong katawan nang 5s (3 damage bawat segundo), kumakalat sa kahoy, at bumabalik sa dati ang lupa pagkatapos. 3.5s cooldown. |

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
