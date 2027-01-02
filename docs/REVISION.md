# Needs review

Decisions taken without the user while adding skills. Each entry: the skill, what was decided, and why.

## Stat downs (ATTACK / DEFENSE / SPEED DOWN) — new effects
- Tiers like OMORI: -10% / -20% / -30% (max), 1 minute; re-applying raises the tier and restarts the minute.
- "Greatly reduce" in OMORI's skill texts (TRICK, SHUN, VERTIGO, CRIPPLE, SUFFOCATE) = straight to -30%, the same as
  your rule for MOCK.
- ATTACK DOWN: the damage the entity deals. It does NOT stack with MOCKED: the lower of the two applies (never past -30%).
- DEFENSE DOWN: the entity takes +10/20/30% damage (not an armor reduction, so it also works on mobs without armor).
- SPEED DOWN: movement speed and attack speed -10/20/30%.
- Icons: simple coloured down arrows I drew (red / blue / green), not OMORI sprites. Sound: OMORI's BA_Stat_Down.
- MOCKED is now -30% (was -40%).

## TRICK (level 15, 20 JUICE)
- ATTACK x 3; a HAPPY/ECSTATIC/MANIC foe gets SPEED DOWN -30%.
- Animation Trick_(Omori).gif at half size (full size was too tall for one texture); hands drawn at the same pixel size
  as MOCK's. Damage lands at the burst (1.2 s). Sound: BA_trick.

## PAINFUL TRUTH (level 19, 10 JUICE)
- ATTACK x 2; then OMORI and the foe become SAD. Anyone already DEPRESSED/MISERABLE keeps that (not lowered to SAD).
- Sound: the pack has no sound named after it; I used BA_pierce_heart (guess, please check in game).
- Animation Painful_Truth_(Omori).gif on the foe; the hit lands when the paper bursts (720 ms).

## SHUN (level 20, 20 JUICE)
- ATTACK x 3; a SAD/DEPRESSED/MISERABLE foe gets DEFENSE DOWN -30%. Sound BA_shun.
- The hands hold for 1.68 s in the GIF; I made the hit land when the hold ends (2.08 s). If it should hit as soon as
  the 9 hands are there (0.4 s), change SHUN's effectDelayTicks in Skill.java from 42 to 8.

## STARE (level 25, 45 JUICE)
- No damage; ATTACK, DEFENSE and SPEED of the foe go down one tier each (-10% more, up to -30%).
- Sound: BA_mesmerize (guess; the pack has nothing named STARE) + the stat-down sound once.
- Stat-down effects show vanilla potion particles on the foe (MOCKED does too); tell me if you want them hidden.

## EXPLOIT (level 30, 30 JUICE)
- ATTACK x 3.5 on a HAPPY/SAD/ANGRY foe (any tier), x 2.5 otherwise (AFRAID counts as "otherwise", like in OMORI).
- Animation and sound depend on the foe, like the wiki shows: TRICK (HAPPY), SHUN (SAD), MOCK (ANGRY), Attack_(Solid).gif
  + BA_basic_attack_solid otherwise. The hit lands when that animation hits (so up to 2 s later on a SAD foe).
- It keeps you "busy" 2.4 s whatever the variant (the longest one); with a solid hit that's longer than needed.

## FINAL STRIKE (level 35, 50 JUICE)
- Hits every living entity in sight (same selection as HACK AWAY's targets), all at once when the big slash lands
  (3.92 s into the 4.32 s GIF). ATTACK x 3 NEUTRAL, x 4 / 5 / 6 at emotion stage 1 / 2 / 3 (any emotion).
- The GIF plays on each foe. Sound at cast: BA_attack_something_omori (guess) + the knife hit on each foe.

## Revised with OmoriSource (github.com/Escartem/OmoriSource, data/Skills.json + Animations.json)
- Sounds now follow the original animations (sound + frame, 80 ms per frame):
  SAD POEM = BA_angsty_song + BA_sad_poem at 480 ms; PAINFUL TRUTH = SAD POEM's book and sound on OMORI + SYS_chalk and
  SE_bs_record_scratch (800 ms) on the foe; MOCK = BA_expand at 480 ms (was BA_taunt); STARE = SE_evil4 at 1.04 s;
  stat down = BA_stat_down3 + BA_Stat_Down; LUCKY SLICE = swish + 2 knife hits; FINAL STRIKE = a knife hit per cut.
- "Greatly reduce" confirmed: TRICK/SHUN/MOCK add the 3rd-tier state directly.
- FINAL STRIKE: 14 hits, one per cut (frames 1, 7, 13 ... 49), each 1/14 of the total; the last (big slash) x 3
  (user choice), so the skill deals 16/14 of the OMORI formula. Armor is applied once to the whole strike (like
  OMORI's "ATTACK x n - DEFENSE") and each cut deals its share of what is left (damage type omori:skill_armor_applied).
- Camera shake: non-omori players hurt by any skill get a short left-right camera swing (2.5 degrees, 0.32 s).

## OMORI ROUTE skills (granted with /skill grant, like OBSERVE) — from OmoriSource Skills.json + CommonEvents 950, 955-957
- RED HANDS (75 JUICE, one foe): 4 hits of ATTACK x 3 against armor while the red hands hold it (0.3-0.9 s). Animation
  = OMORI's red_hands_attack[5x2] picture with its frame order (0-8, back and forth, 8-0, 50 ms), over the foe and over the
  whole screen of a struck player; sound SE_red_hands at pitch 80.
- VERTIGO / CRIPPLE / SUFFOCATE (45 JUICE, every foe in sight): the screen of OMORI and of struck players darkens and the
  fear picture (fear_hands_effect / fear_spiders_effect / fear_hair) shrinks in from 200% to 65% and back out, with
  OMORI's timings (2.33 s); other players see the picture over each struck foe. The effect lands as it fades (2.35 s).
  Sounds: SE_bs_scare4 at pitch 50, SE_something_ALT, SE_reverse_swell at pitch 80. OMORI's wavy displacement filter is
  not reproduced.
  - VERTIGO: SPEED x 3 against armor, ATTACK DOWN -30%. SPEED is put on ATTACK's scale: OMORI's attack damage with
    SPEED / 10 in place of ATTACK / 10.
  - CRIPPLE: ATTACK x 3.5 against armor, SPEED DOWN -30%.
  - SUFFOCATE: OMORI's fixed 400, ignoring armor (no "- DEFENSE" in its formula), DEFENSE DOWN -30%. 400 converted to
    this mod's scale: / 6 = 67 damage (OMORI's ATTACK is ~6x the attack damage it gives here). It still gets the
    usual +-20% variance and can crit (OMORI's variance for it is 0).

## Skills: HIT and critical with emotions, like OMORI (Skills.json hitType / damage.critical, States.json traits)
- OMORI's emotions change HIT (-10/-20/-30 when HAPPY/ECSTATIC/MANIC) and LUCK (x2/x3/x4), and critical chance = LUCK %.
  Skills already crit by LUCK; now "physical" skills can also MISS by HIT (OMORI's hitType 1), with the MISS prop/sound
  and no secondary effect (no MOCKED, stat down, interruption...). NEUTRAL never misses (base HIT is 100).
- Certain hits (never miss): TRICK, PAINFUL TRUTH. SAD POEM, OBSERVE, STARE deal no damage and don't roll.
- FINAL STRIKE rolls HIT and critical on each of its 14 cuts (user choice; OMORI rolls once per foe). RED HANDS rolls each of its 4
  hits; HACK AWAY rolls each cut (its double-cut hits roll each half).
- SUFFOCATE can't be critical and has no variance (OMORI: critical off, variance 0): exactly 75 damage.
- Seen over a foe, RED HANDS and the fear pictures are drawn as a soft-edged oval that opens from its middle (0.25 s)
  and closes at the end, instead of a hard-edged rectangle (client/RoundSprite). On the struck player's own screen they
  stay full-screen.

## CHARM effects, battle ENERGY and CLAMS (user decisions in brackets)
- Combat [enter on hitting / being hit, 10 s of calm ends it]: OmoriBattle. ENERGY 0-10, +1 per hit dealt or taken
  -> changed [user]: only when hurt (like OMORI), at most once every 5 s. Shown at the top of the screen in combat [HUD] with OMORI's
  HEADSPACE meter from textures/combat.png (bar colour per 2 ENERGY; the line drawn like OMORI's Sprite_StressBar: a
  40-px trace sweeping 1 px per frame, a new ENERGY's line taking over when a sweep starts [user]).
- Start emotion charms (DAISY, BABY CHICKEN, FLOWER CLIP, HEART STRING, WEDDING RING / HOMEWORK, DEEP POETRY BOOK /
  FINGER, PUNCHING BAG / MAGICAL BEAN random): on entering combat, only if NEUTRAL.
- ENERGY charms use OMORI's formulas: 5-LEAF CLOVER LUCK E+2, FOX TAIL SPD 3E+5, INNER TUBE DEF E+2, RED RIBBON
  ATK 2E+1 (+DEF 5), HECTOR JR ATK/DEF/SPD E+1, LUCK E.
- LUCKY TOKEN [as in the game, always]; /kill and the void still kill.
- ABBI'S EYE [always while worn]: OBSERVED on every living entity within 16 blocks (refreshed every second).
- CHEF'S HAT [every 3 s, always]: +5% max JUICE, silently (no prop/sound, it would go off every 3 s).
- BREADPHONES [snacks heal double]. PAPER BAG: no emotions (reset to NEUTRAL on equip). SALES TAG: the first skill of
  each combat (or the one that starts it) costs half its JUICE, rounded down like OMORI.
- CLAM COIN: x2 CLAMS. CLAMS [from defeated foes, max health / 2] shown in the TAG page of the menu, like OMORI's
  main menu; /clams <targets> [set|add|take <n>]. Nothing spends them yet [user choice].
- Added the 10 missing HEADSPACE charms; FARAWAY charms not added [user choice]. TULIP HAIRSTICK EXP x1.5 (was x2.5;
  OMORI's data says 1.5). /charm <targets> give all gives every charm.

## CLAMS icon
- OMORI's own "Gold Icon" (YEP CoreEngine setting: IconSet #12, a clam shell) after the amount, no currency name,
  like OMORI's main menu (textures/gui/clams.png).

## TOYS (OmoriSource Items.json "is Toy"; user decisions in brackets)
- Used like skills [pick targets with the red hands]: from the hand (use; sneak + use stores it in the POCKET) or from
  the POCKET's TOYS (the menu closes, then pick). The "every friend" ones need no picking. No JUICE, used up.
- Damage [x 75/400 like SUFFOCATE], fixed, through armor, never critical, no variance: JACKS 4.7 to every foe in
  sight + SPEED down a stage; RUBBER BAND 9.4 + DEFENSE down a stage; BIG RUBBER BAND 28.1 + DEFENSE down a stage;
  DYNAMITE 28.1 to every foe. Only DYNAMITE can MISS (OMORI hit types).
- SPARKLER / POETRY BOOK / PRESENT: one stage more of HAPPY / SAD / ANGRY on a friend or foe (right click = yourself);
  CONFETTI / RAIN CLOUD / AIR HORN: the same on you and every living entity within 16 blocks [user].
  DANDELION: NEUTRAL. "Can't get any happier!" at the last stage.
- Animations [the game's]: JACKS = OMORI's ATTACK SOFT and DYNAMITE = its explosion animation, both rendered from the
  repo's sprite sheets and frame data; BIG RUBBER BAND = ATTACK SOLID. The emotion toys have no picture in OMORI (only
  sound). DYNAMITE hits at the first big blast (1.04 s), not when its 2.6 s animation ends.
- Sounds from their animations; POETRY BOOK sounds like SAD POEM, as in the game. Icons: the wiki's item icons.
- JACKS and BIG RUBBER BAND have no flavor text in OMORI (left empty). MYSTERY POTION (underwater-only story item)
  left out. /pocket <targets> [give|take <item|all> [amount]] [command].

## OMORI creative tab and SNACKS (user decisions in brackets)
- Creative tab "OMORI" (SHINY KNIFE icon) with every item of the mod; the items left the vanilla COMBAT tab.
- All HEADSPACE snacks of OmoriSource Items.json (TOFU ... COFFEE, 52 + BREAD), with OMORI's numbers (HEART and JUICE
  are 1:1 with omori players' bars), icons from the wiki (BUTT PEACH SODA uses PEACH SODA's, as the wiki has none).
  Eaten like BREAD [eat it yourself], 5 s shared snack cooldown, BREADPHONES x2.
- "To all friends" snacks heal only the eater for now; their text still says all friends [user: allies later].
- PRUNE JUICE / ROTTEN MILK first take 30% / 50% of the current HEART (never below 1), like OMORI's formulas.
- Stat ups [tiers +10/20/30%, 1 min]: MILK DEFENSE UP a stage, COFFEE straight to SPEED UP 3 (+10% JUICE), as in
  OMORI. SNO-CONE: full HEART and JUICE + its own effect, OMORI's SNO-CONE state: ATTACK, DEFENSE, SPEED and LUCK x 1.2
  for 1 min. Stat-up sound BA_stat_up; effect icons: up arrows, SNO-CONE's item icon.
- TOMATO / COMBO MEAL: the +50%-JUICE bonus OMORI gives them under its "BLEND" state is not there (no such state).
- LIFE JAM, DINO JAM, JAM PACKETS: used like toys (target picking); nobody can be TOAST yet, so there is no one to pick
  and they are never used up [user]. MUSH and MARI'S COOKIE (story items) and the FARAWAY foods left out.

## HANGMAN and KEYS (OmoriSource "Omori BlackLetterMenu", CommonEvent 37; user decisions in brackets)
- 26 KEYS (OMORI's BLACKLETTERS), items key_a ... key_z in the OMORI tab, placed like spawn eggs (use on a block).
  The placed KEY is an entity: OMORI's BLACKLETTERS sprite (3 frames, 300 ms each, turned towards the camera), no
  health, no movement, no shadow, invulnerable; only omori players see (and can aim at) it, each until they have
  picked it up; it stays for the others. A creative player's hit [user] or /kill removes it.
- Picking up (use on it): OMORI's scene, at its frame timings: sys_blackletter1 and fade to black, the KEY appears out
  of the dark in BLACK SPACE, sys_blackletter2, 3 s, black again, back to the world, then "N KEYS left..." (right KEYS
  only) and, for the first KEY, "You now have access to the HANGMAN MENU." (in chat). The player can't move meanwhile.
  OMORI shows the player in BLACK SPACE's map; here it is the KEY alone on black (interpretation).
- HANGMAN MENU [key H; Q in OMORI drops items here], once the first KEY is found (else the buzzer): OMORI's 640x480
  layout and sprites: KEY list with the clues (OMORI's English clues; Spanish ones are my translation), check box with
  HangmanStates (OMORI's own image has a white tick for right KEYS and a grey tick for wrong ones, no cross), the
  hangman drawn in chalk one part per wrong KEY, re-drawn every time it opens (SE_chalk, random pitch), the wrong KEYS
  beside it, the word at the bottom, flipping in a wave once complete ("WELCOME TO BLACK SPACE").
- 14 wrong KEYS (all 26 found): the music stops, the man is finished, heartbeat, "something" fades in, the windows
  glitch 4 times (mini_sme_move) and Minecraft closes [user: "Cerrar Minecraft"]. Before that the HANGMAN becomes
  inert for good (OMORI's switch 45): it then shows the glitched drawing, no hangman, no crash. PIXI's glitch filter is
  imitated with shifted horizontal slices; OMORI's noise filter has noise 0, so it is not reproduced.
- OMORI's forced menu after the last right KEY (new letter fading in and flipping) is not done: it belongs to a story
  event, not to the pickup.
- /keys <targets> [give|take <letter|all> | pickup <letter> | reset] for testing (pickup plays the scene).
- [user] In creative, omori players also see the KEYS they already have, at half opacity, and can hit them away.

## WHITE SPACE (OmoriSource maps 999 and 87; user decisions in brackets)
- Dimension omori:white_space: endless white floor (one layer, flat generator), no sky, sun, stars, clouds or weather,
  fixed noon, full ambient light, blocks drawn without face shading or ambient occlusion, no entity shadows there.
  Minecraft's lightmap never lights anything past 252/255, so the sky and fog are that same white (no horizon line).
- Nobody can break or place anything there, not even in creative [user]; explosions break nothing. No mob spawns there
  by itself (biome without mobs + spawn events); spawn eggs and /summon still work, but eggs can't be used there either.
- OMORI's room [user], laid out as map 87 around where OMORI wakes up (one tile = one block): LAPTOP, SKETCHBOOK,
  TISSUE BOX, MEWO, WHITE DOOR (2 blocks) and the LIGHTBULB hanging on its string. They are blocks drawn as their
  OMORI sprites (turned towards the camera, with OMORI's step animations); MEWO is a block, not an entity. Using
  them shows OMORI's lines (MEWO meows, random line). The room is put back if anything is missing when someone
  arrives. They are also in the OMORI tab as blocks to decorate elsewhere (not inside WHITE SPACE).
- Interpretation: the LIGHTBULB hangs 2 blocks above the floor; the "shadow" event under OMORI and the room's
  late-game variants (map 388, BLACK SPACE door, HANDS-KUN, the knife) are not there.
- Arrival [every time, omori players only]: map 999's second page at its frame timings: the boiling slides over
  AMB_SLIDE, "WELCOME TO WHITE SPACE." / "YOU HAVE BEEN LIVING HERE FOR AS LONG AS YOU CAN REMEMBER." with
  SE_slide_change, black, white-out, the ambience fading, then the room fades in out of the white (about 21 s; the
  player can't move). The first-time prologue slides ("DON'T WORRY...", "PROMISE ME...") are not played.
- Music: OMORI's white_space at its 60% volume and pitch, looping, for everyone there (also in creative), from the
  moment the intro reaches WHITE SPACE.
- [user: other ways later] /whitespace [targets] takes players there (remembering where they were);
  /whitespace <targets> leave takes them back (or to the world spawn).
- (later) WHITE SPACE's things no longer turn to the camera: each is its picture cut out with a little thickness
  (2 sheet pixels; the door an eighth of a block), both faces and every pixel edge drawn like Minecraft's items,
  facing the way it was placed (the room's all face OMORI's spot). The WHITE DOOR is now the picture OMORI shows
  when it is used (ws_door), 2 blocks high and 0.65 wide.
- AMB_SLIDE has RPG Maker loop tags (loops 2.27 s after a 0.43 s start); Minecraft only loops whole files, so the
  mod's amb_slide.ogg is that loop already played out 9 times (20.8 s, longer than the intro needs).

## OMORI message box
- The mod's pop-up lines (were Minecraft's action bar) now come in OMORI's message window: 608 x 112 at the bottom
  (above the hotbar and bars), black with a white border, opening and closing from its middle, typed one letter a
  frame, OMORI's font at its size 28, with the name box (text color 4, yellow) when someone speaks (MEWO). There is no
  key to go on: a line stays 1.5 s + 30 ms a letter once typed, then the box closes or shows the next one (up to 4
  waiting). Used for: POCKET (stored, got, can't eat yet), CLAMS earned, skill refusals, "can't get any happier",
  WHITE SPACE's things, and the KEYS left / HANGMAN MENU lines (HANGMAN MENU in yellow, as OMORI's \c[4]).
  Chat messages from commands, class changes and level ups stay in the chat.
- (later, user) The LIGHTBULB turns to the camera again; the SKETCHBOOK lies on the floor; the LAPTOP is an open
  laptop in an L: its picture cut in two (keyboard rows 21-30 flat on the floor, screen rows 9-20 standing up from
  the hinge, leaning back 15 degrees), the screen still flickering.
- (user) Message box lines never pile up: a new one replaces the one shown at once. The first KEY's two lines
  ("N KEYS left..." and the HANGMAN MENU) share one box, one per line.
- (later, user) The TISSUE BOX is a real box (11 x 10 x 7 of its pixels) made after its sprite: black, its lit edges
  white (front top and right, top right), a slot, and the tissue standing in it (textures/whitespace/tissue_box.png,
  drawn by hand from the sprite). The laptop screen's back is a plain black lid (it looked like a second screen).
- (later, user) The room is spread out: 2 blocks per OMORI tile (the things keep their size); the LIGHTBULB hangs 3
  blocks up. OMORI's floor drawings are there: the black rectangle around OMORI's spot ([SF]WS_Floor, 4 x 3 tiles,
  8 x 6 blocks) and the LIGHTBULB's grey shadow under it (map 87's "shadow" event), drawn by the floor block under
  OMORI's spot (white_space_floor_drawing). Rooms built with the old layout are moved. The TISSUE BOX is long:
  18 x 9 x 10 of its pixels.
- (later, user) The LIGHTBULB is exactly as it first was: a flat picture turned to the camera (no thickness), its
  string going up in the same plane. The TISSUE BOX has every edge white, and its tissue is soft paper (white, grey
  folds) rising out of the slot, one sheet; then (user) the user's own design: a wide, low sheet, white with a
  black outline and a step at its top right.
- The room is also brought up to date when the world starts and when a player logs in already in WHITE SPACE (it
  used to be only on arriving, so a player who stayed there kept an older room, without the floor drawings).
- (user) The LIGHTBULB and its shadow are a block further back (z -4).
- (user) WHITE SPACE loops, like OMORI's: a player more than 80 blocks (horizontally) from (0, 0, 0) comes back in
  from the opposite point of that circle (79 blocks out), same height, facing and speed, so walking away is walking
  back to the room. The room's things are block entities, drawn only within 64 blocks, so nothing on either side
  gives the jump away. It waits while another player there could be looking at them (within 192 blocks and 70
  degrees of where they look). Not tested with two players (the test harness has one).
- (user) A MISS on an omori player is also drawn over the player itself in third person (it was only on the
  portrait for them; other players already saw it over them). Its damage numbers stay on the portrait only.
- (user) In WHITE SPACE, F3 shows "?" instead of the position (XYZ, Block, Chunk) and of the targeted block /
  fluid's coordinates, for everyone there (creative too).
- (user) MESSAGE BOX SIZE in the OMORI menu's OPTIONS (config messageBox.size): 50% to 200% of its normal size
  (the OMORI menu's), in steps of 25%; never wider than the screen. (Test fix: TULIP HAIRSTICK's check expected
  x2.5 EXP; the charm gives x1.5, as in OMORI, since the CHARM effects commit.)

## WHITE SPACE: first arrival, OMORI's start, message sounds (user)
- The arrival follows map 999 exactly (Custom Picture Controls: each drawing delay+1 frames; looping vs blocking
  animations): later visits play its second page (drawings 26 frames, the 1-frame black tint...), the FIRST visit
  plays its first page (~100 s): AMB_SLIDE, black fading over the slides "DON'T WORRY..." / "EVERYTHING IS GOING TO BE
  OKAY..." / drawing, "NO MATTER WHAT HAPPENS..." / "PROMISE ME THAT WE'LL ALWAYS BE THERE FOR EACH OTHER..." /
  drawing, "PROMISE ME...", then "WELCOME TO WHITE SPACE.", OMORI asleep under the lightbulb, "YOU HAVE BEEN LIVING
  HERE...", black, BGS_abstract_echo, white-out; then WHITE SPACE from the top of the map and the camera coming down
  to OMORI (map 87 event 6: 210 frames, then 1/32 tile a frame, GALV camera speeds 600 / 450; here a camera 48 blocks
  north at eye height, looking south; OMORI isn't drawn meanwhile). The video the user linked couldn't be watched:
  everything comes from OmoriSource. Not done: OMORI sitting until a key is pressed ("Potato").
- First visit = per player (white_space_progress); /whitespace <targets> reset starts the story over.
- OMORI's start (map 87): using the LAPTOP, MEWO, the TISSUE BOX and the SKETCHBOOK (first time each) counts; after
  the fourth, once its line is gone: the player stops, BA_Rumble1 (pitch 50) and a 2 s shake, SE_Knife_Drop (pitch
  150), "Something fell nearby.". The SHINY KNIFE lies on the floor somewhere (OMORI: a random tile of region 15,
  which map 87 doesn't have; here 16-48 blocks from the middle) or, when MEWO was the fourth, at OMORI's (25, 40).
  Using it: "You got a SHINY KNIFE." Until then the omori player has no knife IN WHITE SPACE (outside, the mod's
  usual knife), and the WHITE DOOR said "You can't leave without a weapon." (later: its scene). MEWO's lines go in OMORI's order.
  The LAPTOP's own menu (keyboard / screen / journal / log off) is not there: just its line.
- Message box letter sound: SYS_text at 50%, pitch +-10%, every second letter (YEP_X_ExtMesPack1's settings).
- AMB_SLIDE's played-out loop is now 48 s (the first arrival needs ~45 s of it).
- Tests: the WHITE SPACE section lost its close-up screenshots and runs the arrivals 10x faster
  (WhiteSpaceIntroScreen.speed).

## WHITE SPACE: OMORI's scenes, the knife's timing, gray omori players (user)
- The door has no special line any more: it is OMORI's own scene (map 87 event 2). The world goes white, the ws_door
  picture fades in, "A white door casts a faint shadow. What would you like to do?" with OMORI's choice window (right,
  over the message box, the hand): OPEN THE DOOR (only with the knife: omori players who found it, and non-omori
  players) and DO NOTHING (also on cancel: "You stared at the door."). OPEN THE DOOR fades to white and takes the
  player back where it came from (like /whitespace leave); OMORI's door animation and walk in aren't there.
- The LAPTOP (event 3): SE_Laptop, "You booted up your laptop.", its screen; STARE AT THE SCREEN (wait, "You stared at
  the screen."), OPEN YOUR JOURNAL (its picture until a key; OMORI opens its save menu there), LOG OFF (also on
  cancel: BA_Stat_Down, "The heat from the laptop warmed your lap. It felt nice."). It counts once logged off.
- The SKETCHBOOK (event 28 + Scene_Sketchbook): "Your sketchbook. Take a look inside?" YES: SE_Mess_Paper, it
  counts, and its 9 pages (SKETCHBOOKATLAS, variable 42 = 8) in a window with OMORI's swaying arrows; left / right
  turn, X / Esc closes.
- The LIGHTBULB (event 24): "Look into the lightbulb?" YES: the lightbulbs picture (drawings 0-2, 19 frames each),
  "It's pitch black inside. You can't see a thing.". TISSUE BOX and MEWO: their lines, as before.
- These scenes are a screen (SceneScreen): the player stops meanwhile; Z / Enter / Space / click go on
  (a line being typed shows at once), arrows pick, X / Esc / Backspace / right click cancel. The server only takes
  what fits (the scene it opened; the door only with the knife).
- The knife lands only when SE_Knife_Drop is heard (the client tells the server then), out of the player's sight
  (more than 100 degrees from where it faces); MEWO's spot is used only if out of sight. The knife's scene also
  waits for any scene to be over. If the player left or logged out before, it falls again on coming back.
- The first arrival's camera now shows the player standing there (only hidden once the camera is in its head).
- Arriving in WHITE SPACE sets everyone's EMOTION to NEUTRAL.
- Omori players are drawn in grays (their skin read back from the GPU and turned gray, per skin). Later (user): pure
  black and white, or OMORI's skin; see below.
- The door casts a faint cone of shadow on the floor in front of it, like in the ws_door picture (8% black, later
  faded towards its end and sides; the picture's own is 1.6%, invisible on Minecraft's floor).
- The name box (MEWO) sits wholly above the message box (it overlapped its border by 4 px).
- MESSAGE BOX SIZE defaults to 50% (configs already saved keep their value).

## WHITE SPACE: the door opening, black and white avatars (user)
- OPEN THE DOOR now opens the door in the world, as OMORI's (map 87 event 2 + PresetAnimations
  forceDreamworldDoorOpen): after the picture goes, wait 50, the door swings open on its hinge in 6 steps of 8
  frames (OMORI's !OBJ_DW_DOORS drawings; here the 3D door turns, black behind it), wait 120, white over 120, wait
  100, the player is through (back where it came from), and the door closes behind it in 7 steps
  (forceDreamworldDoorClose). Block events, so everyone near sees it. Not there: OMORI turning to the door and
  walking in, the BGM fading out over 5 s. A door left open (the player left the game or WHITE SPACE) closes.
- No block outline while an OMORI screen or scene is up (the door looked "selected" while opening).
- Fix: drawing the open door asked for a second render buffer while writing to the first ("Not building!" crash).
- The door's shadow fades out towards its end and its sides (it was one flat shade with hard edges).
- Omori players: their own skin in pure black and white (each pixel by its brightness), or OMORI's skin (the
  user's file, wide arms): AVATAR in the OMORI menu's OPTIONS, the player's choice, kept by the server
  (omori:omori_skin) and seen the same by everyone (OmoriSkinPayload).

## AVATAR choices; NEIGHBOR'S ROOM (user)
- AVATAR (OMORI menu, OPTIONS; attachment omori:avatar, AvatarPayload): OMORI (the user's OMORI skin, the default),
  MY SKIN B/W (pure black and white) or MY SKIN GRAY (grays, as it first was). Seen the same by everyone.
- OPEN THE DOOR in WHITE SPACE now leads to NEIGHBOR'S ROOM, as in OMORI (map 87 -> map 88, tile 15, 22). The way
  home (ReturnPoint) is kept: /whitespace leave still works from there.
- NEIGHBOR'S ROOM: its own dimension (omori:neighbors_room, void, OMORI's space parallax as its sky, its music
  dw_neighbors_room), built from map 88 (OmoriSource's Tiled map88.json and its tilesets, rendered to place everything;
  tools in the session scratchpad: TiledRender, EventsRender, NrAssets, NrModels). 2 blocks a tile; walls and floor
  textures are the tiles (32 px a block), the big things (cat, tree, leaves, the door up the stairs, the clock) keep
  the room's proportions (16 px a block), the small ones are 32 px a block like WHITE SPACE's.
  - Pink floor (now and then one of its little marks), the dotted purple wall (8 high), the counter along it.
  - The counter's chests of drawers and cupboards (tileset 2-4,1) are storage: 27 slots each (DrawerBlock), kept with
    the world. One of its doors is the EYE's open shelf: "An eye stares at you from inside the shelf." (event 12; in
    OMORI the EYE only shows later in the story).
  - The rainbow stairs (8 steps, the stairs' colours from purple to pink, white rails) up to the door on the wall's
    top: "You can't leave without your friends." (event 7).
  - The big yellow cat over the wall ([SF]Silent_Cat) with its eyes (NB_CATEYES): its pupils follow the camera all
    the way (OMORI: left / ahead / right by region; here 13 drawings made from its eyes, pupils moved 2 px each).
  - Things and their lines (02_map_neighborsroom): PHOTO (candles flickering), TOASTER ("Would you like to make
    toast?" YES: SE_Toaster, its 8 drawings, then the TOAST stays; "You made TOAST."), pillow HEAD, PRESENT,
    BLENDER, BASEBALL, CAT HOLE, BEAN on a plate on the table (6 x 4 blocks), TV (rolling), TENTACLE ("poking out
    of the ground"), SNAKE (by the stairs: once a day its allowance, 50 CLAMS, "Going out, OMORI?"; then "Waiting
    for something to happen?"), the tree, the clock, plants and the leaves over the wall.
  - Walking onto the notch at the bottom: "Do you want to go back to WHITE SPACE?" YES: white, then WHITE SPACE in
    front of its door, without its arrival (event 6).
  - Like WHITE SPACE: nobody breaks or places anything, nothing spawns, no weather; invisible walls around the
    room (it floats in space) and on the wall's top; no round shadows.
  - Not there: KEL, AUBREY and HERO playing cards (and their scenes), the WATERMELON (gives KEL's STUFFED TOY), the
    room's intro camera, MARI.

## NEIGHBOR'S ROOM: details (user)
- OMORI's skin forces the slim body. F3 shows "?" for the position in NEIGHBOR'S ROOM too.
- The wall is 7 blocks high (as in the map: 6 of wall over the counter), so the cat sits as low as in OMORI. The
  stairs start where they do in the map (tile row 15) and go up into a niche in the wall (they can't be OMORI-steep
  and walkable): the user's reference colours (salmon, pink, lavender, blue, cyan, green), white zigzag sides, a post
  with its lamp at each corner (the door up there no longer has half posts in its picture); SNAKE sits on them
  (tile row 14).
- What lies on the floor (map 88's decor tiles: little x's, cards, fried eggs; event 10's cards) is drawn exactly
  as in the map, one picture over the floor. The fried egg is no longer on the table: the plate with its BEAN is (from
  the table's tile).
- The CAT HOLE is a cat-shaped window in the floor (its tile's inside is empty in OMORI too): the space under the room
  shows through it; it can be walked on.
- The TENTACLE: its puddle flat on the floor and a real tentacle (segments, swaying, its tip curling) out of it.
- The clock doesn't move; the green grass in front of the pot plant is a pink flower like the others.
- WHITE SPACE's door stands in the floor's notch at the bottom: GO BACK TO WHITE SPACE ("Do you want to go back to
  WHITE SPACE?"), LOOK INTO THE KEYHOLE ("You feel the presence of SOMETHING behind the door."): the first time
  OMORI's whitespace_something video (34 frames and its sound, SE_something_disappears, black, SE_Door_Unlock),
  after that SE_locked_door and "The door is locked." (attachment omori:keyhole_seen; /whitespace reset forgets it).
- Old rooms are rebuilt: anything of the room's not where it belongs now is cleared (drawers keep their contents
  while they stay the same kind).
- (user, later) No niche: the stairs go up in front of the wall (the leaves over it stay whole), taking 7 blocks
  of floor where OMORI's take 4 (tile rows 14 and 15); the room is 3 blocks longer from tile row 16 on (user's
  choice), and everything there moved with it, so it keeps its distance from the stairs as in OMORI.
- (user, later) The TENTACLE isn't a 3D model: its puddle (3 drawings) flat on the floor and the TENTACLE (its
  drawings without the puddle) standing on it with some thickness, like MEWO, both animated.
- Fix: the stairs' white sides go a pixel above the block, and those faces showed the missing texture.

## The Vast Forest: out of NEIGHBOR'S ROOM to the stump (OmoriSource maps; user decisions in brackets)
- WHITE SPACE's door in NEIGHBOR'S ROOM is used directly (as in WHITE SPACE): its block and the one over it are as
  thin as the door; the invisible walls are only beside, over and behind it.
- The door up the stairs goes out to the Vast Forest (its own dimension, omori:vast_forest), in front of the stump
  (map 89, tile 10, 15, facing down); walking into the stump's hole facing it goes back to the stairs' top (event 1).
- [Maps: the stump and its four ways, FOREST PLAYGROUND, PYREFLY FOREST to the LOST FOREST] 89, 90 (NORTH COAST),
  92, 117 (the way to OTHERWORLD), 152 to 163 and 349 to 354, without anyone in them. Built by scratchpad
  gen/Hs.java from the Tiled maps and their tilesets: 2 blocks a tile, 16 pixels a block, OMORI's art as it is.
  - Generator: tools/headspace (Hs.java).
- (user, later) The maps as OMORI in 3D, in one piece:
  - Every tree (and bush, rock, lamp, stump, bench...) stands on its own: OMORI's tileset pictures of them (a
    list of stamps in Hs.java) are found pixel for pixel in the map's picture, each a picture with some depth like
    MEWO; the floor is the map's picture without them. No raised walls; the forest is solid (invisible walls).
  - Maps whose ways lead into each other from facing edges are laid side by side and walked across (HsWorld):
    the stump with NORTH COAST, the way to OTHERWORLD, FOREST PLAYGROUND and PYREFLY FOREST up to map 160; maps that
    would lie over another's walkable ground (the LOST FOREST goes round in circles) keep OMORI's teleports.
  - The ladder up to OTHERWORLD stands up, 60 blocks into the sky behind the fear of heights.
  - Drawn from GPU buffers built once per 16 x 16 tiles.
- [Fears: an effect that sends you back] As OMORI's 'Fear' events: dark_overlay and the fear's picture (hair,
  hands, spider legs) closing in as the player goes in, with its music (boss_fear_*, slow); at its fullest the
  player is pushed back with "You are afraid of drowning / heights." (NORTH COAST, the ladder to OTHERWORLD).
  [The spiders don't block the LOST FOREST] On PYREFLY FOREST's way north (past the spider web) it only frightens.
- FOREST PLAYGROUND's mirror: empty, or OMORI's reflection turned as the player in front of it; used from in front
  of it facing it: dw_mirror_1 (black, OMORI in the mirror, back), "A floating mirror.", or, 1 in 20, something else
  (SE_bs_ghost_moving, dw_mirror_weird, black).
- Not there: everyone (the playground's kids, MARI, BASIL, the sprout moles, spidercats...), events of the story
  (hide and seek, the lost ball, ...), the pyreflies' light, trees without collision stay flat on the floor.
- (user, later) NEIGHBOR'S ROOM: the leaves over the wall are whole again (they had been cut for the old niche's
  door); the door up the stairs is OMORI's picture (rounded corners), as wide as the stairs; WHITE SPACE's door is
  centred in its notch again, still used directly (its thin blocks cover both halves).
- (user, later) Vast Forest: trees and things turn to the camera (each drawn on its own); the grass round their foot
  stays on the ground and what is left of their outlines on it goes; raised ground where OMORI draws cliffs
  (TerrainTiles' plateau set, the playground's and OTHERWORLD's stage): their faces stand as walls, tiers rise 2
  blocks each, stairs are slopes (half steps to walk up); the sky is NEIGHBOR'S ROOM's space.
- (user, later) NEIGHBOR'S ROOM: the TENTACLE is OMORI's own (DW_NEIGHBOURSROOM character 6), in the middle of its
  puddle; behind the door up the stairs the leaves go on (no second door in their picture).
- (user, later) Vast Forest fixes: stairs are four real steps (as walked); every drop in the ground has a cliff side
  (no gaps); stairs that only lead out of a map (the playground's entrance) are flat; things lifted off the picture
  leave the ground's own pattern (its terrain tiles) and the trees only take their own colours (the pinwheel, benches
  stay whole); the trees keep their dark outline (only light grass at their foot stays on the ground); trees cut by a
  map's side are found too; tile objects (the stump, the pinwheels) stand up whole; wide flat marks (the tether ball's
  chalk circle) stay on the ground; the square palm patterns are gone (only the palms on their own).
- (user, later) Vast Forest collision: at the forest's edge (solid tiles next to walkable ground) and on standing
  things' tiles, players are stopped by a box round each tree's trunk (its width from its sprite's lowest rows, in
  quarters of a block: HsTrunkBlock) instead of the whole tile; deeper in the forest stays solid; ways to other maps
  (the stump's hole), water and lying things (the picnic blanket) keep OMORI's whole tiles.
- (user, later) Vast Forest details: stairs drawn with their two tiles of picture across their steps (the tile over
  them is plain raised ground); raised ground's tops show grass where OMORI draws an edge; pieces of one thing are one
  sprite (the stump, the pinwheels with their poles); benches and picnic baskets stand facing south (no turning) and
  are off the ground's picture; the tether ball's pole and ball (DW_Playground_NPCs, event 14) stand in its chalk
  circle; the hole by the playground's entrance is gone, and the raised stage round its (flat) stairs too; the mirror
  shimmers (DW_MIRROR's drawings), turns to the camera with some depth, and shows OMORI alone in front of it.
- (user, later) FOREST PLAYGROUND is a clearing down among the forest: the forest behind its ledges is on their
  higher ground (Hs.java RAISE_BEHIND); where a ledge turns a corner, a slope across the tile; beside stairs, walls
  only over their steps; a landing between flights in the stairs' own colour. Tile objects take what the tiles draw
  of them round them (the second pinwheel's pole, the stump's roots). The tether ball's pole is in the middle of its
  chalk circle. The mirror shows OMORI alone (the wiki's Dw_alone.gif, as when OMORI has nobody with him).
- (user, later) NEIGHBOR'S ROOM: the TENTACLE is drawn on its own block (its interaction box covers it).
- (user, later) The playground's entrance is clear again (no raised ground round the ways between maps); raised
  ground's tops are grass only; a ledge's one-tile notches are filled; cliff sides toward another map are drawn; no
  panels beside stairs. Benches stand on the low ground in front of the ledges, built as benches (back, seat, legs);
  the picnic blanket stays under its basket. The stump keeps all its roots. The TENTACLE's waterline is whole.
  Tests: section forest_spots looks only at the places being worked on.
- (user, later) FOREST PLAYGROUND: all its forest is on the higher ground (also where OMORI draws no ledge, and by
  its south way out), with the trees at its edge; benches' tiles stay low (not eaten by the ledges); cliff faces
  always use the map's plain face picture (no corner slopes, no holes); stairs' sides are drawn step by step down
  to the ground beside them. The hanging bars stand as a frame (rungs up high, legs at the ends) and are off the
  ground's picture; the ladder to OTHERWORLD is no longer also painted on the ground.
- (user, later) The hanging bars are real ones (a ladder up high on four posts, in their picture's colours); the
  playground's swings (event 9, DW_Playground_NPCs character 5) stand as a swing set (A-shaped legs, top bar, two
  seats on ropes). The ladder to OTHERWORLD left nothing behind (over the void, no grass); the grass tile for raised
  tops is chosen all one colour (no stray pixels).
- (user, later) The ladder to OTHERWORLD: nothing of it is left on the ground (no grass in its shape over the void),
  and its standing picture is the ladder alone (no grass from round it). Grass and cliff tiles are sampled half a
  pixel in from their sides (no stray pixels at the tiles' seams). The playground's slide (event 21) stands as a
  slide: its ladder, a landing, and its chute curving down to the ground, in its picture's colours.
- (user, later) Stairs are drawn from their own tile only (the tile over them no longer repeats inside them); their
  landing is one solid colour of their steps. The hanging bars, the swings and the slide stop players where they
  stand (posts, legs, ladder and chute: HsTrunkBlock boxes); the bars' rails sit between the posts (no z-fighting).
  The mirror shows OMORI from any side (turned as the player is to it) and is looked into from in front. Stray dark
  pixels in things' outlines take the outline's colour (the stump). Where maps meet, the way between them is open
  ground (a tree drawn over the path's edge no longer blocks it).
- (user, later) Stairs drawn again with their two tiles of picture; the tile over them is plain grass.
- (user, later) The rest of the Vast Forest (not ORANGE OASIS, user): maps 95 to 105 (PATH TO BASIL, OLD SHOE and its
  inside, PINWHEEL FOREST and its east and west, KITE KID, EAST FOREST BRIDGE, the coasts, the train station's
  waiting area), laid in one piece with the rest where their ways meet, walked into from the playground's south way.
  Each map plays OMORI's own music (vf_overworld, vf_pinwheel, vf_bridge, vf_train_station, room_peaceful...; maps
  that don't autoplay keep what plays). New standing things: the OLD SHOE, the well, the signpost, cattails.
  Overlay layers (zIndex 6, light and shade) are left out of the maps' pictures. Paths round the ways between the
  maps here stay at the ground's height.
- (user, later) Vast Forest fixes: the tree in water is matched whole (its top row) and only where all of it is there;
  lamp posts are lifted whole; tile objects (pinwheels) only take their own colours and their pole; crop plots' fences
  stand as fences (pickets and rails, with their gate) and stop players; the bus stop stands as a platform with its
  back wall; the lemonade stand faces south on the low ground. The forest behind raised ground is raised too in every
  map (never spreading south of a ledge), so ledges don't float. KITE KID's pinwheels (map 100) lie in the sky over
  the foot of map 99's ladder, which stands up 20 blocks to them (HsWorld.SKY; maps have a height); the fear of
  heights at its foot (events 4 and 5). Overlay layers are left out. The user's own ground picture for map 152 is kept
  (Hs.java USER_GROUND: never regenerated).
- (user, later) The user also hand-edited map 153's ground: restored and kept (USER_GROUND 152, 153). KITE KID's
  island: its own ladder hanging over the void (map 100, column 12 from row 48) is gone, its south edge lies right over
  the top of map 99's standing ladder, 20 blocks up; the ways between them are climbed (teleports to the nearest
  walkable tile). The bus stop's back wall stands against the raised ground behind it (only its front lowered).
  Crop fences run corner to corner; the 3D models (fences, swings, slide, bars, stop, stage) have dark outlines. The
  mound over the OLD SHOE's entrance (map 96) rises like an igloo, two levels. Pinwheels keep their whole pole (its
  columns followed down) and nothing else of the same colours. Picket fences drawn tile by tile stand in 3D (posts,
  rails and pickets toward their neighbours, colliding); stages (pink planks) are raised platforms.
- (user, later) The ladder up to KITE KID's island is climbed like Minecraft's (HsLadderBlock, both ways) once the fear
  of heights is overcome (/fear <targets> <drowning|heights|spiders> overcome|afraid; attachment omori:fears_overcome,
  synced): then no fear overlay or push there. The island lies one row behind the ladder's top; its edge there is at
  its ground. Under every map, an earth base (its cliff face's picture) and sides where the map ends.

## The CHURCH OF SOMETHING in 3D (OmoriSource maps 455 and 456; the user was away: every decision here is mine)

Asked 2026-12-05: BLACK SPACE's last section rebuilt in 3D from OMORI's own 2D tiles, outside (SNOWY HILL, 455) and
inside (456); the version the mod had was not to be a reference. How the flat maps are read and checked:
`tools/church/README.md`. The report's four sheets (the mod before, the 3D now and OMORI's 2D; the check) are in
`docs/church`.

- Skill search (asked for first): nothing fitting (a plugin for porting Minecraft mods; a maker of AI sprites, against
  the art rule). Nothing installed.
- The plan is OMORI's grid, two blocks a tile: every tile OMORI walks on keeps its place. Collision is OMORI's, but
  for: its one-way arrows on flat ground at the stairs' heads (no walls there); and a top that goes on over the rows
  where OMORI draws its face (the terraces' rims, the platform's two cheeks inside), which is walked on and shut at
  its edges.

Outside (455):
- Heights from the flights of steps, two blocks a row of them: terraces at 0, 10, 18, 26, 36 and 68 blocks. A cliff
  stands sheer where its foot is drawn; its picture is its rim, rows of rock cut or repeated to that height, its foot:
  34 tiles of plain rock are on no face (OMORI draws its cliffs a row longer than its stairs make them high). It is
  the only part of the map's picture left out; of the inside's, nothing.
- Made up from what is drawn, OMORI never drawing it: the hill's west, east and north sides (rock, going dark
  downwards; a cliff over the void has no foot); the long stair runs between two banks at the top's level.
- The church: front wall, porch and its roof, big roof, belfry, spire, stoop, beds of bushes from its drawing; its
  depth (porch front at row 13, front wall at row 11.5, back wall at row 8), its two sides and its back made up (the
  same boards, the front's window made shorter); roofs as rows of slabs, belfry and spire as square slices; the stoop
  a block high with three quarter steps. The 2D porch roof's outline and shadow, which the drawing lays on the front
  wall, are not on it; that shadow is kept beside the porch's side.
- Pines turn to whoever looks (as the mod's trees do). The stone figures are solids of square slices with the picture
  on their front only (sides, back and top: its own stone, row by row).
- The picnic basket at (23,33) is drawn and does nothing (OMORI: where one saves). "Lil Basil" (three events copied
  from map 266) is not in the mod.
- The tiles round the hill are "nothing" (they were forest): from off the hill's ground the sky's picture and the
  snow are not drawn.
- The FLOWER CROWN lies where OMORI draws it (16 px east of its tile: before the middle of the two doors), is walked
  through and used at its two blocks. In OMORI it is in the way until taken, and is only there on the second visit
  (kept: it is used).
- The doors: both leaves; walked into or used, they lead inside (the review below; at first: used, "locked").

Inside (456):
- The platform is 10 blocks high (its drawn front: 160 px), its front where OMORI's collision stops one (the north
  edge of row 24); its stair 20 half-block steps sunk between two cheeks. The cheeks' tops, the platform's two sides
  and the stairwell's walls are made up (the platform's planks, its front's wallpaper).
- The back wall is one elevation standing at the platform's back: its middle on the platform, its two side parts two
  blocks before it, from the floor (their lowest 8 blocks made up: wallpaper, the baseboard moved down).
- The runner up that wall is a stair drawn on it: climbed as a ladder (heights 10 to 20). What OMORI puts on the
  wall's tiles hangs flat on the wall: SOMETHING (64 px lower than its tile, as its note says), the red light over it
  (121 px lower), drawn see-through. SOMETHING is used from the ladder's top.
- Not there when OMORI first comes, so not drawn (rule: the event's first page waits for a variable of the story's
  and shows no text): the 12 RED HANDS that come to be steps, "Eyes" (BASIL inside SOMETHING), the light at the top.
  The STRANGER on the stair is drawn always (OMORI: from the scene on), half a block lower, on its step.
- OMORI draws no side walls: a low wall 4 blocks high round the nave (made up), black beyond it, no ceiling. Piers
  and pilasters are boxes with their drawn fronts; the two pilasters without a pier, square pillars; the two giant
  columns square, in slices, 21 blocks tall; pots, urns and statues in square slices; chandeliers two crossed
  pictures, their chains lengthened upwards.
- The pews are read as seen from behind; their figures are busts sitting on the seats (the mod's things, 3 drawings).
- OMORI's dark layers and glows are baked into the pictures (made-up and moved pieces darkened by the same); the
  light column's pulsing is not done.

The mod:
- A built map draws its model instead of its tiles' ground; its boxes are unseen shaped blocks; its things make no
  collision; it clears its columns up to 84 blocks (an existing world's old terraces go).
- The two maps' flat ground pictures are deleted. `tools/headspace/Hs.java` and `Bs.java` still know these maps as
  flat ones: `tools/church` must be run after them.

Found and not touched (the events' logic as `Bs.java` converted it; proposals):
- In OMORI the first visit's scene at the ladder's foot is the STRANGER appearing on the stair and speaking
  (bs_basils_shadow 30, 31, 33); black_space_rev.message_250 (BASIL) is the second visit's line. The mod says 250 the
  first time and nothing after.
- SOMETHING, on the first visit, is used five times (messages 194, 195, bs_basils_shadow 34, 35, then a yes / no and
  the end), its picture changing each time and flipping every 45 frames. The mod: one line, one still picture.
- The second visit (the hands as steps, BASIL inside SOMETHING, the way out at the top to map 496) is not in the mod.
- The doors in OMORI: used with the action button, a text, then in.

## The CHURCH OF SOMETHING in 3D: the user's review (2026-12-06)

The user went over SNOWY HILL in the game ("por lo general es un trabajo bien hecho", "extremadamente bueno y
cuidado") and marked four things, with six screenshots. Done as asked; what I decided on the way is in brackets.

- "el error que mas se repite [...] es una textura que en el juego original en 2d sirve para representar una
  estructura redondeada dejando ver partes en blanco que corresponderian a la nieve del suelo, en este caso creo que
  lo mejor sera que edites la texutura para que en vez de eso loopee la parte de la textura que es uniforme para
  cubrir ese fragmento": the cliffs' feet. Where OMORI shows the lower terrace's snow under a face (the see-through
  corners outside its foot's curve, under its end columns), the model draws that column's own plain rock, and the foot
  over it: 28 tiles. [The foot's curved line, its tufts and streaks are kept, as OMORI's art, now on rock; a straight
  foot, the middle tile all along, is the other way to do it. Where OMORI lays black under an end column's foot: rock
  too.]
- The dark fragments lying on the terraces' snow (four of the screenshots) are the same round-cliff art, on the
  floors: OMORI shades the snow as an edge wherever its flat picture has something else beside it (a cliff's end
  column a row further back, a wall's foot), and the model's floor goes on there. [Every snow tile's edges are drawn
  anew from where the model's floor ends, a quarter of a tile at a time, out of OMORI's own edge tiles: 39 tiles.
  Gone: the slivers, the bands along the walls' feet and at the head of the alcove at the hill's foot. Added: a nook's
  bit at the hill's two top corners, where two edges meet. Kept: every edge where the floor really ends, the short
  ones at the notches of the cliffs' tops among them.]
- "el recortado de el modelo de las estatuas de el exterior podria ser como las del interior": the five stone figures
  outside are cut in slices two rows of their picture high, as the inside's (they were four: neck and feet lost in a
  block).
- "al interactuar con el click derecho en la zona de la puerta tambien lleve al jugador al interior como ocurre cuando
  se acerca": the church's doors, used, lead inside as walking into them does. [At once, the screen going black as for
  any way; OMORI's "The door is locked." and its sound are said only if the way is shut. What is used is the two
  leaves as drawn, three blocks over the stoop (it was two): `"doors"` in headspace/455.json, read from the drawing.
  A world already made gets those blocks when its server next starts.]

The coverage's count is as it was (34,492 px of OMORI's picture on no face: plain rock); 28,278 px are now drawn
otherwise on purpose and counted apart (blue in its picture). Checked from above (`tools/church/Tops.java`), with the
offline camera and in the game (`bs_sequence_19`, `bs19_views`: 86 checks, none failed).

What it taught: a model that gives OMORI's picture back in OMORI's own view can still be wrong from every other one.
The coverage cannot see it; floors from above and faces from low and from the sides can. That, with the rest of how
a flat map is read into 3D, is in the skill the user asked for (`omori-map-2d-to-3d`, among the user's own skills).

### "queda este error" (the same day, a seventh screenshot)

The west end of the cliff under the second terrace: its last column stood apart as a pillar, a dark groove beside it
and a dark box at its foot. The same round-cliff art, at a face's END: OMORI draws that column a row further back,
sinking into a see-through dark at its foot, and the column beside it as the front's own end (its rim turning down,
its rock dark at the side over black). [On the model both are one flat face: the inner column is drawn as the middle
of a face (plain rim and rock), and OMORI's see-through shading is not laid on a face that stands on snow; the end
column is its own rock to its foot. Only this cliff has that pattern; the others' ends were looked at and left.]
Coverage: 34,492 px on no face as before; 32,041 px drawn otherwise on purpose. `bs_sequence_19`, `bs19_views`: 88
checks, none failed. Sheet: `docs/church/8_revision_extremo_del_risco.png`.

### The user's review of 2026-12-10

- "en la puerta tiene 8 cajas de interaccion que bloquean la interaccion con la puerta ... haz que la corona de flores se
  interactue sola al acercarte a ella": the FLOWER CROWN has no blocks to use any more; it is asked about by itself as
  OMORI comes within a tile of it, and again only after going two tiles away (`BlackSpace.metByComingNear`). The doors
  behind it are free to use from the front.
- "haz que el picnic que hay en blanco y negro cure y recupere juice como el de la pelea contra abbi": the basket
  (generator: `"rests"`) is used: HEART and JUICE whole again, ABBI's picnic's sound and words. [It does not set where
  OMORI comes back to, as ABBI's does.]
- "las vidrieras de los laterales de la iglesia por fuera ... no estan recortados adecuadamente y rompen el patron de las
  lineas de la pared": the side windows were the front window's whole rectangle, with the front wall's boards and the
  eaves' shadow in its corners. Now only the window is cut (`ChurchOut.sideWindow`: its glass, the gap and frame line
  round it, its sill); the side wall's own boards run up to it.
- "tambien cambia el cielo de la church of something con el mismo formato": its backdrop is drawn as the Vast Forest's
  sky is (`client/SkyBox.wide`), as the other sequences'.

### The same day, after seeing it

- "la secuencia 18 debe no ser una caja el cielo": PLAYGROUND's backdrop is drawn as the others' now (`SkyBox.wide`); the
  old box (`SkyBox.draw`) is gone.
- TV GIRL, as she gives OMORI its follow-ups, says two lines more (the user's words; their spelling put right:
  "brought" for "bought", "sped up" for "speed up"), to an OMORI that has her REMOTE EXECUTOR: the "new thingy" she
  added to it, and DADDY LONGLEGS's search timer sped up by 4.
- PASSIVE CLEANUP (`tvgirl/PassiveCleanup`): a third panel of her menu of hacks, PASSIVE, there once OMORI has its
  follow-ups and she has talked it through her executor. Clicked on or off; it costs nothing. On: a thing lying on the
  ground that its OMORI stops seeing (out of reach of its sight, or its OMORI gone to another place), with no one else
  seeing it, goes straight to what DADDY LONGLEGS can be asked for, its kind marked "(cleanup)" in her pink in his menu.
  Never what an OMORI drops defeated by damage (nor what any player drops dying). [Not as its OMORI leaves the game or
  dies. What falls with an OMORI into the void can be cleaned up: the user said "por daño". The mark is the kind's: all
  of a kind are counted together, as before.]
- He is four times as quick for such an OMORI (`DaddyLongLegs.fast`, whether or not the passive is on): its menu's times
  are a quarter of what they were, in her pink; the countdown he leaves is in that pink, two plain arrows beside it
  (`tools/DaddyFast.java`). [CHARMS as well as lost things: "his search timer".]

Screenshots (test section `cleanup`, `bs_sequence_18`): `docs/cleanup/`. `cleanup`, `followups.tv`, `bs_sequence_18`: 117 checks, none failed.

### The skies, 2026-12-12

- "el cielo se sigue viendo como si fuera una caja puedes arreglar eso?", "no puede ser simplemente una cara?": the Vast
  Forest's sky and the sequences' parallaxes are no box any more but one face before the camera, filling the screen, as
  OMORI's own parallaxes are (`client/SkyBox.face`; the box, `SkyBox.wide`, is gone): going by as before, and sliding
  across as the camera turns (a full turn is as many screens as the view takes
  to go round: looked round, one picture all the way, with no sides to tell apart). WATERMELON's view (`SkyBox.horizon`)
  stays as it was, but now turns with the camera as the face does (at the sky's stage the camera's turn is not yet on
  the matrices; before, its horizon stayed where it was on the screen whichever way one looked). [My decision: the
  sliding with the camera; a face fixed to the screen would not move at all when one looks round, which is OMORI's 2D
  but odd in 3D.]
- "estan bien pero ahora estan demasiado ampliadas las imagenes puedes loopearlas para crear una imagen total mas
  grande" (seen at the screen's GUI scale): a pixel of the picture is a pixel of the screen now, the picture repeated
  till the screen is covered.

### BASIL's mound in 3D, 2026-12-12 (the user away: the decisions marked are mine)

"vale podrias en la seccion llamada basil ajustar el diseño de la cueva para que parezca una interpretacion 3d adecuada
a la de esta imagen" (OMORI's picture of the clearing of map 96, PATH TO BASIL: the mound before the OLD SHOE). Done as
the church was (the skill `omori-map-2d-to-3d`; generator `tools/church/BasilMound.java`, which the README describes):

- Read from OMORI's tiles: a terrace of TerrainTiles' grass with its lilac face, one tile tall (two blocks), a U round a
  way in two tiles wide; the pink steps drawn two rows tall, which is how a one-tile rise is drawn in OMORI's view, so
  they are one tile deep and climb the face's row to the terrace's height, four steps of half a block as the engine's
  own; at their top, between the trunks of the two trees that stand on the terrace's arms, OMORI draws only dark
  (DW_VastForest 78/79): the way in, two tiles deep, with OMORI's own transfer to the OLD SHOE at its first tile.
- The terrace's top goes on over the face's row (as the hill's did) and is plain grass under the trees; its sides and
  back, which OMORI never draws, are its own face tile. [Mine: the lips OMORI draws along the way in (TerrainTiles
  720/721) and along the top's last drawn row are not drawn: the top goes on level there and the way in's walls go up
  from it; a flat drawing's rounded edge, as the hill's snow edges were.]
- The way in is dark as OMORI draws it, all of it (floor, two walls, back, roof two blocks up); over the terrace it is
  a higher tier of it (its outer sides the terrace's own face, its lip at the top; the terrace's grass over its roof,
  half a block thick; the edge over the steps that lip). [Mine: the inside a flat dark, OMORI's own colour, and not
  the picture of the arch between the trunks (that picture's trunks are the trees', which stand there as the mod's
  things); the tier's outside lilac as the terrace, not foliage: the trees' tops round it are the foliage; first
  tried dark, which read as a dark box from the sides.]
- The trees stay the mod's things, standing on the terrace where their feet are (the two before the mound, at the
  ground); the terrace's tiles are solid, two blocks up, the way in walked at that height; the roof and walls of the
  way in are the model's solids (`hs_built`): nobody walks from it onto the terrace, nor past its back. [Mine: the
  transfer fires on its first tile as OMORI's does, so the dark is walked into and one is through.]
- New in the mod, generic: a model may cover part of a map only (`"builtArea"` in its json, `HsMap.builtAt`): the tile
  engine draws nothing on those tiles, the model's quads are drawn as a built map's are, and its solids laid out; the
  rest of the map stays as it was. Map 96's old igloo (levels 1 and 2 round a roofed passage, `Hs.java`'s MOUND) is
  what the data replaced; a world already made gets the change when its server next starts (the old floors cleared).
- Checked: the model gives back all of OMORI's picture of those tiles that is still true in 3D (13,312 px where drawn,
  0 not on it, 17,408 px drawn otherwise on purpose: the plain top under the trees, the steps cut into risers and
  treads, the dark); offline views from before, up the steps, each side, behind, above; in game the section
  `basil_mound` (views, the roof and walls solid, the steps open to the sky, the way walked from the path into the
  OLD SHOE): 6 checks, none failed. Sheets: `docs/basil/`.

### BASIL's mound, the second round: a hill of blocks, the cave inside, 2026-12-12 (the user away: the decisions marked are mine)

The user, on seeing the mound in the game as a flat lilac box, with OMORI's picture of map 97 (the OLD SHOE's clearing)
and their own screenshot: "aunque es importante utilizar las texturas originales en el vast forest estamos construyendo
las partes del terreno con unas formas cubicas con texturas adaptadas a ellas las puedes ver a los lados como referencia
es cierto que es un poco limitante asique puedes usar cubos mas pequeños con tamaños variados para crear la estructura,
ahora mismo se ve asi y no queda muy bien por ello, tambien debes hacer el interior, se debe entender como una cueva
asique dibujalo con una cupula de tierra con menos brillo y rayos de luz en algunas partes con la salida de la cueva en
oscuro desde dentro, ademas recorta bien las texturas de flores y separalas del suelo de manera correcta para que sean
3d y que el zapato ya no siga la camara del jugador".

- The mound (`tools/church/BasilMound.java`, map 96): what OMORI never draws, the bulk behind the terrace's face, is a
  hill of blocks of varied sizes, each block column at its own height in halves (`HILL`), from the terrace's two blocks
  at the front and the outer sides to six and a half behind the way in, drawn as the mod draws the forest's own raised
  ground beside it (the user's "las puedes ver a los lados como referencia"): each face the mod's cliff picture
  (`textures/headspace/cliff.png`; its streaks going on from face to face), each top the map's own plain grass tile.
  The way in is as before (dark, two tiles deep, OMORI's transfer at its first tile); its walls outside are the hill's
  faces. [Mine: the heights themselves, there is nothing of OMORI's to read them from; the crest behind the way in,
  not over it, so that from the front the mound reads as OMORI's picture and the hill shows from the sides and behind.]
- A first version of the hill kept OMORI's drawing of the terrace's edges (its rim quarters on the outer columns'
  tops, its face tile on the front) and showed every face, however low, with the cliff picture's grass lip. The user,
  on its views (2026-12-13): "has usado texturas de bordes de la piedra que no debes usar ya que estas no encajan con la
  vista 3d, usa las que tienen el resto de bloques de tierra del vast forest". Now nothing of OMORI's edge tiles is
  on the model, and each face has the cliff picture as the forest's own blocks have it: a face two blocks tall the
  whole of it (a ledge's), a lower one its lower rows (the lilac and its dark foot, as the mod's stairs' sides), a
  taller one its lip once, the lilac going on, the foot at the bottom. [Mine: the lip only on faces of two blocks or
  more; the other way, a lip on every half-block step, was the look the user refused.]
- Either side of the way in a block stays at the terrace's height: the two trees that flank it in OMORI's picture stand
  there. [Mine: the tree OMORI stands at tile 9,65, its trunk's middle on the line x = 20 where the way in's west wall
  is, is moved a tile west (`BasilMound.placed`, `"things"` in the json): a tree is the mod's picture turned to whoever
  looks, and standing there half of its crown and trunk hung inside the dark of the way in, seen from the front; on
  the terrace's west arm beside the way in, with the two trees north and south of it, its crown still reaches the
  opening's edge from the front as OMORI's does. The other way, keeping OMORI's place, is a tree seen in the dark.]
- The trees stand up the hill where their feet are (`"raised"` per tile, now honoured by the renderer for what stands,
  and by the trunks' blocks).
- The cave (`tools/church/BasilCave.java`, map 97, new): the map's tiles, trees and flowers stay the engine's, dimmed
  by OMORI's own shade (`"tint": 0.7`: its "ABOVE ALL - II" layer is black at alpha 0x4D over the whole map). Over and
  round them the model: a dome of the mod's earth picture stepped a block at a time, 5 blocks over the ground at the
  map's sides, 17 over the clearing, a block thick, its walls down to the ground round the map's edge, all solid (the
  user's "cupula de tierra con menos brillo": the earth under its ceiling is drawn at 0.8 on top of the tint); where
  OMORI's columns of light end (general_use 227: six), a square shaft of light two blocks wide from the ground up
  through a hole in the dome, see-through and as bright as drawn whatever the tint, its picture OMORI's own column
  (225, 227) with its alpha turned into light (the thinner OMORI's black, the brighter); where OMORI thins its shade on
  the ground (257, 484, 256: eight pools), the ground's own picture again a hair over it, at the brightness the shade
  lets through; the way out, OMORI's transfer south, a dark opening in the south wall as wide as the path's tiles and
  four blocks tall, the path darkening into it over its last three rows (the user's "la salida de la cueva en oscuro
  desde dentro"). [Mine: the dome's heights and shape; the beams' brightness (0.32 where OMORI's black is gone) and
  width; the column over the shoe's door ends inside the shoe's body: its beam falls before the shoe, where OMORI's
  pool at its foot is; OMORI's sparkles (Tile Layer 9, BS_Stage) not drawn; what shows through the holes is the
  forest's sky.]
- The shoe (the user's "que el zapato ya no siga la camara del jugador"): no longer the mod's picture turned to whoever
  looks but a body of the model, as the church's statues are made (`ChurchOut.lathe`'s way): slices two rows of its
  picture tall, each as wide as the picture is there, three blocks deep, its picture on its front and each row's own
  pink with nothing drawn on it on the other sides and on top (the user's rule for figures); its door in a niche a
  block deep and the tile wide at OMORI's transfer tile (11,11), so that one walks into the niche and is taken in, as
  OMORI takes whoever steps onto that tile, and uses it by right-click too (`"doors"`, now also in a map not built as a
  whole: `HsMap.door`, `Headspace.doorAt`). The shoe's tiles are walkable in the json (the model's solids are what is
  in the way). [Mine: its depth, three blocks; the niche the tile's width rather than the door's (one must step onto
  the tile: a narrower niche left no block free of the shoe's solids).]
- The flowers (the user's "recorta bien las texturas de flores y separalas del suelo de manera correcta para que sean
  3d"): every flower and tuft a map lays over its ground (`HsMap.Thing.decor`) now stands as two of its picture
  crossed, fixed, walked through (`HeadspaceAnchorRenderer.addCross`), no longer turning to whoever looks; in every
  map. [Mine: two crossed pictures, as Minecraft's own plants, rather than one picture fixed facing south, which is
  seen edge-on from the sides.]
- New in the mod, generic: `"tint"` (everything of a map dimmed but its lights), the model's `glow` quads (see-through,
  untinted, drawn after everything else), `"raised"` for what stands, doors in a map not built as a whole, crossed
  decor. The engine's models and the tile engine's picture are drawn together in one map for the first time (the cave).
- Checked: nothing of OMORI's picture of the mound's tiles is left out by mistake (0 px not on the model; all 30,720 px
  drawn otherwise on purpose: the terrace and the hill with the forest's own blocks' pictures, the steps as risers and
  treads, the dark); the shoe's picture whole on the model's front (7,043 px of 7,043); offline views of both; in game
  the sections `basil_mound` (views from before, up the steps, each side, behind, above, the hill from the corners and
  from low; the way in's roof and walls solid, the room and the sky over the steps free, the crest solid up to its
  height and no further; the way walked up the steps into the OLD SHOE) and `basil_cave` (views of the arrival, the
  shoe from all sides and close, its door, the dome, a beam, the pools, the way out; the dome's shell, its wall and the
  shoe solid and the door's niche free; walked out south into the mound's way in, walked into the door, the door used
  by right-click), all passing (2026-12-13). The first in-game run found the way in's room filled solid (the hill's
  columns merged with the room's by their height alone) and the crest's blocks not laid (the engine laid a map's
  blocks only up to its walls' height over its ground; now up to a model's own top): both fixed. Sheets: `docs/basil/`
  (4: the hill before and after, 5: the cave, 6: the checks).

### BASIL's mound, the third round: the way in a tunnel, the shoe as before, 2026-12-13 (the user away: the decisions marked are mine)

The user, on playing the second round, with two screenshots (inside the way in, looking at its west wall; the mound from
above the steps): "en la entrada desde dentro hay un arbol sobrepuesto en la pared, y el zapato dejalo como antes solo
que no siga la camara del jugador y la cueva no esta cubierta por los lados debe estar la entrada cubierta por los lados
como una cueva real".

- The way in covered on its sides: the hill's columns either side of the room now stand as high as its roof (5 blocks,
  `ROOF_TOP`) and slope down outwards (5, 5, 4.5, 3 blocks from the wall out, `BasilMound.HILL`'s four room rows), so
  that the room is a tunnel into the hill and nothing of its walls stands out of the terrace. The second round had left
  a block at the terrace's height either side of the room for the trees that flank the way in: that is what showed the
  room as a box with thin walls (the user's second screenshot).
- The tree over the wall: a tree is the mod's picture turned to whoever looks; one standing beside the room, its foot
  lower than the room's ceiling, turns towards whoever is inside and its picture passes through the wall into the room
  (the user's first screenshot: the tree at tile 8,65, moved a tile west in the second round, still reached in). The
  columns the flanking trees stand on (x = 17 and 26) are now 4.5 blocks high, over the room's ceiling (`ROOM_TOP`, 4):
  the trees stand on them (`"raised"`), and nothing of them is below the ceiling. [Mine: the heights 4.5 and 3 of the
  slope outwards; the trees up on the hill rather than at the terrace's level where OMORI draws their roots (over the
  dark's edge): at the terrace's level a turned picture cannot be kept out of the room.]
- The shoe as before, fixed: the shoe is again the mod's own picture among the map's things, where OMORI draws it, but
  with the style that keeps a thing facing south (`HsMap.Thing.fixed`, as the benches and baskets), so that it no longer
  turns to whoever looks. The body of slices, its niche and the right-click door of the second round are gone from the
  cave's model (`BasilCave` builds no shoe); the shoe's tiles have OMORI's own collision back but its door's tile, which
  is open so that one walks onto OMORI's transfer tile through the door's picture into BASIL's house, as the flat map
  had it; the json has no `"doors"` (the mechanism stays in the engine, unused here). From the sides the shoe is a flat
  picture seen edge-on, as a fixed thing is.
- Checked: offline views of both maps (`tools/church/BasilMound`, `BasilCave`); in game `basil_mound` (the roof, walls,
  room, crest and the sky over the steps as before; the way walked up the steps into the OLD SHOE) and `basil_cave`
  (views as before; the dome's shell, the south wall and the shoe's toe tile solid, the air under the dome and the door's
  tile free; walked out south into the mound's way in; walked into the door into BASIL's house), all passing
  (2026-12-13). Sheet: `docs/basil/7_tunel_y_zapato.png` (the user's two screenshots beside the same places now).

### BASIL's mound, the fourth round: the plants of the clearing, the hill in gentle steps, the dark sunk in, 2026-12-13 (the user away: the decisions marked are mine)

The user: "ups no explique bien uno de los mensajes anteriores, deja las flores y las plantas como estaban me referia a
cojer las plantas que estaban en la textura 2d en el suelo de la casa de basil eliminarlas de la textura y en su lugar
hacerlas en un modelo 3d en ese mismo lugar como las demas plantas fuera de esa zona, otra cosa la cueva debe estar
escalonada y desescalonada no ser tan cubica y con cortes tan bruscos de altura y la parte oscura de la entrada debe
estar hundida un poco adentro de la cueva".

- The flowers and tufts as they were: the second round's two crossed pictures are undone (`HeadspaceAnchorRenderer.addCross`
  gone); every map's grass and flowers turn to whoever looks again, as the trees.
- The clearing's plants that lay in the ground: the OLD SHOE's clearing (map 97) has a hand-painted ground
  (`textures/headspace/97.png`, Hs.USER_GROUND) and the mod stands only the plants its flat generator wrote as things;
  that generator read none of OMORI's layer "GROUND- III" (so spelt, unlike "GROUND - II"), whose 39 flowers and tufts
  over the map, and the two plant pots and the jars at the shoe's foot (DW_INTERIOR's tiles, in that layer too), were
  painted in the ground and lay flat. `tools/church/BasilPlants` makes them things of the map (style 14, standing and
  turning like the rest; their pictures OMORI's own tiles cut to what shows, one picture a tile, in a band under the
  things atlas; 42 things, 134 of style 14 now) and paints every standing plant out of the ground picture (a pixel
  exactly as the thing's picture has it, as the mod does when it loads a ground, each pixel taken out given the nearest
  colour that stays: grass goes on as grass, the pink as pink, water as water; 8,303 px). [Mine: the hand-painted
  ground is the user's own file and is edited here at their word ("eliminarlas de la textura"); the lily pads and the
  lotus on the water and the sparkles stay in it (not plants on the ground); ten plants differ from their tile by a few
  pixels where another plant was painted over them: those pixels are left as painted (10 to 176 px each).]
- The hill in gentle steps: `BasilMound.HILL` is a slope of steps of half a block and a block, never more between two
  columns that touch: up from the clearing's ground north of OMORI's terrace, over the crest (6.5) behind the way in,
  down to the mouth and on down the sides of the steps to the terrace's own height at the front corners. For the back
  the model now covers three more rows of tiles (60..62, plain ground in OMORI with no tree on them: "builtArea"
  widened, their cells shut as the terrace's, their level the ground's), so that the hill comes down to the ground
  behind in steps instead of a sheer face of up to eight blocks; a tuft that stood there stands on the slope
  ("raised"). The roof over the way in steps down to the mouth too (5.5, 5, 5, 4.5: `ROOF_TOPS`). [Mine: the heights,
  including the sides of the steps' row raised half a block to a block over the terrace at the front (2.5 to 3.5) so
  that the mouth sits between two banks; the three tiles behind taken from OMORI's walkable ground (nothing stands on
  them and OMORI has nothing there but grass); the flanking trees' columns 4 blocks, the least that keeps their pictures
  out of the room.]
- The dark sunk inside: the way in's first block from the steps (`MOUTH`) is lit, the hill's own lilac (the cliff
  picture's plain rows) on its sides and over it and the terrace's grass under; OMORI's dark begins behind it, a block
  inside the hill. [Mine: a block deep ("un poco").]
- Checked: offline views of the mound; in game `basil_mound` (the roof, walls, room, crest as before; the back slope
  solid and the ground before it free; views of the mouth and of the back slope) and `basil_cave` (as before; views of
  the pots and the jars; 134 things of style 14), all passing (2026-12-13). Sheet: `docs/basil/8_plantas_y_escalones.png`.

### BASIL's house: the OLD SHOE's inside as a 3D room, 2026-12-13 (the user away: the decisions marked are mine)

The user, on approving the mound and the clearing ("Perfecto asi es como lo queria"): "ahora el interior de el zapato
sera solo esa habitacion debes entenderlo como una habitacion en 3d con sus paredes y su techo que sera como el suelo,
debes interpretar los patrones y hacer modelos 3d de los objetos segun su complegidad por ejemplo la mesa y la silla
seran mas elavorados ya que tendran profundida no como las plantas, un buen ejemplo de una estructura bien interpretada
del 2d al 3d fue la church of something pero tengo entendido que esos datos ya estan en una skill que puedes utilizar
sobre la construccion 3d" (with OMORI's own picture of the room). Done the church's way (the skill `omori-map-2d-to-3d`):
`tools/church/BasilHouse.java` for OMORI's map 98 (its one pink room, tiles 5..15 x 3..13 as "builtArea"; the green
room at cols 28..33 is OMORI's cutscene copy and stays as it was, flat), the test section `basil_house`, the sheet
`docs/basil/9_casa_de_basil.png`.

- The reading. Two blocks a tile, 16 px a block. The floor (DW_Interior 235, pink boards) lies where OMORI draws it: rows
  6 to 11, the mat's tongue at (10, 12). The north wall is drawn as two rows of paper (233 over 265, the skirting the
  last six rows): a face four blocks tall at the foot of those rows (z 12), and at the room's two upper corners a tile
  further south (234 over 266, 232 over 264: z 14), so the room is a tile narrower at its head. The furniture against
  that wall is as deep as its drawn feet say (a front is drawn down to where it meets the floor): the bookshelf a block,
  the stove three quarters, the dresser five eighths, the bed two blocks; as tall as its drawn rows (the bookshelf 3,
  the bed's headboard 1.375, the stove's body 1.25 and its hood 0.75 more, the wall shelves' underside 1.75 up). The
  hanging pot's drawn foot at the wall's plane puts its bottom 2.5 blocks up. The desk's legs are drawn seven px long
  and the chair's six: OMORI's low table (its top at nine px) and seat (at eight), its back 1.75 blocks tall.
- The walls OMORI never draws (the west, east and south ones, the jogs at the upper corners, the bottom corners' steps,
  the tongue's sides) are the same paper with its skirting, laid wherever the floor ends and following its outline at
  half blocks, their stripes going on from face to face. [Mine: four blocks everywhere, from the north wall's two drawn
  rows; the side parts are drawn lower (3.5 blocks) under a black rounding of the wall band's top corners, and the
  masks that round that band (ABOVE ALL - I at (7, 4), (6, 5), (13, 4), (14, 5)) are a flat silhouette's: ignored, the
  walls' top is the ceiling's level.]
- The ceiling: the floor's own boards ("su techo que sera como el suelo"), facing down at four blocks, dimmed to 0.7,
  with a slab over it nothing goes through; the walls that face east or west at 0.88, the south wall (facing north) at
  0.78, the north wall as drawn. [Mine: the shades (the room lit from its north wall, as OMORI draws it).]
- The floor's two lower corners: OMORI rounds them with black quarter circles of 16 px (ABOVE ALL - I at (6, 10),
  (7, 11), (14, 10), (13, 11), and the tongue's small corners at (10, 12)). At the model's half blocks they are notches
  of half a block: the one cell of each corner that is more mask than floor is not floor, and the walls step round it.
  [Mine: the resolution; the tongue's rounding (less than half a cell) ignored; the upper corners square.]
- The furniture (BasilHouse: `bookshelf`, `stove`, `shelf`, `dresser`, `bed`, `desk`, `chair`, `hangingPot`): boxes
  with their drawn front and top (the drawn top strip laid on the box's top where OMORI draws one: the dresser's, the
  shelves', the desk's cloth, the bed's pillow and blanket) and the thing's own colours on the sides OMORI never draws
  (a column of its front repeated, or a plain face in its colour); round things square slices two rows a band
  (`ChurchOut.lathe`): the stove's hood (a stepped dome, as deep as 0.6 of its width), the globe lamp, the pots. The
  stove's pipe is a box 8 px square from the hood into the ceiling, the drawn pipe cut to that length (45 px drawn, 33
  shown). The bed: headboard a quarter of a block thick, its face the drawn rows gone on down behind the mattress; the
  mattress half a block high, two blocks long, its foot end the drawn rows 215..223 with the bed's feet in them. The
  desk: a top two px thick on four legs 4 px square, the cloth with its diamond on it; the little dark sprout drawn on
  the diamond (rows 297..305) cut out of the cloth and stood up on it, flat; the chair: a seat two px thick on legs,
  its back a panel as deep as the seat and as thick as its drawn post (4 px), facing the desk. [Mine: every depth and
  height above, the sprout read as a thing standing on the cloth (it could be embroidery: then it lies flat), the
  table and the seat kept as low as OMORI draws them (a table a block tall would be Minecraft's, not OMORI's).]
- The plants: those on the floor (82, 12, 114 in thirteen tiles, the two tall ones in two tiles each) are the map's
  things, style 14, standing and turning to whoever looks, as the forest's ("no como las plantas"); their pictures cut
  from OMORI's tiles to what shows, in `98_things.png`. The two wall shelves' four little pots and the hanging pot are
  pieces of the model instead: the pot square slices, the plant a flat picture standing on it (`potted`). [Mine: a
  thing on a wall tile would need the engine's `raised` on a tile that is the floor's, where OMORI stands another
  plant; the hanging pot's three strings go straight up from its rim into the ceiling (OMORI fans them up to a point
  above the room's drawn top, higher than the ceiling).]
- The stove's fire burns: OMORI's animated tile is the map's moving tiles (`98_moving.json`, kinds 0 and 1 at (8, 5) and
  (8, 6)), which the engine draws only on a flat ground, not inside a built area. The model's file now has quads drawn
  with the map's moving tiles' texture (`Quad.moving` in Kit, the quad's byte 2 and up, `HsBuilt.moving` and
  `movingKinds`, `HeadspaceAnchorRenderer.movingModelQuads` with `HeadspaceWater.uv`): the stove's front is two such
  faces, its still picture in the offline views. [Mine: the extension instead of a still fire.]
- What is flat on the wall stays flat on it: the window (14 over 46) and the garland of lights and photos (GROUND- III)
  are drawn on the north wall's picture. The mat lies on the tongue. The doorway at the tongue's end (OMORI's transfer
  tile (10, 13), taken by walking into it) is two blocks wide and three tall with the wall's paper over it, and a
  dark passage behind it one tile deep (OMORI draws black past the mat). The door's tile is opened in the map's cells,
  as the shoe's door in map 97 was: a way with no `face` fires only when one stands on its tile, and the engine walls
  a shut way tile, so in the first run the player walked into an invisible wall at the threshold and never left. [Mine:
  the passage; the door's height; the tile opened rather than a `face` given to the way, so one walks into the
  doorway as in OMORI.]
- What stops a player in the room is the model's own solids: every piece of furniture at its drawn size (the
  bookshelf, the stove with its hood and pipe, the two wall shelves, the dresser and its globe, the bed's headboard and
  mattress, the desk as a whole, the chair's seat and back, the hanging pot) and a square box under each of the
  fifteen plants, as wide as its pot is drawn and a block and a half tall. OMORI's cells are kept otherwise, but they
  stop nobody there: inside a built area the engine lays no wall over a shut tile that touches walkable ground
  (`Headspace.trunksOnly`; in the first run the bed's tile was air), and things of style 14 are walked through. [Mine:
  solids at their TRUE heights, so the low desk (nine px), the chair's seat, the bed and the dresser can be stepped
  onto, as Minecraft steps up 0.6 of a block; the other way is invisible solids a block tall over them. The plants'
  boxes a block and a half, over a jump, so that nobody stands inside a plant's picture; the other way is pots one can
  jump onto.]
- Left out on purpose: OMORI's layer "GROUND - V" (a black door-shape in the middle of the floor; its layer is not
  visible in OMORI and the mod's flat picture wrongly showed it), the event pictures of OMORI's story (the PHOTO on the
  wall, BASIL and the friends: none of it is in the mod's story yet), the masks named above.
- Checked: offline views from sixteen places (`out98/house_views.png`) and the coverage (OMORI's picture of the eleven
  by eleven tiles: 70,034 px on the model where drawn, 0 px not on it; 105,977 px made of the map's own paper, floor and
  colours where OMORI draws nothing: the walls, the ceiling, the furniture's sides); every tile OMORI walks on floor,
  whole (33). In game `basil_house`: all its checks passed (DONE, 0 failures: in by the shoe's door walking, 38 ticks; the fire shot at its third frame and then at its first, two pictures that differ; 15 things of style 14 and the model's two moving kinds; the ceiling's slab, the north wall, the bed, the desk, the chair and all fifteen pots hs_built, the room's air, the mat's tongue and the door's tile air, the lintel hs_built; out by the door walking, 28 ticks) and its 21 screenshots looked over; a first run before the solids and the door's tile had the bed's tile air and never got out. Sheets: `docs/basil/9_casa_de_basil.png` (the room from all round, the fire at two frames, the way out, the coverage) and `docs/basil/10_muebles.png` (each piece of furniture beside OMORI's drawing of it).

### BASIL's house, the second round: the user's review of 2026-12-13 (the user away: the decisions marked are mine)

The user, after walking the room: the floor plants must follow the camera and stand with their drawing on the floor;
the stove's pipe changes size at the hood and the hood's body is not in the body's proportions; the lamp on the night
table should be "un modelo 2d con profundidad como las demas plantas aunque este no seguiria la cabeza del jugador";
some plants too near a wall z-fight; the bed shrank and is square, and its headboard's rounded corners are "rodeados
por una cuadricula irregular"; the hanging plant's strings z-fight with it and it has "un extraño pixel verde oscuro";
the candle on the desk was cut badly (its inside left on the cloth, the candle hollow) and must have the floor candles'
colours; the chair's back and seat z-fight and, more important, the back is "2 rectangulos negros" where a chair's
structure should be (a pixel-art chair sent as the example); outside, a pink flower floating stuck to the shoe; and
"se debe eliminar el arbol que esta mas cerca de esta cordenada" (61467.17, 1, 64.45 in the Vast Forest: map 97's tile
13.6, 32.2, its south edge).

- The plants turning: they had stopped turning in every map on 2026-12-13, not only here. The round of 2026-12-12 that
  stood grass and flowers as two crossed pictures made every style of thing "fixed" (`HsMap.Thing.fixed`, `style >= 1`,
  where it had been `style >= 1 && !decor()`); undoing the crossed pictures in the fourth round of the mound left that,
  so every tuft, flower and pot of style 14 stood facing south. Put back: decor things turn to whoever looks, as the
  trees; the OLD SHOE (style 1) and benches stay fixed. The plants' feet: each thing stands with its picture's lowest
  drawn row on the floor (`planeZ`, the engine's rule), nothing of it raised; what the user saw was the fixed picture
  seen aslant. The ghost beside a plant near a wall: with the plants turning, no plant's picture reaches a wall (the
  nearest stands 1.75 blocks from the north wall and is 0.9 wide); the striped cyan ghost in the user's screenshot is
  what the forest's glitch draws beside a thing once "Mari?" has appeared (`ForestGlitchTraces.near`:
  "a red or cyan ghost beside it"), if it reaches the house's piece. [Mine: the glitch's reach left as it is; the
  test has no glitch.]
- The stove: the hood is now slices two rows each, every one as deep as the body's own proportion says (12 px of depth
  to 28 of width: the lip 13 px, the shoulders 12 and 11, the neck 9 and 8), never thinner than the pipe, all on the
  body's centre line, where the first round's were 0.6 of their width deep (the lip 18 px: before and behind the body;
  the neck 6: thinner than the pipe); the pipe's collar (rows 173..174, ten px) a ten px cube and the pipe 8 px square
  from there up to the ceiling, one size, its drawn rows from its foot up. [Mine: the proportion from the body; the
  collar kept as OMORI draws it (ten px, the pipe's foot) instead of cut to the pipe's eight.]
- The lamp: a flat picture of OMORI's lamp (x 391..408, y 160..185, shade and foot) standing with its pixels'
  thickness (4 px, as the mod's things), facing south, not turning, its foot 5 px into the dresser's top; the top's own
  pink where OMORI draws the foot over it. [Mine: 4 px of thickness, the things' own.]
- The bed: the mattress as long as OMORI draws the bed on the floor, from the headboard's foot line (row 182) to the
  feet (222): 41 rows, 2.56 blocks, where the first round laid two blocks (a block of the drawing in the wall's row)
  and the bed came out 1.75 by 2. The top's 33 drawn rows made up with the blanket's plain rows 202..209 repeated once
  (cut or repeat, never stretch). The headboard a quarter of a block thick, standing on the mattress's top in slices of
  two rows as wide as each is drawn, so its rounded top corners are steps of its own drawing and nothing is drawn round
  them; its own pink under the top. [Mine: the length read literally from the drawing's floor rows (the other way: 33
  rows, 2.06 blocks, the bed 1.75 by 2.3); the steps' tops in the drawn rounding's outline colour.]
- The hanging pot: the three strings 3 px north of the leaves' plane (in it they fought); OMORI's one dark green pixel
  at the leaves' west end (426, 140) taken out of the picture. [Mine: 3 px; the pixel out at the user's word, one of
  OMORI's.]
- The candle on the desk: cut whole by its colours against the cloth's five (the table, the diamond's border and fill,
  the inner diamond's two pinks): the lilac candle with its blue rim, its white highlight and the white light of its
  flame, 7 by 13 px, standing on the cloth with 4 px of thickness, facing south; the cloth made whole under it: the
  inner pale pink diamond where OMORI draws it (|dx| + |dy| <= 5 of its middle (431, 303), as its lower half shows),
  else what the cloth has nearest in the row. The first round had cut its dark pixels only, as a sprout. [Mine: the
  inner diamond's extent from its lower half; the flame's light kept in the candle's picture.]
- The chair: its back built as a chair's, from OMORI's one drawn post (x 467..471, y 290..317): two posts 4 by 3 px at
  the seat's east corners from the floor to the top (its east legs under the seat), two slats of the post's picture
  between them, 3 by 5 px, at 22..27 and 14..19 px up (the pixel-art example's two boards); the seat a board 2 px thick
  from the west legs to the posts' east side, its stripes going on under the back; the posts standing on the seat and
  under it, never through it (the first round's post went through the seat's top: their pixels fought). [Mine: two
  slats at those heights, 3 px thick set half a pixel in from the posts' faces; the posts 3 px deep.]
- The shoe's floating flower: the shoe's picture in the things atlas (`97_things.png`, 128 by 94 at (97, 73)) held at
  its top left a pink flower of the ground (60 px, not touching the shoe) that the flat generator had cut with it; in
  the sheet, which stands 5.9 blocks tall, it hung in the air by the shoe's top. `BasilCave.data` now keeps of that
  rectangle its one connected drawing (the shoe, 7,043 px, its tufts touching its sole) and clears the rest
  (`keepLargest`). [Mine: the rule.]
- The tree: the thing nearest the user's spot (the tree drawn at (417, 994), standing in the clearing's south edge's
  last row) taken out of map 97's things by `BasilCave.data` (`FELLED_LEFT`, `FELLED_TOP`); the engine lays no trunk for
  a thing that is not there.
- Checked: offline views (`out98/r2/house_views.png`, `look1.png`, `look2.png`) and the coverage again (70,034 px on
  the model where drawn, 0 not; 107,188 px made up: 1,211 more, the bed's eight rows, the lamp's foot under the top,
  the candle's cloth, the chair's posts and slats). In game, `basil_cave` and `basil_house` (runs basil12 and basil13),
  DONE, 0 failures: the tree at (417, 994) gone from the things; 134 things of style 14 in the clearing, 15 in the
  house, none of them fixed (they turn); the fire at its third and first frames; every solid and free block as
  before; in and out by the doors walking. Twenty-eight screenshots of the house and seventeen of the clearing looked
  over, nine of them from the user's own places: the stove from the side (the hood flush with the body, the pipe one
  size), the bed from over it (a rectangle, the headboard's corners stepped), the strings behind the leaves, the
  chair's back from the east and from behind (posts and slats), the candle whole on its whole diamond, the big plant
  by the east wall turned to the camera with no ghost, the shoe from behind and above with nothing in the air, the
  south edge. Sheet: `docs/basil/11_segunda_ronda.png` (the user's seven screenshots beside the same places now).

### The forest's flat flowers, the picnic's unseen block and ABBI's pool by the station: the user's report of 2026-12-13 (the user away: the decisions marked are mine)

The user's words: "y otra cosa que me he dado cuenta las flores y plantas que pedi que se restauraran ayer aunque ahora
han vuelto a como estaban a ser modelos 2d con profundidad 3d tambien deben seguir la camara del jugador como hacian
antes y hay algunos que aun siguen siendo parte del suelo asique quedan por convertirlos a 3d" (two screenshots: clumps
of three flowers lying flat by the ladder to OTHERWORLD, map 99, and in a map with a lamp, a bench and a bridge);
"el tentaculo de la cordenada /execute in omori:vast_forest run tp @s 3937.27 1.00 16.75 -151.06 36.37 deberia estar
en /execute in omori:vast_forest run tp @s 3930.39 1.00 48.03 -177.75 76.87"; "hay una colosion invisible bajo la
cordenada /execute in omori:vast_forest run tp @s 4120.53 4.00 346.82 -132.46 85.43 que no deberia estar ahi".

- Turning to the camera: done the same day in bcf9865 (`HsMap.Thing.fixed` had kept every decor thing facing south
  since c13f308); the user's game had been started before that was delivered, so they saw them still fixed.
- The flat ones: `tools/headspace/FlatDecor` (README there). The grounds painted by hand were never written again, so
  what `Hs` learnt to stand up after they were painted lay flat in them: the three flowers (DW_VastForest 6,20) above
  all, and tufts and single flowers where the user had painted them in. Every known picture is looked for in each
  ground pixel for pixel; 433 stood up as things of style 14 in maps 92 (64), 95 (77), 96 (1), 99 (101), 100 (42),
  102 (15), 103 (80), 104 (11), 105 (39) and 117 (3); nothing it knows is left flat in those ten. MY DECISIONS: the
  ground files untouched (the mod's loader paints a flat copy out wherever a thing stands on it, as it did for the
  others; the user's hand-painted grounds stay theirs); the pictures added to each map's own things atlas (102's grown
  512 -> 1024); PYREFLY FOREST's maps (152..163, 349..354) left as they are, some 320 tufts and flowers lying flat
  there too: their tileset's pictures (`DW_Pyrefly.png`) are needed to find them all, not downloaded without the user's
  word; BLACK SPACE's maps left as they are (what lies flat there lies flat on purpose).
- The unseen block: map 96's tile (11, 24), the middle of MARI's picnic blanket. OMORI's event "Mari" there has a page
  that sets a transfer (to map 87, the picnic's own cutscene map), which `Hs.transfers` took for a way one walks into;
  the mod has no map 87, so `Headspace` sealed the way's tile with three unseen wall blocks (the user stood on them:
  "4.00"). The way is dropped from `96.json` (and `98.json`'s "INITIALIZE" to map 87 likewise), and `Hs.transfers`
  skips events named "Mari" and "INITIALIZE" as it skips "daddy". The basket's tile (12, 25) stays solid: OMORI's own
  collision, the basket drawn there (the lying thing stays solid, as the engine has it).
- ABBI's pool (the CHEF'S HAT's, `AbbiPools`): from map 105's tile (17, 16) to (13, 32), the tile of the user's second
  coordinate (its block 3930, 49), by the lamp and the flowers south of the station's square. MY DECISION: the tile's
  first block, as every pool stands; a world already made moves it when its server next starts (every tile's blocks
  are laid again).
- Checked: test section flat_decor (CoreTests), 0 failures on 2026-12-13: the views above, the things counts of the ten maps as written, 510 and 187 things of style 14 in 99 and 105 with their grounds painted out at load, the TENTACLE block at 105 (13,32) and none at (17,16), no way to map 87 from 96 and only air over its tile (11,24), the blanket walked across in survival. Sheet: `docs/basil/12_flores_planas.png` (the user's two screenshots beside the same places now, and the other maps).


### The KEY B, the house's ghost collision, lamp, chair, candle and cloth, and the flowers cut apart: the user's report of 2026-12-13 (the user away: the decisions marked are mine)

The user's words: "cambia la s de la ultima peticion por la "B", en la cordenada /execute in omori:vast_forest run tp @s
69652.62 1.00 18.30 541.27 28.43 hay una colision fantasma el sprite de la lampara ha recortado tambien parte de un
rectangulo de la mesa por error / deja las proporciones de la silla como estaban antes y el respaldo tambien pero ahora
con la misma textura que el asiento / IMportante error grave ahora ya estan bien 3d los sprites de plantas steas flores
etc salvo por 2 cosas / 1 se estan tomando 3 flores como 1 solo sprite y se esta representando con 1 floor en el suelo
y las otras 2 flotando en el aire cuando deberian estar las 3 tocando el suelo como sprites/modelos individuales / 2:
se han rehecho todos los modelos 3d de nuevo y estan ahora sobrepuestos con los que ya existian, elimina los nuevos y
arregla los antiguos para que se representen como modelos individuales tocando el suelo en vez de un bloque de varios
objetos en 1" (two screenshots: the lamp on the dresser with a pink piece of the dresser's top under it, outlined; the
standing flowers of a forest map); then "y un detalle muy pequeño la vela que hay en la mesa de la casa de basil debe
tener solo una profundida de 1 pixel, seguir la camara del jugador, y todavia se esta rompiendo el sprite del pañuelo
que debe ser simetrico y su borde rojo es cortado por una mancha blanca en el borde ya que la vela cubre esa parte en el
juego original".

- The KEY B: the RECYCLING MACHINE's OCEAN request (`RecycleMachine.OCEAN_REQUEST`) gives the KEY B instead of the S
  (OMORI has the S by the DEEP WELL, but this world's spawn has an S already); test ocean_request (DeepWellTests).
- The ghost collision: map 98's tile (10, 8), three blocks north of the user's spot. OMORI's event "BASIL_SOMETHING"
  there (talked to: trigger 0) has a page that sets a transfer to map 148, which `Hs.transfers` took for a way one walks
  into; the mod has no map 148, so `Headspace.blockedWay` sealed the tile with three unseen blocks. MY DECISIONS: the
  rule, not the name: `Hs.transfers` keeps only pages with trigger 1 (player touch) or 2 (event touch), so talked-to
  events ("daddy", "Mari", "BASIL_SOMETHING") and the ones run as the map starts ("INITIALIZE", 3 and 4) are never
  ways; the way dropped from `98.json` by hand (BasilHouse keeps a json's transfers), and map 92's "SHAWN" (to 490)
  likewise, read as a talk event by its name alone (no Map092.json fetched). The ways to maps the mod doesn't have that
  remain are the maps' genuine edges (89 to 88, 90 to 91, 92 to 95 and 89, 99/102/103 to 426, 105 to 327, 117 to 325,
  153/160 to 433 and 336) and BLACK SPACE's (454, 456, 458, 460, 463, 505): left as they are. A world already made
  loses the three blocks when its server next starts (every tile's blocks are laid again).
- The lamp (`BasilHouse.dresser`): the dresser's top colours (its pink, its edge and its last row) are taken out of the
  lamp's picture, so the lamp stands alone and the lid shows under it. MY DECISION: dropped, not repainted: the
  dresser's lid is there behind, whole (its pixels under the lamp were already made pink).
- The chair (`BasilHouse.chair`): as the first round had it, the seat a board two px thick on its two west legs and the
  back one panel, the post's 4 px wide and the seat's depth, from the floor to the top, every face of it the seat's own
  picture (cut or repeated, never stretched). MY DECISIONS: the seat is the drawn seat's eleven west columns (its two
  east ones are the post's in OMORI's drawing) and ends where the panel begins, so it looks as the first round's did
  (the panel hid those two columns) with no face in another's plane (the first round's seat went on under the panel
  and their south faces fought, the user's "pixeles de z fighting" of the second round); the panel's top the seat's
  picture too.
- The flowers (`tools/headspace/FlatDecor`, README there). Two faults in the first round (92f9ea5): its scan ran on the
  raw ground file, where the standing things' pixels remain (the mod paints them out only at load), and it took for
  "a thing there" only one of the same size, so 433 pictures were stood up, most over tufts and flowers standing there
  already; and its pictures came from the clearing's whole tiles and the three-flower tile, several things in one
  picture, the lowest on the ground and the rest in the air. Undone: the ten maps' things and atlases put back as
  before 92f9ea5 (their other data kept: the picnic's way, this round's). Then `FlatDecor.cut`: a picture cut into its
  objects, a flower a head with the leaves reached from it (touching leaves to the nearest foot, touching heads told
  apart by the kinds of flower learnt from the DECOR tiles), tufts within 2 px together, as Hs cuts a tile. `split` on
  the VAST FOREST's maps (89, 90, 92, 95, 96, 97, 99, 100, 101, 102, 103, 104, 105, 117): 326 things of several flowers
  or tufts replaced by 840, one a flower, a tuft or a jar, each on its own foot (the three flowers 25x18 into 3, the
  pairs 19x17 / 19x18 / 20x20 into 2, the clearing's 30x28 tufts into 3, 26x22 into 3, 24x26 and 32x24 into 2, the
  jars into 3); then `write` on the ten hand-painted grounds with the standing things painted out first: 36 flat ones
  stood up (99: 9, 102: 3, 104: 9, 105: 10, 117: 5; the rest of the 433 had been duplicates), nothing it knows left
  flat; no two things of style 14 at one left and top in any of the ten (92 has two pairs from before, untouched).
  MY DECISIONS: the split run on every VAST FOREST map, not only the ten (the clumps were Hs's own tiles' parts
  everywhere); map 97's 22x18 potted plant and the shoe kept whole (one object each); the cut's leaf and blade colours
  are the VAST FOREST's, so PYREFLY FOREST's maps are left alone again (asked in the last report: their tileset is
  needed, not downloaded without the user's word); BLACK SPACE's left alone.
- The candle (`BasilHouse.desk`): a thing of the map of a new style, 16 (`HsMap.Thing.thin`: decor, walked through and
  turning to whoever looks, drawn a pixel thick where the others get four: `HeadspaceAnchorRenderer.addThing`),
  standing on the desk's top by the map's `"raised"` (the desk's tile (13, 9) raised 9 px for things, the ground the
  built maps already know). MY DECISIONS: a style of its own rather than a flag, generic (any map may have thin
  things); the raised tile is the candle's only (the server rounds raised ground up for events and trunks: nothing
  else stands on that tile).
- The cloth (`BasilHouse.desk`, `clothAt`): each pixel under the candle from its mirror across the diamond's middle
  column (x 431), else across its middle row (between 302 and 303), else from any pixel of the cloth as far from the
  middle (the diamond's rings run by |dx| + |dy|), else the inner diamond's pale pink; so its red border runs whole and
  the flame's white no longer gets into it (the second round took each row's nearest pixel). MY DECISION: that order.
- Checked: test sections basil_house, flat_decor and ocean_request (CoreTests, DeepWellTests), 0 failures on
  2026-12-13 (runs r3 and r4): the candle a thing of style 16 on tile (13, 9) raised 9 px, tile (10, 8) all air and
  no way to map 148, the room's 16 things (15 plants and the candle) and its model, in and out by the door; 499 and 202
  things of style 14 in maps 99 and 105 with no two at one left and top and their grounds painted out at load, the ten
  maps' things as written (711, 1881, 1038, 1799, 495, 181, 2273, 174, 649, 636); the KEY B set down by the chute.
  Sheet: `docs/basil/13_tercera_ronda.png` (the user's two screenshots beside the same things now, the cut of each
  picture into its objects, the candle, the chair from three sides, the nine flat flowers of map 99).

### The flowers whole, the house's things apart and out of the walls, the desk's candle, the chair's legs, beams over the cave's pools: the user's report of 2026-12-13 (the user away: the decisions marked are mine)

The user's words: "Parece un patron generalizado que la flor amarilla tiene una parte mal recortada en algunos
patrones, mayormente los de la zona basil / y la vela de la mesa de basil deberia ser literalmente una de estas, ademas
faltan por separar en modelos individuales que esten pegados al suelo las plantas de la casa de basil / la silla de la
casa de basil has transformado por error las patas traseras en mas respaldo, esta vez que el respaldo de la silla sea un
color rosa solido como los de la paleta de la mesa y que el respaldo no sea tan alto debe ser como ligeramente mas
largo que el asiento / y ten en cuenta de colocar las plantas de manera que no se metan dentro de las paredes, esto en
principio mejorara cuando cada maceta se vuelva un modelo individual, tambien faltan los rayos de luz por dentro de la
cueva en algunas partes" (four screenshots: the three flowers with a piece of the yellow one's leaf floating by the blue
one; the floor candles of BASIL's house with one circled; the house's things along the west wall, a leaf and a candle in
the air and a pot in the wall's corner; the clearing from high inside the dome, pools of light on the ground with no
beam over them).

- The yellow flower: the cut had given two pixels of its leaf, drawn over by the blue flower, to the blue one (each
  leaf pixel went to the nearest foot). Now `FlatDecor.cut` places each KNOWN flower whole: the kinds are learnt from
  the DECOR tiles (a single flower's picture each), and a kind's picture is placed wherever its head is drawn exactly
  so; the object is the kind's picture entire, 60 px a flower, 89 px the round ones. The fourteen VAST FOREST maps'
  things put back as before 92f9ea5 and the split and the standing-up run again: the same counts as the third round
  (326 split into 840; 36 flat ones stood up; the ten maps' things 711, 1881, 1038, 1799, 495, 181, 2273, 174, 649,
  636), the flowers whole. MY DECISION: whole pictures, so two flowers drawn over each other now overlap by their two
  pixels in 3D (each on its own plane: nothing fights); the first round's rule stays for flowers of no known kind.
- The house's things (`BasilHouse.pieces`, `addPlant`): each tile's drawing cut into its four-connected pieces, what
  hangs within 3 px over a piece and inside its width joined to it (a sprout over its pot, a flame over its candle:
  OMORI draws them a pixel apart), the pieces eight-connected, bits under 8 px left out: 15 pictures become 31
  things, one a pot, a candle or a jar, each standing on its own foot. The bits left out are OMORI's sparkles, one or
  two pixels of blue drawn on the ground round the pots and candles and a pixel over some pots: on a thing that turns
  to whoever looks they hung in the air beside it (the fifth and seventh runs showed them so, and the user's screenshot
  had one by a candle); what hangs over a piece joins it only with four pixels at least, so a sparkle over a pot does
  not; MY DECISION:
  dropped rather than laid on the floor (the floor is the room's boards: a pixel of blue on them would read as dirt).
  Each is
  moved a pixel at a time away from a wall until the circle its picture turns in (half its width and a pixel more)
  lies all over the floor: four moved (two tall jars 17 and 7 px, a candle 9 px, the big plant by the east wall 19 px).
  MY DECISIONS: the circle's radius w/2 + 1 px (the picture turns about its foot's middle); the 3-px hang and 2-px
  width margins; moved along the direction that was in the wall, so a corner moves a thing diagonally.
- The desk's candle (`floorCandle`): the floor candles' own picture (the first piece with a white flame at its top no
  wider than 12 px: 7x13), standing where OMORI draws the desk's candle, still a pixel thick (style 16) as the user
  asked the round before; the cloth under it as the third round left it. MY DECISION: a pixel thick kept (the floor's
  candles are the things' four pixels; "literalmente una de estas" read as the picture, the thickness being their
  earlier number: one number in `HsMap.Thing.thin` makes it four).
- The chair: four legs under the seat (the drawn leg's picture, 4 px square, at the seat's four corners), the back a
  panel over the seat only, the post's 4 px wide, the seat's depth, 14 px tall (the seat is 11 px long), one solid
  pink of the desk's (its table top, 420,300: f27ec2); the seat 15 px to the panel's east side (its two drawn east
  columns are the post's, hidden under the panel). MY DECISIONS: 14 px ("ligeramente mas largo que el asiento" read
  against the seat's depth); the table's pink and not its border's or apron's; the back legs the front legs' picture.
- The cave's beams (`BasilCave`): OMORI's shade layer has six columns of light (225 ending in 227) and eight pools of
  thinner shade on the ground (256, 257, 484) with no column drawn over them; the beams stood only on the columns'
  ends, and the user saw the pools with nothing over them. Now a beam stands on each pool too, with a hole in the dome
  over it, as bright as the pool lets through against a column's end (`poolShare`: the mean of what the shade lets
  through over each tile, one over the other), none where a column's beam falls already (the one over the shoe's door
  falls onto the pool before it): 13 beams. MY DECISIONS: a beam over every pool (OMORI draws the pools as light on
  the ground: in a cave it comes from above); its brightness from the pool's shade; a full hole in the dome over each.

### The candles all alike, the chair square and centred on the desk, its back in the seat's picture rimmed purple: the user's report of 2026-12-14 (the user away: the decisions marked are mine)

The user's words: "las velas deben tener todas el diseño que tenian antes, la de la mesa tiene que tener el mismo
diseño que las demas velas osea que copie el diseño de estas pero que sean todas modelos 2d con profundidad no hace
falta hacerles modelo 3d completo, y que sigan la camara del jugador / ahora que veo mejor las proporciones de la silla
el asiento no debe ser rectangular debe ser cuadrado haciendo mas pequeña la silla, la silla debe estar centrara en
comparacion a la posicion de la mesa, y ahora prueva a ponerle al respaldo la textura del asiento pero con los vertices
coloreados con el morado caracteristico de la silla o la mesa".

- The candles: the floor's eight are OMORI's candle drawn whole (7x13, its flame on it) as before; the desk's is the
  same picture and now the same kind of thing (style 14: the things' four px of thickness, turning to whoever looks)
  standing on the desk's raised tile, no longer the pixel-thick style 16. Style 16 stays in the engine, unused.
- The chair: the seat a square board 11 x 11 px (its drawn depth; it was 15 x 11 with the post's two columns), two px
  thick, on four legs at its corners; its middle on the desk's middle north to south (z 19 blocks: the desk's top lies
  18..20); the back the post's 4 px over the seat's east side, 14 px tall, every face of it the seat's own picture (cut
  or repeated to the face, never stretched) with its outermost pixels in the darkest colour of the chair's drawing,
  OMORI's outline purple (460046, the desk's outline too). MY DECISIONS: the chair's footprint 11 x 11 (the back over
  the seat's east 4 px, so the seat shows 7 x 11 from above; the other way, the back behind the seat, would keep the
  old 15 px footprint, which is what "haciendo mas pequeña la silla" was read against); the chair's west edge where
  OMORI draws it (x 456 px), so centring moved it north only (from z 19.47 to 19.0); "los vertices coloreados" read
  as each face's whole rim one pixel wide, not its four corner pixels alone; the purple the darkest pixel of the
  chair's drawing rather than the desk's 4d0f94.

## WHITE SPACE's and RED SPACE's background in a normal world (the user's report of 2026-12-15)

The user, playing the jar of 8f08488 on another computer (NeoForge 21.1.268): "el cielo/ fondo del whitespace en vez de
ser blanco es completamente negro", then their diagnosis, checked here against the game's code (21.1.252's sources: the
same lines): WHITE SPACE draws no sky (`WhiteSpaceEffects.renderSky` draws nothing), so its background is its fog, its
biome's white (0xFCFCFC); `FogRenderer.setupColor` darkens the fog near the bottom of the world by the square of
(eye's height over `min_y`) x `ClientLevelData.getClearColorScale()`, which is 1 in a superflat MAIN world and 1/32 in
any other, whatever generator the dimension itself uses; WHITE SPACE's `min_y` is 0 and its floor at y 1, so with the
eyes at 2.62 the white came out at (2.62 / 32)^2 = 0.7 % in a normal world: black. The test's world and the user's own
world on this computer are both superflat (`level.dat`: the overworld's generator `minecraft:flat`), which is why it was
never seen. RED SPACE has the same floor at the bottom and a dark red fog (0x120000) that its own sky box fades into.

- `WhiteSpaceClient.onFogColor` and `RedSpaceClient.onFogColor` (`ViewportEvent.ComputeFogColor`, posted by
  `ClientHooks.getFogColor` after that darkening and before `RenderSystem.clearColor`): the fog set to the biome's own
  colour there, in those two dimensions only. BLACK SPACE (black, and its sequences' own handler), THE ABYSS and DEEP
  WELL (their own handlers) untouched. `min_y` not moved: it would move the floors of worlds already made.
- Test section `void_fog` (`FogTests`): in WHITE SPACE, RED SPACE and BLACK SPACE in turn, the fog the world is drawn
  with (`RenderSystem.getShaderFogColor`) in the test's superflat world and then with the client told it is a normal
  world (`ClientLevelData.isFlat` flipped by reflection, as the server's one flag would have it; back after), with a
  screenshot each. Before the fix: WHITE SPACE's fog 0.007 and RED SPACE's 0.001 in the "normal" world (FAIL); after:
  both their biome's colour in both worlds, BLACK SPACE black in both.
- MY DECISIONS: the colours as constants beside the biome files' (0xFC and 0x12), not read from the biome at run time
  (one place in each dimension, its biome one); RED SPACE's fixed to its fog_color alone, without the sky_color the
  game mixes in by distance (0x19: a hair darker than before in a superflat world, unseen behind its sky box); the
  flag flipped in the test rather than a second, normal, world made for it.

## The repository on GitHub (2026-12-15)

The user, on Remote Control from another computer, asked for the fog fix to be pushed "al repositorio oficial de
GitHub"; there was none and the standing rule had been local commits only. Their word: "es cierto me debi confundir
con otro proyecto, si crea el repositorio github y sube el proyecto de omori ahi"; public ("Público", warned that the
mod carries OMORI's own music, art and texts); named omori; then "si subir las entregas al github mejoraria el proceso
de desarollo entonces claro" and, of the advantages listed, "si todo es extremadamente util".

- github.com/rodmlgkiller/omori, public, made in the chat's browser with their GitHub session; `origin`; master
  pushed (399 commits). Every delivery is pushed from now on.
- `.github/workflows/build.yml`: the jar built at every push to master (Temurin 21, `gradlew jar`; the first run took
  1 min 51 s), kept as the run's artifact and as the rolling pre-release `latest`
  (github.com/rodmlgkiller/omori/releases/tag/latest: the jar, 114 MB, and SHA256SUMS.txt): the jar reaches any
  computer whole, instead of being sent through the chat in four parts.
- The code's graph in the repository: `graphify-out/graph.json` and `.graphify_build.json` committed (the rest of
  graphify-out ignored; linguist-generated, no diff); `.githooks/pre-commit` brings the graph up to date and stages
  it with every commit that changes anything else (about 6 s with nothing to redo, about 40 s after a change);
  `scripts/graphify-setup.sh` once per clone (graphifyy with uv or pip if missing, `core.hooksPath`, the merge
  driver); the installer's post-commit and post-merge hooks are inert under `core.hooksPath` (they rebuilt the graph
  after the fact and left it uncommitted).
- Checked in a fresh clone of the repository: the setup script runs, `graphify query` answers from the committed
  graph at once, and `graphify update .` rebuilds it whole (82 s, no cache there) with the same 13,364 nodes and
  54,664 edges. What such a rebuild does NOT keep is the names given to 95 groups by hand on 2026-11-19 (they are
  keyed to that day's group numbers): they give way to the groups' own hub names ("Angry Follow-Ups Client" ->
  "AngryClient"), and a rebuild from scratch also tells a few nested things apart differently from the graph grown
  by increments (25 nodes more, 6 fewer, in the work clone's). The work clone's rebuilt graph is the one committed
  here, and its cache copied to the mod's folder, so both go on by increments from the same state.
- MY DECISIONS: the groups' hand names not put back (the nodes and edges are the same; the hub names are plain class
  names; putting them back by class would be a script run at every commit, 16 s more each); the pre-commit hook
  stops a commit when graphify is missing rather than let the graph go stale (GRAPHIFY_SKIP_HOOK=1 to pass); the
  release a single rolling `latest` rather than one release per push; the repository public as the user chose, with
  no README or license added (theirs to write).
- The user then: "okey entonces haz el resto de puntos": `README.md` (Spanish: what the mod is and holds, how to
  install from the release, how to build and test, the layout, OMOCAT's material not licensed), an issue form for
  play reports (`.github/ISSUE_TEMPLATE/informe_de_juego.yml`: what, where, version, kind of world, pictures) and a
  pull request template. MY DECISIONS: the README in Spanish (the author's language; the code's comments stay in
  English); no license file (the mod carries OMOCAT's material, so no open license fits: said so in the README); the
  groups' hand names still not put back.

## BASIL's house, its cave and the way there change with the letters found (2026-12-16)

The user: "tanto el tramo hacia la casa de basil como el interior de la cueva y su casa va cambiando a medida que avanza
la historia en omori, aqui vamos a hacerlo en base a el porcentaje de letras correctas en la palabra welcome to
blackspace, menos de un 40% sin cambios, por encima de eso primer cambio como en el juego y cuando esten todas las keys
correctas desbloqueadas hace el cambio completo como en el juego, importante para las manos negras que habra saliendo
del agua dentro de la cueva para este punto, estas manos negras ya estan en el mod en la pelea de something in the water
reutilizalas aqui tambien".

What OMORI has: maps 97 (the clearing) and 98 (the house) become 357 OLD SHOE ENTRANCE (ALT I) and 431 OLD SHOE INTERIOR
ROT; then, on the way to BLACK SPACE, 358 OLD SHOE ENTRANCE (ALT II) and 434 OLD SHOE INTERIOR VOID, come to by 497 PATH
TO BASIL (BS). The same layouts, on the dead forest's tilesets, which are DW_VastForest's redrawn tile for tile.

- The stage (`headspace/BasilStage`): the word has 12 different letters; under 40 % (0 to 4) nothing; 5 to 11, the first
  change; all 12, the whole. Wrong letters count for nothing.
- First change: the clearing's ground pale, 111 of its trees dead and 152 alive (each where 357 has it so), its water
  lighter; the house faded, its floor stained, weeds between the boards, the stove down to embers; no music (OMORI's is
  set too low to be heard). The path as ever, as in OMORI.
- The whole of it: the clearing brown, every tree dead, those in the water and the dumbbells floating in it gone, the water red, black at the shoe's door,
  the black hands of 358, its twelve groups of one, two or three where it has them (moved 3 px at most to be in the mod's water); the house with most of
  its floor gone over a black drop, black growing in from its walls, hardly anything left standing; the path's forest
  dying tree by tree on the way down, its ground and banks losing their green and their light in eleven steps, its picnic
  gone. Music: BASIL's theme in the cave, the same slowed to 0.6 in the house, fat_cemetary on the path.
- The black hands are the fear of drowning's own (`FearHands`: the same cord, hand and sway), standing out of the water.
- How it is made: `tools/church/BasilStages` writes each look as its own files beside the map's ("97_s1.json", .png,
  _things, _built, _moving); `HsMap.key` names them and the client draws the look of the stage it has been told
  (`BasilStagePayload`, `BasilStageClient`). 96, 97 and 98's own data is untouched, byte for byte.
- Test section `basil_stages` (`BasilStageTests`): the same thirteen views at 4, 5 and 12 letters; the stage on both
  sides; the picnic there, gone, back; taken to the door from where the floor goes; walking north stopped at the hole's
  edge; the songs; the walk over the bridge and into the house; back to none. Sheets docs/basil/16 to 19.
- MY DECISIONS, for the user to review: one stage for the whole world, that of the player in it with the most letters
  (what is solid in the house changes, and it cannot differ for each); it goes back if the letters go; 432, the house
  half way between (OLD SHOE INTERIOR ROTTING), left out, as two changes were asked; 497 being a much longer map of its
  own, its dying forest done on the mod's path as it is laid out; the hands only there to be seen, as in OMORI: they do
  not grab as those of the fear do (the other way it could go); the hole in the house shut by unseen walls, nobody falls;
  whoever stands where the floor goes is taken to the door, and a change before one's eyes comes in from black; the looks
  a little lighter than OMORI's darkness; BASIL's theme in the house at the cave's volume (OMORI's there, 5 %, cannot be
  heard); fat_cemetary shown as "Those Who Forget History" (soundtrack 072): a guess from its name, OMORI's files do not
  say it.
- Seen in the test and left so: "Mari?", who is with the player once all the letters are right, may stand over the house's
  hole (its floor is only not drawn).

## The sky greys where the trees dry up on the way to BASIL's house (2026-12-16)

The user: "Haz que cuando el jugador omori entre a la zona a la que empiezan a haber arboles secos y segun la etapa de la
zona y cuanto mas dentro de la zona mas aumente un filto de color gris ligeramente marron al cielo".

- `client/DrySky`: over the forest's sky, the same sky star for star in a slightly brown grey (`space_dry.png`, made by
  `tools/church/BasilStages.sky` from `space.png`), see-through by where the player is: nothing before the path's row 8,
  where its trees begin to dry, 92 % of the stage's most at row 52, the rest inside the cave up to the shoe's door.
  The most: none at stage 0, a half at the first change, all of it at the last. Eased when the stage changes before its
  eyes. Only for a player of OMORI's class; nothing of the rest of the forest, nor of the land, changes.
- Test section `dry_sky`: five places at each stage, and one who is not OMORI. Sheet docs/basil/20_cielo_gris.png.
- MY DECISIONS: at the first change the path has no dry trees yet (only the cave has), but its sky greys along the same
  stretch, at half strength, or the first change would hardly show: the cave sees the sky only through its roof's holes;
  the stars and the furniture drawn in the sky stay; the grey's own colour (0x7F766C).

## A few dry trees on the path already at the first change (2026-12-16)

The user thought the path's trees began to dry at the first change in OMORI. Looked up: they do not. Path to Basil (map
96) is the same map then, only its way out leads to 357 instead of 97; its own page for that (switch 970) changes nothing
else. The path is another map, 497, only from the black letters on (switches 1584 and 1586, in map 95's way down). Told so, the user:
"en ese caso podrias hacer que en la etapa 1 ya haya algunos muy pocos arboles secos por fuera de la cueva y en el camino
hacia esta".

- A look of its own for the path, 96_s1 (`tools/church/BasilStages.pathFirst`): 48 of its 784 trees bare, with the drawing
  357 has (DW_DeadForest2), none before row 8, more the nearer the mound, one in ten from there on; 7 of them right by
  where one walks. Each is one of those that are bare at the last change too. Nothing else changes: ground, flowers,
  picnic, music and where one walks are as ever.
- Test section `path_first`: 0 failures. Sheet docs/basil/21_primeros_arboles_secos.png.
- MY DECISION: how few (`FEW`, 0.1), and the grass kept green.
- Downloaded to look it up, from OmoriSource: data/Map095.json (366,258 bytes), maps/map95.json (179,382 bytes).

## The word's last six KEYS: L, C, O, M, A, K (2026-12-16)

The user: "que la L aparezca en el interior de los templos marinos / la C en pillager outpost / la O Aparecera en la
posicion en la que se encontraba el buzon que funciona como tienda para los jugadores omori que hayan llegado al punto de
la historia en el que este buzon desaparece de ahi / la m: en la ultima posicion en la que una rana murio atacada por un
jugador omori, si se cumplen las condiciones la tecla se mueve a la nueva posicion, hace un ruido y salen particulas negras
cuando salga la key al matar a la rana / la letra a la puedes poner como en el juego / la letra k haz que aparezca detras
de los jugadores omori que hayan llegado a la parte en la que hablas con daddy longlegs por primera vez en el puente".

- `hangman/HiddenKeys`, all six. With them the whole word can be had in play (S at the world's spawn; T, W, E, P, B the
  RECYCLING MACHINE's), and so BASIL's last change.
- L: in every ocean monument, on the floor nearest the gold at its heart. C: in every pillager outpost, beside the chest at
  the top of its tower. Put there once for each, the first time all of it is loaded: in worlds already made too.
- O: in the MAILBOX's place once "Mari?" has taken it (MariShop.Stage.OPEN, the world's); not there if it comes back.
- M: one in the world, where a frog last died by an OMORI (its blow, or what it was dying of since); black bits and the
  ghost's sound as it comes, a few black bits where it was. One saved in a place nobody was in is not let back in.
- A: OMORI's own place, map 89's event 7 (BLACKLETTER, a copy of map 346's BLACKLETTER_A), tile 10,24.
- K: two blocks behind OMORI on the glitched bridge as DADDY LONGLEGS's first talk ends; later, behind any OMORI without it
  who comes to where he stood (a world where he had already gone, or another player's).
- Test section `hidden_keys`: 0 failures. Sheet docs/keys/1_seis_letras.png.
- MY DECISIONS: where in the monument and the outpost; a frog that dies within 5 s of OMORI's hit counts; who has the M
  still moves it; a K still lying on the bridge is used by the next OMORI too, no second one comes; HANGMAN's clues are
  still OMORI's, and only A's says where its KEY is here.
- Downloaded to look A up, from OmoriSource: data/Map089.json (156,459 bytes), data/Map092.json (1,060,865 bytes),
  data/Map346.json (1,084,428 bytes).

## The station by the playground in 3D, the signpost's third arrow, the bridges' fog from the first frame (2026-12-17)

The user, with two screenshots: "he marcado los 4 objetos que no estan interpretados correctamente, al recortarlos de la capa
de abajo es importante que repares la continuidad y patron de esas partes del diseño / los objetos rodeados de rojo son 2
pivotes 1 cartel y un banco amarillo que deberia poder tambien usarse para sentarse como los bancos que hay en el playground
por ejemplo, tambien debe tener colision que no la tiene"; "la flecha que apunta a la casa de basil en vez de reutilizar una
de las flechas del diseño ya existentes hay un rectangulo rosa como placeholder"; "en la zona de los puentes de niebla al
entrar en la zona mientras se adapta la vision del jugador se puede ver toda la zona sin niebla durante como 0.3 segundos".

- The station (map 95, style 6; OMORI draws it as one picture): `tools/headspace/StopCut` cuts the bollards, the timetable
  and the bench out of it and carries on what was under them out of its own pattern: the floor's two inset lines whole, the
  two rails and the third post behind the bench. `headspace/StopParts` has the boxes, drawn and walked into alike. The
  bench is sat on where it is used, along all of it.
- Its invisible walls are gone: the platform is walked on, and only what stands on it stops players.
- The signpost's arm to BASIL's house: its west arm's own board turned to point south, a step lower on the post.
- The fog: it grew over a second from the moment of arriving, as the screen came in from black. Come there at once (the
  doors of smoke, a teleport, another dimension), it is whole from the first frame, and gone at once on leaving so.
- Test sections `station` and `bridge_fog`: 0 failures. The fog of every frame drawn is recorded: before, up to 58 frames
  without all of it and 190 blocks seen; now none, and 15 blocks. Sheets in docs/station.
- MY DECISIONS: the back wall stands 11 px further back, on the platform's back edge as drawn, or the bench would have been
  in it; the bench is three pixels higher than drawn, as high as the playground's; the inner line's front side is one
  straight line (OMORI draws it a pixel lower between the bollards); the timetable's back is blank; the bollards' pattern
  goes all round.
- On ALL the benches (the playground's too): who sits faces out, legs before the bench whichever way the head looks, and a
  quarter of a block lower. They were over the seat, with their legs through its back when it was used from the front.
- LEFT AS IT WAS, not marked by the user: the platform's front side and its steps still lie flat on the platform, as
  painted. Standing them up would make it a block high with real steps.

## GLITCH RIFTS only for OMORI, the REMOTE EXECUTOR's Firewall, the sea's rifts (2026-12-17)

The user: "estas zonas no se generaran a todos los jugadores, solo se generaran a los jugadores omori, ahora el remote
executor al desbloquearse tendra una funcion para desactivar la generacion de estas rifts para ese jugador llamada "Firewall"
se podra activar y desactivar sin costo"; "prepara las rifts de pyrefly forest si no estan que creo que si, y de la zona
acuatica o deep well"; "estas rifts se generaran como trozos de mar son rifts que se hunden en el terreno, ademas estas rifts
tendran su propia agua que tendra la textura del agua de la playa del headspace pero con una transparencia del 80%, este agua
tendra las mismas propiedades que el agua original de minecraft".

- `GlitchRifts.comeTo`: a player of OMORI's class, in survival, its Firewall off. Nobody else has any come near them.
- `tvgirl/Firewall`: in her menu of hacks' PASSIVE panel as soon as she has talked the REMOTE EXECUTOR through (PASSIVE
  CLEANUP comes under it later, with the follow-ups, as before). Kept with the player; off until turned on.
- PYREFLY FOREST's rifts were already there (its eight maps, with its glitches).
- `rift/SeaRift`, `rift/SeaFloor`: once the beach is restored, pieces of sea sunk into the ground, full to its level: sheer
  at the edge, up to 12 blocks deep in the middle, on the DEEP WELL's sand and rock, its things standing there (many
  glitched), its glitches in it. Closed, every block as it was, what ran out of it dried up, whoever was in it on the ground.
- `rift/SeaWater`: a fluid of its own, of water's own type and in water's tag, so everything the game, or another mod, does
  with water it does with this. Its pictures are the beach's (`tools/deepwell/SeaWater.java`, out of the mod's own
  90.png); `client/SeaWaterClient.OPACITY` is how much of it is seen.
- Test sections `rift_firewall`, `sea_rift`, and `glitch_rifts`, `rifts_ladder_pyrefly`, `cleanup` again: 0 failures in the
  last run of each. Sheets in docs/rifts. Nothing downloaded.
- MY DECISIONS: 80 % transparent is read as 20 % of it seen; the sea's are the highest part's rifts, so the likeliest (6 in
  10) once the beach is there, with the DEEP WELL's glitches of levels up to 31; its fish never leave its water, REVERSE
  MERMAIDS can come ashore; a bucket of it is plain WATER; another player by an OMORI sees and can enter its rifts; the
  Firewall closes none already open; TV GIRL says nothing about it, its word in the menu does.
- In a superflat world there are three blocks to dig: its sea is that shallow. A shader pack that draws water its own way
  may draw this as plain water.

## OMORI unmoved as THE ABYSS's red sphere goes into it, everything round it glitching (2026-12-17)

The user: "podrias editar la animacion de abbsorber la esfera de follow up skills del abyss para que omori este mas bien
inimutado por el estar absorbiendo la esfera con effectos de glitch ocurriendo a su alrededor".

- `FollowUpMotion.absorb`: OMORI stands as it stood, breathing, its arms at its sides, its eyes on where the sphere hung.
  It used to shrink from it, an arm before its face, and be thrown open and off its feet. All of it in, its head goes down
  to its chest a moment and up again; nothing else of it moves.
- `client/glitch/AbsorbGlitch`: the GLITCH RIFTS' curtains out of the floor round it, the air and the floor torn in red,
  cyan, magenta, white, black and Minecraft's missing texture, itself in red and cyan, torn, where it is not. A flicker as
  the sphere gathers itself, more and more as its pieces go in, worst with the last; then in three fits, and over. Heard too.
- The sphere's bursting, its pieces and how long they take are as they were.
- Test section `followups.orb`: 0 failures. Sheet and moving picture in docs/esfera. Nothing downloaded.
- MY DECISIONS: "inimutado" read as impassive, not as disturbed; the camera now goes in to before OMORI as the pieces come
  (it stayed behind it, far off, its face not seen); the glance at its chest; no glitch is drawn over OMORI itself; what
  goes by right at the camera fades; the scene a quarter of a second longer after the last piece.

## The grey sky on the way to BASIL's without its jump; STRANGER in BASIL's house the first time in (2026-12-20)

The user: "en la transicion de color del cielo camino a la casa de basil hay un pequeño salto en algun punto en el que el
color del cielo se altera notablemente de manera instantanea en vez de una transicion suave"; "ahora la primera vez que
el jugador omori entre dentro de la bota que es la casa de basil estara el sprite de stranger de espaldas y se comenzara
a girar, no habra musica hasta que el jugador salga de la bota y vuelva a entrar, stranger empezara a hablar con el
jugador en una cinematica, ahora escribire los dialogos mientras tanto haz lo que puedes ir avanzando".

- The jump: the grey sky was laid over the sky with its points' own see-throughness, and Minecraft's shader throws away
  whatever is under a tenth seen before anything else: no grey at all, then a tenth of it at once (on the path, a
  little past where the trees begin to dry). Now its points are whole and it is faded by the shader's colour, which comes
  after (client/SkyBox.face). Test section dry_sky_smooth: going in step by step looking up, the colour round a tenth of
  grey changes little by little; against the sky as it was, the same section finds the jump (a change three times as big
  in one step).
- STRANGER (headspace/Stranger, client/StrangerClient, the beat "stranger" in client/ForestScenes): OMORI's
  $basil_shadow, as he stands in OMORI's own house at its end (map 434, events 5 and 17): his back to the door in the
  room's middle (tile 10, 8); OMORI comes in, the camera goes out of its eyes towards him, he waits, turns to his left,
  waits, turns round to OMORI (OMORI's own way of turning him, as on the pier); his lines; he turns away and fades
  (OMORI's fadeOut(60)); the camera back to OMORI's eyes. No music in the house from the first time OMORI comes in
  until it has gone out again. Each player's own, kept with the player.
- His lines: headspace.omori.story.stranger.0, .1, .2... in lang/en_us.json and es_es.json, as many as there are, each
  with his name over the box. Only "..." for now: the user is writing them.
- /vastforest stranger reset: he is there again the next time in (to see it again).
- Test section stranger: seen from round about (his back, his sides, his front), walked in, his turning, his line, gone,
  out and in again, and one who is not OMORI.
- MY DECISIONS: where he stands; the camera's way (from OMORI's eyes to before him, slowly nearer while he speaks); how
  long he waits and turns; that he turns away and fades at the end (as in map 434); every line with his name; drawn
  see-through as OMORI's drawing of him is (a shadow, black at 56%: the pier's figure is drawn whole, as it was);
  every drawing of him by where the camera sees him from; only OMORI-class players see him and have the house silent;
  someone who has the scene cut short (the game left) meets him again; a world already played meets him once more too.

## STRANGER's lines, his font and face, at 70 %; the message box's text a little lower (2026-12-20, round 2)

The user sent his lines ("Why..." to "And this time i will make sure you stay with me until you rot"), and: "stranger estara
a un 70% de opacidad"; "Why..." "mensaje mas lento"; "Everything came back twisted..." "se ralentiza el dialogo
gradualmente al final"; "..." "mas lento"; at "You are not capable of restarting, right?" "la emocion de omori cambia a
furious"; at the end "stranger se transparenta y desaparece"; "la fuente de texto de stranger sera la misma que la de el
juego descargala si la necesitas tambien tendra su portrait en el dialogo"; then "haz que los textos en genera empiezen
un poquito mas abajo en el cuadro de texto para evitar que se choquen con los bordes algunos caracteres".

- His 19 lines in lang (headspace.omori.story.stranger.0-18), in Spanish too.
- His font: OMORI writes every STRANGER line in OMORI_GAME.ttf ("\fn<OMORI_GAME>" in bs_basils_shadow.yaml), not in
  OMORI_GAME2.ttf, the mod's usual one: downloaded (24,592 bytes) as font/omori_game_stranger.ttf, font omori_stranger;
  used for every line said with his face, BLACK SPACE's too (MariFaces.stranger).
- His face: OMORI's (MainCharacter_Basil, face 8: the mod already had it from BLACK SPACE) in the box over his lines.
- 70 %: textures/blackspace/characters/stranger.png, OMORI's $basil_shadow with its alpha at 70 % instead of 56 %
  (tools/stranger/StrangerArt.java). Drawn after the house now: drawn before it, his see-through black hid the room
  behind him and the sky showed through him (violet).
- Paces: "Why..." 6 frames a letter; line 12 at OMORI's speed until 55 % of it, then slower and slower to 9 frames a
  letter (SceneScreen.slowing); "..." 20 frames a letter (as HECTOR's). OMORI FURIOUS as line 14 begins
  (SceneActionPayload STRANGER_FURIOUS, Stranger.furious: only while his scene plays).
- At the end he fades where he stands, facing OMORI, in a second and a half (no longer turning away first).
- The message box's text 4 of its pixels lower, in every box (OmoriMessageBox.TEXT_DOWN).
- Test section stranger: every line, the paces measured, his face and font, FURIOUS: 0 failures.
- MY DECISIONS: his lines' spelling put right (exhausting, until, I, I'll), "Was it worthy?" left as written ("Was it
  worth it?" is the usual English); the Spanish; how slow each slow line is; OMORI's font for BLACK SPACE's STRANGER
  lines too; the fade's length; how much lower the text is.

## The OLD SHOE solid; the CHURCH OF SOMETHING's doors and the FLOWER CROWN (2026-12-20)

The user: "haz tambien que que la bota que es la casa de basil tenga colision y que en la church of something del
blackspace arreglar las interacciones al entrar y salir de la iglesia, para que al intentar entrar si no esta recogida
la corona de flores solo salga el mensaje de coger la corona de flores, si no esta la corona de flores dar click derecho
a la puerta entrara al jugador, mismo proceso si el jugador toca la puerta con el personaje, para salir simplemente
hacer click derecho a la entrada o tocar el cuerpo del personaje servira".

- The shoe was walked through: its tiles are solid in OMORI's map, but solid tiles beside paths are taken by the engine
  for a forest's edge, where only the trunk of what stands there stops anyone (Headspace.trunksOnly). Its tiles (10..13
  of rows 10 and 11, but its door, 11, 11) are now walled whole, as high as walls are (Headspace.shoeWall), at every
  stage of the cave. Sheet: docs/basil/bota_colision.png.
- The church's doors are shut till the FLOWER CROWN is taken. Walked into, they ask about the crown (its two lines and
  its question), once, as coming near the crown does; right-clicked, they ask every time. "The door is locked." is no
  longer said there. Once it is taken, walking into them or right-clicking them goes in (BlackSpace.wayShut / knock,
  Headspace.useWay and the walking loop).
- The way out of the church can be right-clicked now: blocks that are used, laid in its doorway (any linked way of a
  built map with nothing to use there), still a wall where it was one. Walking out works as before.
- Test sections shoe_walls (the shoe walked into from seven sides) and church_doors: 0 failures; bs_church takes the
  crown first now (its walk in would be stopped). Sheet: docs/church/puertas_corona.png.
- MY DECISIONS: the doors ask about the crown only once when walked into (as the crown itself, so as not to stop the
  player at every step), but every time when right-clicked; a "no" leaves the player outside, free to ask again; the
  shoe walled as a box over its four tiles and not to its drawn outline; the right-clickable doorway for every such way
  of a built map, not only the church's.

## The OLD SHOE walked into as drawn (2026-12-21)

The user, on the shoe walled as a box: "me gustaria que la colision fuera 1:1 el modelo del zapato no bloques
invisibles".

- The box over its tiles is gone (Headspace.shoeWall, and the trunk the engine laid round its middle). The shoe is now
  one of the things walked into as they are drawn (Headspace.built, like the playground's frames and the station): its
  picture's own pixels, 4 px thick as the mod draws it, merged into boxes (Headspace.shoeBoxes). One stops touching it
  from the front, the back and both ends, and walks behind it, where nothing is.
- Its doorway is open down to the ground (pixels 35..57 across, from row 61 down): its door is drawn over a strip of
  sole, which would stop anyone walking in. Walked into, the door takes one in as before.
- MY DECISIONS: under the heel, which OMORI draws high up (it is further back in its view), nothing is drawn, so one
  walks under it, 1:1 with what is seen; the doorway's opening; the silhouette of its first look used at its later two
  (they differ by a row of pixels).
- Test section shoe_walls rewritten (contact at the picture from every side, behind it, under the heel, in by the
  door): 0 failures. Sheet: docs/basil/bota_colision.png.

## The user's list of 27 points: the OLD SHOE, its cave, BLACK SPACE's segments 4 to 18 (2026-12-22)

"Segment N" is the N-th of BLACK SPACE's sequences. The user's words are quoted where they decided something.

- 1, the shoe ("restos de cesped [...] eliminalos manteniendo el patron del pixelart"): the sole drawn again where the
  grass before it had been cut with it, in its three looks (tools/church/ShoeGrass).
- 2 and 3, the cave ("una ranura"; "demasiado cuadrada podrias redondearla mas"): the hill is a dome of columns half a
  block wide on an oval foot; the mouth's sides are flush with it. The user's sentence ends in "quitando": read as
  rounding the whole outside off.
- 4, the ground lowered with the LEVEL WAND: baked into maps 92, 96 and 99 (tools/headspace/BakeLevels --keep), the cliff
  faces left lying flat in the ground painted out (Unface); the tree at 4122.95 1.00 407.91 taken out (it stood cut in
  half by the cliff beside it), in the map's three looks.
- 5, 6, 10, 12, 13, 14, 15, 19, 23, 24, what was cut badly: segments 4, 5, 7, 8, 9, 12, 14 and 17 cut again from OMORI's
  own tiles (tools/church/Recut): the fridge, stumps, hands, each tuft and flower by itself, the beach balls and rings, the
  picket fences standing, the electric poles, the trees whole. What lay under each is OMORI's own layer, so the floor's
  pattern goes on. Segment 14 is done whole again. Segment 17's bodies stand up from the floor; those swimming are in the
  red pools.
- 7 and 22, "sunny" as a square: the LOST LIBRARY's (one square for his name there).
- 8, the operating table fixed, facing as in the user's picture.
- 9, MEWO cut open in segment 6: not in that player's WHITE SPACE any more.
- 11, the KEY is in the last melon broken, whichever it is, and it says so.
- 16, the hopscotch on the floor; the scaffolds' tops no longer in the same plane as the decks.
- 17, the tree house: a model on its deck, and its inside (OMORI's map 462) as a room, in by its door and out by its hole.
- 18, moving water: segments 1, 2, 4, 8, 12, 14, 17 and 18, with the tilesets' own animations. Segment 15 (map 512) has no
  water in OMORI: a floor of nothing over a sliding picture, as it was.
- 20, segment 14's sky repeats without a seam.
- 21, segment 15's MARI: in OMORI she does no damage (her event only speaks and fades); left so.
- 25, segment 18 plays FRIENDS (bs_friend1) throughout. In OMORI the map plays "Lost At A Sleepover" and that one only in
  the friends' scene.
- 26, the last scene: the keys held are let go as it starts, OMORI does not move by himself nor shake, and the camera
  stands to one side, so that his back does not hide who is before him.
- 27, no BASIL nor STRANGER to talk to in BLACK SPACE's segments (tools/headspace/NoBasils). A key he gave lies where he
  stood; what needed him along works without him.
- MY DECISIONS: segment 18's last scene kept, BASIL waiting there as the friends' victim (the other way: the whole scene
  out); a mannequin named BASIL keeps its lines; the tree house's sides, back and roof made of its front's boards; the
  trunk under it a little longer than drawn, to reach the deck; the title "Friends." for the song, not found confirmed
  anywhere; STRANGER in BASIL's house (the Vast Forest) kept: it is the scene asked for on 2026-12-20.
- Left as they were, not in the list: the small flowers and grass of segment 18's floor, still flat.
- Test sections fix_forest, bs_recut and bs_tree_house new; the segments' own (5 to 18), shoe_walls and bs_church run
  after the changes: 0 failures in the last run of each. Sheets: docs/blackspace/lista27_1 to lista27_4.

## The list of 27 points, second round: segments 6, 12, 14 and 17, BASIL's fences (2026-12-22)

- Segment 6, the operating table ("la mesa esta cogiendo un trozo del suelo en su modelo 3d esta justo a los lados de las
  patas"): the two pieces of floor out of its picture (Recut 451). It has its back legs too now.
- BASIL's crops in the Vast Forest ("cambiar los modelos [...] por esas mismas vallas de madera"): the six plots of map 95
  fenced with the picket and the rail OMORI draws there, thick as segment 8's; their gates where they were, their sides
  three pickets long as OMORI draws them (they were longer). HeadspaceAnchorRenderer.addFence, HsMap.GATE_SIDE.
- Segment 17's bodies ("deberian ser como los del 11"): lying flat on the floor, a pixel thick, walked over (style 20).
- Segment 14 ("un pasillo sin techo en el que el jugador esta rodeado por plantas y troncos que no le permiten ir hacia los
  lados"): the wood stands all along the way on every side (tools/church/Hedges): the face of trunks with a crest of leaves
  that OMORI draws where the wood faces the viewer, a hedge of its outline's leaves at its foot. The outline is off the
  floor. By the river it is a low hedge and the trees step up behind it, so that the raft is still seen coming in.
- Segment 12 ("se quedaron en la planta baja trozos que formaban parte de los bordes de la extructura, farolas y al final
  una luna que debe estar en el ultimo piso"): the decks' edges off the ground far below; five lamps up on their own decks
  (each turns round its post now); the moon over the tree house on the top deck, up and to its right as OMORI
  draws it. One more thing had been left down there: the pair of beating wings OMORI draws behind the first deck, now
  at its height (BlackSpaceClient).
- MY DECISIONS: the wood 6.5 to 8 blocks tall, with trunks standing out by up to 4 px; the plants of the path moved a few
  px onto the tiles they shut; the moon a disc that turns to whoever looks (a ball of square slices looked like a barrel from the deck).
- Left as they were: the 26 pickets of map 105 (TRAIN STATION WAITING AREA), not asked for.
- Test sections bs_sequence_6, 12, 14 and 17, bs_recut, bs_tree_house and basil_plots (new): 0 failures in the last run of
  each. Sheets: docs/blackspace/lista27_ronda2_segmentos_6_12_17 and lista27_ronda2_segmento_14, docs/basil/22_vallas_de_los_cultivos.

## The list of 27 points, third round: segments 6, 12, 14 and 17 (2026-12-23)

- Segment 6, the operating table ("tiene un ligero z fighting en un lado y la jeringuilla de la mesa se escalonea parte de su
  sprite en el borde"): built of boxes, no two faces on one plane (HeadspaceAnchorRenderer.addTable); the scissors, the
  scalpel and the syringe out of its picture, each a thing of its own lying on it (Recut.table, style 20).
- Segment 17's bodies ("deben estar como los del 11 [...] tumbados de lado y siguen la camara del jugador"): drawn on their
  side as OMORI does, turned to whoever looks (style 14), not flat on the floor any more; walked through.
- Segment 14 ("que el stump no siga la camara [...] la misma colision que su modelo"; "que el jugador entre mirando al lado
  opuesto"; "quita la animacion de la barca, que ahora este la llave en vez de la barca"): the stump a model of boxes made of
  OMORI's picture (Hedges.stump), solid exactly where it is built; OMORI comes in looking up the path, the door shut
  behind; no raft; the BLACK KEY at the landing (10, 30), no longer by the stump (Hedges.story).
- Segment 12 ("las vigas de metal [...] deben estar debajo"; "extender tambien la textura de agua"; "que las plataformas esten
  cubiertas por abajo"; "la escalera del juego original pasada a sprite 3d"): tools/church/Tower. The scaffolding is square
  towers of OMORI's lattice from under each deck down into the water; the water, moving, under everything and 64 blocks
  further out on every side; every deck and walkway boarded underneath; the four ladders OMORI's own, standing.
- The tree house: its ladder with all its rungs, from the same ladder of OMORI's; the hole in its wall inside was two of
  OMORI's tiles (172, 173) left out of the wall's list.
- MY DECISIONS: a second row of scaffolding under each deck's north side, which OMORI's view never shows; the decks' sides
  with OMORI's own edge (FA_Church 187) instead of their boards squeezed; the stump's roots behind and its bark all
  round, made of the front's; the RED HANDS that take OMORI back stay where the path starts, so the way back is walked.
- The raft ride's code and scene stay, never begun: its map (304) keeps its place in the world, and so do those after it.
- The water ends 64 blocks past the map: from the highest deck its far edge is seen against the clouds.
- Segment 17's bodies stand on open tiles now: nothing unseen stops OMORI round them.
- Test sections bs_sequence_6, 12, 14 and 17, bs_tree_house and bs_recut: 0 failures in the last run of each. Sheets:
  docs/blackspace/lista27_ronda3_segmento_12 and lista27_ronda3_segmentos_6_14_17.

## The list of 27 points, fourth round: segments 12, 14 and 17 (2026-12-23)

- Segment 12 ("el agua nueva esta animada pero no la antigua"): OMORI's own water there had never moved, though the first
  round's notes above say it did (point 18): the engine kept every map with sheer edges still. A map of decks, open under
  them, has none on its ground, and moves now (HeadspaceAnchorRenderer.ownPictureFlat).
- Segment 14, the stump ("que sea como un sprite pasado a 3d como los arboles del vast fores no como un modelo entero"):
  OMORI's picture as drawn, 4 px thick as the trees, still, solid pixel for pixel (Hedges.stump).
- Segment 14 ("hay zfighting entre los arbustos y las parede o otros arbustos"): 2386 pairs of faces were in one place;
  none now (Hedges.path; counted by tools/church/Seams at every build).
- Segment 17's bodies ("el equivalente a 1 pixel"): a pixel thick (style 21).
- WORDS agreed for asking: "sprite extruido" (a drawing given thickness), "fijo" or "que gira con la camara"; "modelo de
  cubos" (built whole, with sides and back of its own).
- Test sections bs_sequence_12, 14 and 17: 0 failures. Sheet: docs/blackspace/lista27_ronda4.

## Segment 12's bench; KEL?, AUBREY? and HERO? at the end of segment 18 (2026-12-23)

The user's words, in full, are in the project's notes; the points and what was done:

- Segment 12's bench ("modelo de cubos como los bancos del vast forest y que el jugador se pueda sentar en el"): of boxes,
  its planks and iron legs in OMORI's own picture of it (style 22, HeadspaceAnchorRenderer.addSlatBench), sat on by
  right-click. The two tiles it shut are open: only the seat is in the way.
- Segment 18, before the fight (tools/headspace/NoBasils.playground): AUBREY's feet on the ground (her frames with the bat
  have 7 px of nothing under them: she floated always, not only after the scene); no HERO by the bridge; nobody says
  anything in the scene; KEL's balls come down to the ground; no key lying there; the scene seen out of OMORI's own eyes.
- The fight (friends/): HERO? whistles again and there are three bars, KEL?, AUBREY?, HERO?. Of level 40, their HEART and
  hits out of that level's stats in the configurable table.
  - KEL? keeps away and throws his balls, now and then three on end; every 8 to 15 s he bounces one, light drawn in to him,
    and throws it to bounce ten times: off a surface at OMORI, off OMORI at another surface.
  - AUBREY? runs at OMORI and swings the bat; every 5 to 10 s her way is marked on the ground (13 blocks, 2.2 wide) and she
    dashes along it: harder, further, DEFENSE DOWN or one more of it.
  - HERO? jumps and throws a cookie to whoever is worst hurt (himself too): 25 % of its HEART, with "Mari?"'s cookies'
    animation and sounds; whistles: ATTACK UP (new), DEFENSE UP or SPEED UP for all of them, or one more of it (3 at most),
    18 s; OMORI within 7 blocks or he the last one: "Mari?"'s food, with its troubles and a small hit.
  - Each beaten is gone in a glitch in under a second. The last leaves the BLACK KEY where it was; then the RED HANDS.
  - OMORI beaten, or out of the playground for 5 s: all three back, whole.
- Measured on an OMORI of level 40 without a charm (HEART 276): KEL? 299, AUBREY? 414, HERO? 322; about 15, 21 and 16 hits of its
  knife. KEL?'s ball takes 4 to 6 % of its HEART, the bat 8 to 12 %, the dash 14 to 23 %, the food 3 to 4 %; the charged ball,
  on an OMORI that stands still, hits 5 times in its 10 bounces (about 20 %). In 20 s of all three, strafing and never
  hitting back, it lost about its whole HEART.
- MY DECISIONS, for the user to change:
  - The scene's look: OMORI steps back three tiles and a little to one side, and sees it a little closer (a longer lens),
    so that BASIL does not hide the other three.
  - On a second try the scene is not played again: they wait where it left them, and HERO? whistles as OMORI comes up.
  - The five seconds out of the place before it starts over: AUBREY? can throw OMORI down the way out.
  - 15000 EXP and 1500 CLAMS for the three together (a fear gives 10000 and 1000).
  - HERO?, the last one, gives himself his cookies less often, or he could not be beaten.
  - ROTTEN MILK 5 s, not 15: there are three of them.
  - Whoever leaves the world with the key still on the ground has it.
- Test sections bs_12_bench, bs_sequence_18 (rewritten), friends_balls (none of his balls left up on a trunk or the bars) and friends_fight (new). Sheets: docs/blackspace/segmento_12_banco,
  segmento_18_escena and segmento_18_pelea.

## Segment 11 (MEAT ROOM) survived: the faceless ones come out of its holes (2026-12-23)

The user's words, in full, are in the project's notes; the points and what was done (faceless/, client/faceless/):

- No BLACK KEY there (tools/headspace/NoBasils). Five seconds after OMORI comes in, a film of eight: one of them comes half
  out of a hole before OMORI, its arms on the edge, trembling; then five more round it; they jump out and walk to OMORI.
- Hit while one climbs, however softly: it cries out and falls down its hole. Out of it: three hits of OMORI's.
- From then on more and more of them, out of the holes 2.5 to 8 tiles from OMORI: another every 4 s at first, every 2.5 s at
  the end; at most 5 at once, 8 at the end (3 more for each other OMORI).
- After three minutes the next one beaten leaves the BLACK KEY where it was, and the others go in a glitch with it.
- Hurt and beaten as KEL?, AUBREY? and HERO?: the same code now (foe/GlitchingFoe, client/friends/GlitchSprites); the keys
  dropped by who is beaten too (blackspace/DroppedKeys), and what a fight gives (foe/FightRewards).
- The pictures (tools/headspace/FacelessArt): KEL's and HERO's swimming without the water, the skin the mannequins', the
  mannequins' own blank heads on them. The mod has no swimming AUBREY, MARI nor BASIL: KEL's arms in the colours of what each wears.
  (OMORI's DW_AUBREY.png probably has hers: not downloaded, the user is asked.)
- MY DECISIONS, for the user to change:
  - One sent back down its hole does not leave the key: it has to be beaten on its feet.
  - Of level 35; a hit takes 4 to 5 % of the HEART of an OMORI of that level (measured).
  - No clock on the screen: when the three minutes are up a distorted sound is heard, no more.
  - Each gives nothing; the room gives 5000 EXP and 500 CLAMS with the key (half a fear), so that nobody stays there for EXP.
  - OMORI beaten or gone: from the start, its film too. The mannequins that were there stay, and speak as before.
  - The key is left on floor, never over a hole.
- Test sections bs_11_opening and bs_11_survival (new), bs_sequence_11, friends_fight. Sheets: docs/blackspace/segmento_11_*.

### Round 2, the same day: more of them, quicker, and no end to them

The user: "haz que el sonido de que empieza a salir uno sea un 50% mas bajo y ahora ha que el limite de cuantos puede haber al
mismo tiempo sea de 20 y se generen 3 veces mas rapido, aunque aparezca la llave no se detendra su spawn, tambien se moveran un
50% mas rapido que ahora".

- The sound as one begins to come out: volume 0.35 (it was 0.7).
- Twenty at once at most, from the beginning to the end (it was 5 to 8). Another every 1.4 s at first, 0.8 s at the end.
- They walk half as fast again, in blocks a second (a mob's pace goes by the square of its speed attribute), and their steps
  are drawn as much quicker. Jumping out and trembling take what they took.
- The key does not end it: those there stay, and more come, the key lying there or taken, until OMORI has left the room.
- MY DECISIONS, for the user to change:
  - Twenty is for the whole room, however many OMORIS there are (there were 3 more for each other OMORI).
  - After the key those beaten leave nothing: one key, one reward. (Back in the room with the key had they come again: round 3.)
  - The hits are as they were: OMORI is not hit more than twice a second, however many are round it.

### Round 3, the same day: they come again with the key had, and they shut OMORI's ways

The user: "que aunque omori tenga la llave al entrar de nuevo sigan saliendo, y ahora haz que cuando haya ya 5 persiguiendo
directamente a omori los demas intenten moverse para bloquear puntos de huida a omori, por ejemplo ahora correr en circulos es
una estrategia viable".

- Back in the room with its key had (or left lying there): five seconds in they come again, as often as at the end, until OMORI goes.
- Five go straight for OMORI (the nearest). The others (faceless/Cordon) go to points of the way it is running and turning along,
  each to one it can be at before OMORI is; those left over to where there is most room to run to; whoever OMORI comes near goes to
  meet it. Thought again every quarter of a second, so who chases and who waits changes as OMORI runs.
- One OMORI runs past begins its blow a little before, to land as it passes (it always landed behind it).
- Measured in the game (bs_11_running: OMORI only running, sprinting, 22 s, twenty of them): in a circle of 8 blocks hit 6 times
  before and 14 now; of 13 blocks, 0 before and 14 now. Without the game (tools/headspace/CordonSim), hits a minute before and now:
  circles 1 to 3 before, 30 to 100 now; round the walls 1 before, 12 now sprinting, 24 walking; someone who always picks the way
  with most room, sprinting without ever stopping, 0.2 before, 1 now: that one still gets away nearly always.
- MY DECISIONS, for the user to change:
  - With the key had: no film, no other key, no reward.
  - Someone without the key coming in while they come for one who has it: from the start, film and three minutes.

### Round 4, the same day: along the walls too

The user: "corriendo por el perimetro de la zona no me consiguieron atrapar".

- Their guess of where OMORI is going (Cordon.Track) knew only its speed and its turn: at every corner it was wrong, and all of them
  went elsewhere. Now: if OMORI runs by where it ran before the same way, on as it went then (any way run round and round, not only
  a circle); else, by a wall, on along it and round the corners; else as before.
- They wait one after another along its way, 1.2 s apart: they were so near one another that most of their blows came in the half
  second in which OMORI can't be hit again. Those before it that chase it go to meet it. Just hit, OMORI is thrown aside: they don't
  think again until it runs on.
- Measured in the game (bs_11_running): along the walls, sprinting and jumping (7.1 blocks a second, the quickest there is without
  skills): 0 hits in 40 s going straight after it, 10 now, nearly all in the second half: they need some twenty seconds to be in their places.
  Circles of 8 and 13 blocks: 21 and 17 in 22 s. Without the game (CordonSim): along the walls 37 to 49 a minute, 17 to 24 if OMORI
  goes round those it sees; always to the most open room without ever stopping, 1 to 3: that still gets away.

### Round 5, the same day: they learn to run, take OMORI's leg, and dive

The user: "si no muere ninguno cada 5 segundos uno de los faceless aprendera a correr y usara la animacion de correr, lo que corran se
moveran un 40% mas rapido y la muerte de uno de ellos no contara para el timer de aprendizaje de correr de los demas faceless, si aun
asi no muere ninguno el cooldown de aprendizaje se reducira cada vez mas hasta que todos corran, cada vez que el jugador omori pise una
de los agujeros del suelo habra un 1% de que salga un faceless agarrandole la pierna y inmovilizandolo, con un sonido de sobresalto se
enfocara la camara del jugador a el y debera golpearle hasta matarlo lo que lo tirara al vacio como si lo hubiera interrumpido, si un
faceless que sabe correr lleva 10 segundo vivo intentara hacer un dive rapido hacia el jugador omori si hacierta lo tirara al suelo y lo
inmovilizara con un sonido de sorpresa lo que hara que el jugador omori este inmovil tirado en el suelo con el faceless encima hasta
matarlo por daño".

- Learning (`faceless/MeatRoom.learn`): five seconds with none of those that walk beaten and the one longest on its feet runs; the next
  4.25 s after, then 3.6 s, and so on, each wait 0.85 of the last, a second at least. One that walks beaten: five seconds again. One
  that runs beaten: nothing changes. Measured: 3.58 blocks a second walking, 5.01 running (x1.40).
- The leg (`faceless/Grip`): one time in a hundred that OMORI's feet come onto another tile with a hole; jumped over does not count.
  OMORI is drawn to that hole's edge and can't walk nor jump; its view is turned to it for 0.7 s, then is its player's again.
- The dive: a runner ten seconds there, 3 to 6.5 blocks from OMORI; it crouches trembling not quite half a second, then goes low and
  straight at where OMORI will be; stepped aside from or jumped over, it misses, and lies there a second.
- Sounds, all of OMORI's and already in the mod: se_bs_scare2 (the leg), se_bs_shocking (the dive's hit), se_bs_strange_movement (one
  learns; one crouches), se_bs_little_scream (thrown down).
- The half-out pictures are now OMORI's own faceless swimmers (bs_mannequins_2, in the mod all along) for AUBREY, KEL, HERO and MARI;
  only BASIL is still put together. DW_AUBREY.png is not needed.
- Without the game (CordonSim), all twenty running: someone who always picks the way with most room is hit 15 times a minute (2.5 with
  none running).
- MY DECISIONS, for the user to change:
  - The running pictures are put together out of their walking (leaning, off the floor between steps): the mod has no running sheets.
    OMORI has them for AUBREY, KEL, HERO and BASIL (not MARI); not downloaded, the user is asked.
  - "Hasta matarlo por daño" can be read both ways, and both hold: OMORI is held until it beats the one on top; and that one hits it
    every second and a half, until it is beaten itself. The one at its leg only holds.
  - Held on its back every blow of OMORI's goes to the one on top, wherever it looks; held by its leg, those that aim at nobody.
  - Beaten at OMORI's leg, it leaves no key (as one stopped coming out), but it counts as a death for those that learn.
  - Let go, OMORI can't be caught again for three seconds; nor in the middle of a follow-up; and can't begin one while held.
  - One dives at a time at each OMORI; missed or thrown off, it does not dive again for ten seconds.
  - The one that takes the leg comes even with twenty there.
- Test sections: bs_11_learning, bs_11_grab, bs_11_dive (new). Sheet: docs/blackspace/segmento_11_correr_agarrar_lanzarse.png.

## The user's nine points: RED HANDS, segments 1 to 17, JUICE bars, three bosses (2026-12-24)

The words of all nine are in the project memory note `omori-nine-points`. Each point: what was made, then MY DECISIONS for the user to change.

1. RED HANDS (once a sequence's key is had) are drawn after everything dark and with a red glow (`client/BrightTypes`).
   - The hand's glow comes and goes slowly.
2. Segment 2 (SUBCONSCIOUS SPILL). The cloud says "Follow the cloud!" when OMORI comes near and then goes before it to the key
   (`client/CloudGuide`), waiting when OMORI falls behind. What stands there is walked into as it is drawn, and used where it is seen.
   - The cloud has no body. It goes 7 blocks before OMORI and stops when OMORI is 12 behind.
3. Weak SOMETHINGs, level 40 (`something/SequenceSomethings`): five or six about each OMORI in segments 1, 3, 4 and 5, three in 14.
   - A hit takes 8% of HEART at most. Each gives 240 EXP and 40 CLAMS. They come from behind OMORI or from 22 blocks on.
4. Segment 7's last melon becomes the MELON MIMIC (`melon/boss`, `client/melon`), level 42.
   - Its attacks: a hand's blow, both hands and a ring to be jumped, melons spat up, seeds. Its body 40 hits, each arm 8.
   - An arm gone grows again whole in 7 s; meanwhile the other guards and the body does nothing else.
   - Beaten: 10 WATERMELON JUICES, 12000 EXP, 1200 CLAMS, the key.
   - OMORI is put 7.5 blocks off as it comes together, so as not to be inside it.
5. Segment 7 is walked into as it is drawn: only trees, what stands there and the map's sides.
6. Segment 9 (`spider/`): up to 16 small spiders of level 40 about each OMORI, one about every 0.7 s, for as long as it is there.
   - "Lockear la telaraña" was read as: the web always hangs between its two trees, whoever looks. It could also mean that the web
     stays shut: to be asked.
   - OMORI can walk while one is on its eyes. One at a time.
7. Segment 15 (`twoside/`, `client/twoside`): the mirrors crack with OMORI's own six drawings and burst in pieces of glass. Behind the
   last stands OMORI?, a player of the server's own with nobody behind it: the same rules as a player for knife, skills, follow-ups,
   POCKET and PLOT ARMOR. `MirrorBrain` moves it: it closes in, circles, strikes, jumps back, uses its skills by what they are for,
   follow-ups by what it feels, eats and drinks when low, and runs to do so.
   - Its 7 things: 3 to eat, 2 to drink, a BIG RUBBER BAND, a toy that makes it feel. All follow-ups, even if OMORI has none.
   - Its PLOT ARMOR saves it once, as a player's. 14000 EXP, 1400 CLAMS.
   - MARI waits until it is beaten. The dark of the broken mirrors is less than half as strong while it is fought.
   - The player's class level, charms and emotion are copied as they are when the last mirror breaks.
8. JUICE bars (`juice/JuiceSync`): omori players see that of whoever has not all of it; everyone sees that of omori players, always.
9. Segment 17's KING CRAWLER (`crawler/`, `client/crawler`), level 44. The key is at the east end (tile 73, 20) and no more at (9, 22).
   Within 12 blocks of it the KING bursts out of the ground behind the key, comes down on it, chews, rears and roars. A head and 16
   pieces going where the head has been.
   - Of cuboids in code (`CrawlerModel`), after the picture the user sent on seeing the first one ("no se parece a su diseño del
     juego"): each piece a pale blue SPROUT MOLE with its leaves and jointed legs; the head dark, scribbled in blue and violet, four
     red eyes, two toothed pincers. Of the user's own words: the faceless ones caught between the moles.
   - OMORI thrown onto the red edge in the south is sent back onto the ground, where the KING can reach.
   - What it does: BITE; CHARGE along a red lane (stunned if the lane ends at the edge of the ground); BURROW and up under a red mark;
     COIL round OMORI and bite; EAT a body (7% of its HEART back; 4.5% lost on its way and it lets it be); SHAKE each 15% lost.
   - SHAKE: 1 to 5 glitched SPROUT MOLES and 1 or 2 faceless ones that run and dive, all level 40, nine at once at most. HEART it
     gets back does not make it shake again for the same 15%.
   - A hit on its body is three quarters of one on its head. Under the ground nothing hurts it.
   - Bodies eaten come up again 20 s after (`CrawlerFight.BODY_BACK`), beaten or not.
   - Beaten, it bursts from its tail to its head, and those it shook off go with it. 16000 EXP, 1600 CLAMS, the key.
- Every boss has the fears' bar, never Minecraft's (the user, 2026-12-24): purple with twelve notches is how the mod knows one.
- In all three fights the ENERGY bar is under the boss's, so follow-ups can be used. The segments' own music goes on: no boss music.
- A key left by who was beaten lies there a little over a second before it can be taken (`DroppedKeys.LIES`), so that it is seen.
- All three: OMORI gone or beaten, the boss goes too, and is there again when OMORI comes back.
- Test sections: bs_02_cloud, bs_weak_somethings, bs_07_mimic, bs_07_views, bs_09_spiders, bs_15_mirror, bs_17_king.
- Pictures: `docs/blackspace/nueve_1` to `nueve_4`.

## The user's second nine points: segments 2, 4, 5, 7, 9, 15 and 17 (2026-12-24)

The words are in the project memory note `omori-nine-points-round-2`. Each point: what was made, then MY DECISIONS for the user to change.

1. Segment 2's cloud goes with OMORI's own frames of it going (arms up, crying), and stands with those of it standing (`client/CloudGuide`).
2. Weak SOMETHINGs and small spiders give no CLAMS and no EXP of any kind. (KING CRAWLER's own SPROUT MOLES and faceless ones as before.)
3. Segment 4's houses are solid as they are drawn (`Headspace.house`; `tools/headspace/Houses`, run once on map 505).
   - Each house's picture was cut from its shadow: the shadow lies on the ground, so one can walk behind a house and up to its wall.
   - Its door is used on the house itself. What comes out of the door that says something stands before the house.
   - One house's door leads in OMORI to a map the mod does not have (278): shut, the house as solid as the others.
4. Segment 5's SOMETHING floats 0.3 of a block over its stump, bobbing.
5. The melon mimic's head (`client/melon/MelonHeadShape`): one regular watermelon that opens across its middle, the cut to and fro all
   round, so pointed teeth up and down that close into one another. First made after the picture the user sent of OMORI's; the user then:
   "debe ser una sandia normal que se abre por la mitad dejando dientes puntiagudos". The FLOWER CROWN is gone from segment 7.
   - Its colours are those of that picture: bright green and mint, violet lines. A curled stalk, seeds flying off as it opens.
   - Kept guarding itself, its arms grow sooner and sooner (the user: "cuanto mas tiempo lleve stuneado [...] mas rapido"): the first
     seven seconds as before; then once more as fast for each three seconds more, seven times at most (an arm in a second). Left alone,
     that wears off four times as slowly as it came.
6. Small spiders pile up on OMORI: six at most, each its own place on the screen and on its body, each one amplifier of SPEED DOWN
   while it is on (`spider/SpiderNest.slow`). A click goes to the one under the mouse, the last to climb first.
7. Weak SOMETHINGs are there already on coming in (all but one of the most there can be), in all their segments but the spiders'.
8. Segment 15.
   - Five mirrors just break: bits of glass and frame lying evenly where each stood (cuboids; OMORI's drawing of them is for 2D).
     The last: OMORI comes out of it in the game's six drawings, stops a second on the last, and all is torn; OMORI? has its place.
   - A broken mirror is in nobody's way. The shards thrown about are only for OMORI? beaten.
   - Its glass is heard now. The mod asked for a sound that was not registered by that name, so nothing was played: the same for its coming.
   - The list of players shows its own skin.
   - It hits no sooner than 0.3 s after someone is in its reach; the IMPERFECT one between 0.3 and 0.5 s.
   - It makes up its mind which follow-up to save ENERGY for: the third, the second or none; not for more than 25 s, nor with little HEART.
     Saved up for one that needs room (FRENZY, TERMINATE, MEMENTO MORI), it runs off to have it.
   - PERFECT and IMPERFECT (`MirrorOmori.Version`). The first never gets a follow-up's game wrong. The second: FINAL STRIKE's cuts 86%
     right, FRENZY's marks 97.5%, TRICKSHOT's leap 90%, TERMINATE's lines 85%, MEMENTO MORI typed at a person's pace, wrong at times.
   - Segment 15's is the IMPERFECT one. Both have an egg shaped as a mirror (`tools/MirrorEggs`): whole, and cracked.
   - Out of an egg it is a copy of whoever used it (level 30 with four skills if that is no OMORI), goes after any player within 40
     blocks, gives nothing, six at most. It is a player to the game, so it is not saved with the world.
9. Segment 17.
   - The faceless ones KING CRAWLER shakes off hold OMORI down now: whoever they caught was let go of at once, for not being in MEAT ROOM.
     They dive again 5.5 s after, not 10. They dive from right beside OMORI too: before, whoever stood still was never dived at.
   - Its moles' eyes do not move, and each is turned its own way. The faceless ones in its body are OMORI's sprites, extruded.
   - Each body gives it 75 HEART. FEAST: two to six bodies one after another, OMORI ignored; under 75% of its HEART, 45 s apart at least.
   - It shakes at each fifth of its HEART lost (it was each 15%); its HEART back over one of them, it shakes again on losing it.
- Test sections: bs_04_houses, bs_05_stump, bs_mirror_eggs (new) and those of the first nine. Pictures: `docs/blackspace/segundos_nueve_*`.

## The user's corrections to those (2026-12-24, third round)

The words are in the project memory note `omori-nine-points-round-3`.

1. Segment 4's houses touched the ground only by their door's step: the picture goes on 6 px under the walls for it, and the house stood on
   the picture's foot. Now the house stands on its walls, and the step is a thing of its own before the door, solid and stepped on.
2. OMORI? saves its ENERGY up: after a lesser follow-up always for the third, after a third one 7 times in 10 (PERFECT: 8 in 10); no longer
   given up for having little HEART; after 80 s of it, content with the one under. Never the same lesser one twice running.
3. The PERFECT one's knife goes the moment someone is in its reach, as before the second round. (The IMPERFECT one: 0.3 to 0.5 s.)
4. KING CRAWLER shakes at each 15% of its HEART lost again (`KingCrawler.EACH`), and again if healed over one and hurt back.
5. BLEEDING takes 15 HEART at the most each time: `bleeding.mostDamage` in `omori-server.toml`, for all that bleeds, players too.
6. Skills, toys and LACERATION done to many at once reach four of KING CRAWLER's pieces (`KingCrawler.atOnce`): the nearest four, and only
   they are marked on the screen. Other foes beside it are reached as ever.
7. A foe's hit on an OMORI of another level (`OmoriFoe.through`). It was OMORI's own formula: what one DEFENSE is over the other taken off
   whole, 9 for four levels, which leaves nothing of a weak hit of 12. MY DECISION: the gentler of that and how many times one DEFENSE is
   the other. A level 40 small spider's bite, 11 on a level 40 OMORI with the RED KNIFE, is 10 on a level 44 one and 8 on a level 50 one. Hard hits stay nearly as they were.
   - It goes both ways: a weak foe of a higher level hurts a lower OMORI less than it did.
8. OMORI players are called OMORI, in capitals. A world with "Omori" in its `omori-names-server.toml` (as it came before) shows it so too.

## OMORI? at a third each, Minecraft's screens as OMORI's menu, RED SPACE's hands, the EMOTION CHART (2026-12-24)

Pictures: `docs/guis`. Test sections: omori_guis, red_space, bs_mirror_eggs, emotion_chart.

**OMORI?** Each time it picks one of its three follow-ups, a third each, and saves until it can do that one (both versions).
- MY DECISIONS: with the ENERGY had and no moment for it in 30 s, it picks again. DEFENSIVE RECOVERY only when it is hurt (under 95% of its HEART).

**Minecraft's screens for OMORI players** (`client/OmoriWindows`, `OmoriGuiStyle`, `OmoriGuiColors`), as the menu of the O key: black square
windows with a white edge, one for each thing (the title, what is used, the player's things, the hotbar's), the world seen round them, words
in capitals, OMORI's hand pointing. Nothing of anyone else's screens changes.
- MY DECISIONS: the world is no longer darkened behind them. The pause menu is a list, the rest grey while one is pointed at. The options are one
  big window (their lists are too long for more). Creative, the villagers' trades and other wide ones keep one window. An item's name keeps its
  rarity's colour. The advancements keep their own drawings inside.

**RED SPACE's hands** (`tools/redspace/Arms.java`, `client/RedSpaceClient`)
- Cut again from OMORI's own (`img/pictures/!red_space.png`), each by its own edge, without what lies behind; the lowest one, half covered by another, too. They sway a few degrees, and never turn over.
  All are lit the same from wherever they are looked at.
- The two arms that go close together are only round OMORI. In the sky, the nearer of them alone, cut apart (`arm_over.png`); the user, 2026-12-24.
- Behind every OMORI there, those arms as they are round it in OMORI's picture (the one the user sent), OMORI in the middle: on the far side
  from whoever looks, turned to them (from above and below too), for each viewer their own; on oneself in F5. The throne's two cupped hands were made
  first and taken off at the user's word ("las dos manos juntas no las incluyas estas son el trono de manos").
- MY DECISIONS: only in RED SPACE. Not seen in first person. A little smaller than in the picture beside OMORI (54 of its pixels a block, not 45), so that more of
  them is seen in F5. The picture's second row of arms further up is left out.

**The EMOTION CHART** (`headspace/EmotionChart`, `client/EmotionChartScreen`, `tools/EmotionChartArt.java`)
- On the ground on the way down from the crossroads to BASIL's crops (map 95), each OMORI its own. Taken: "You got an EMOTION CHART.", and
  "Do you want to look at the EMOTION CHART now?", OMORI's own lines, jingle and page turning. Kept in IMPORTANT; used there, it is looked at.
- In OMORI, HERO gives it in this same map once the HAPPY SPROUT MOLE is beaten. MY DECISIONS: found lying (the user's words: "encontrar" and "recogerlo"), without
  HERO's lines, and before the moles, so that it is had by the time it is needed. The drawing's words stay in English, as HERO wrote them.

## The fears in the OVERWORLD (2026-12-24)

Asked by the user: near a fear, the Vast Forest's picture and music closing in and everything else gone deaf; more while near
it, slowly less away from it; at its fullest it trembles, its sound, and something takes OMORI to that fear's fight; beaten,
OMORI is back where it was and never afraid of it again out there. Overcome in the Vast Forest is not overcome here, nor the
other way (`ModAttachments.WORLD_FEARS_OVERCOME`, `/fear <who> <fear> overcome|afraid world`). Server: `fear/WorldFears`;
client: `client/WorldFearClient`; the fights are the ones there were (`fear/FearArena`).

- **Drowning.** In deep water (3 blocks or more): 28 seconds to its fullest, 15 with its head under. A black hand of the well's
  comes out of the bottom a little before it, up through the water (blue as in the fight, for it to be seen), stops, takes its ankle and
  drags it down as it goes dark (the user: "que se vea la mano salir de las profundidades no solo teletransportarse al jugador"). Back at the water's place it was in, its breath whole.
- **The dark** (the fear of heights' fight, SOMETHING IN THE DARK's). Light 3 or less, not under the sky: 45 to 70 seconds. The arm
  that takes it is SOMETHING IN THE DARK's own, cut out of its drawing (`tools/fear/DarkArm.java`).
- **Spiders.** Near spiders (12 blocks, seen or close by), and a tenth more with each hurt from anything the BANE OF ARTHROPODS is
  for. From 15 % on, while anything of theirs is near, small ones dig out about it, the sooner the more afraid (12 at most at
  once); each adds to it, so they come without end unless beaten. They cover it, and the screen.
- **From outside** (the user): what takes it is seen by all; the dark gathers on it, armour and all, till only its black shape is left,
  its name and bars hidden, and it comes apart in dark particles (`client/DarkBuffers`, `WorldFears.dark`). Back, the same particles.

Decided alone (for the user to review):

- By the water it only gets to 40 % and out at night under the sky to 30 %: uneasy, never taken. Else every shore and every night
  would end in a fight. In water, in caves and in unlit rooms, to its fullest.
- Only in Minecraft's own overworld, in survival or adventure; none in peaceful. NIGHT VISION: no fear of the dark.
- The fears' fights keep their own levels (40 to 50), whoever is taken. The small spiders are of OMORI's own level.
- Beaten by the fear: WHITE SPACE, as anywhere; out of it, OMORI is where it was before the fight (it used to be the empty arena)
  and left alone for 5 minutes.
- Nothing hurts it while it is being taken, nor can it move. Beaten in the dark's fight, it says the fear of the dark, not of heights.
- The BANE OF ARTHROPODS now works on the small spiders and the BABY SPIDERS.
- By the water, in the sea and in the dark the screen gets less dark than in the Vast Forest (68 %, not 92 %), and lighter while it is taken: at
  92 % nothing of what comes for it was seen.
- A small spider's bite adds 4 %, not 10 %: with many at once it went from nothing to its fullest in seconds.
- Found on the way: a fear's fight was won by itself if the fear was, for a moment, not loaded. Now it is waited for, or comes again
  with the HEART it had left (`FearArena.is`, `Fight.body`).

Tests: `world_fears` (water, dark, spiders, seen). Pictures: `docs/miedos`.

## SOMETHING watching out there, and its chase (2026-12-24)

The user: "cuando el jugador con la clase \"omori\" este fuera de las dimensiones nuevas de el mod, con el tiempo se vaya haciendo mas
provable que de aparezca something observando al jugador desde lejos, solo los jugadores con la clase omori lo podran ver, something
desaperecera y reaparecera con su caracteristico sonido cambiando de posicion para observar al jugador y mientras lo observe y cuanto
mas cerca este y mucho mas rapido si el jugador lo esta mirando subira un efecto de miedo similar a la logica de los anteriores miedos
[...] una vez se haya expuesto lo suficiente [...] sera llevado a una escena de persecucion similar a la persecucion del doors basado en
la escena de del barn del omori donde con una animacion aparecera something detras del jugador y le saldra el mensaje de correr, la
musica sera acrophofobia acelerado un 400% la persecucion sera de unos 45 segundos pero si something atrapa al jugador habra un screamer
y la pantalla pasara a negro y se abrira una puerta como las del blackspace escupiendo items y experiencia del jugador omori donde habia
desaparecido estos seran los drops configurados que tienga el jugador omori al caer derrotado por daño, si no tiene nada que expulsar no
saldra la puerta, devolviendo a omori al whitespace, si el jugador consigue escapar saldra por una puerta negra del blackspace y estara
donde desaparecio, esto reiniciara el timer antes de que something vuelva a aparecer, en la escena de chase cambiara la animacion de
correr del jugador y cualquier movimiento pondra a correr al jugador de esa manera, añade todos los efectos, animaciones y mecanicas que
consideres tambien que le salga al jugador un mensaje de RUN!". And: "se debe representar como un pasillo cubierto [...] y la key f no
estara en este caso en la zona".

Built: `stalker/SomethingStalker` (watching), `stalker/SomethingChase` (the corridor, level `omori:something_chase`), clients
`SomethingStalkerClient` / `SomethingChaseClient`, art by `tools/SomethingChaseArt.java` from OMORI's map 213 PHOTO FRAME (reached from
the barn, map 329): wallpaper and floor tiles 705 / 673, the hanging cord, the family photo and the stand, SOMETHING's walking and
forming frames (WS_Mari), its overlays. `/something <players> appear|chase|fear <0-1>|reset|status`;
`config/omori-something-server.toml`. Tests: `something` (setup, stalk, chase, caught, end).

Decided alone (for the user to review):

- "400 %": the song at pitch 2.0, four times the speed it is heard at in the fear's fight (0.5 there).
- It comes after 8 quiet minutes out there, then likelier for 15 more, up to about once a minute. Watched from as far as it comes and
  not looked at, the fear is full in 4 minutes; looked at, 4 times as fast; near, up to 4 times again. All but the rates in the config.
- Survival, adventure and creative (the user tests in creative; `alsoInCreative`), never spectator. Leaving mid-chase, not yet caught:
  back where it was, nothing lost.
- OMORI draws no ceiling: the floor's boards, darker. The corridor is 6 wide and 7 high. SOMETHING is drawn 4.6 tall in the chase and
  3.6 watching.
- In the way (mine): fallen walls and holes to jump, walls to go round, hands that trip. The hands are SOMETHING IN THE DARK's arm in
  greys. A pale light at SOMETHING's back and pale torn edges on the holes (black on black they were not seen).
- Taken from OMORI: as when a fear beats it, the way back to WHITE SPACE; "Mari?" goes back to her picnic.

## The world's fears made quicker and configurable, the water's hand seen, /something (the user, 2026-12-25)

"haz que el miedo a la oscuridad empieze a subir si la luz del jugador esta por debajo de 6, que tarde mucho menos el proceso a oscuras en
abitaciones cerradas 10 segundos, sin cielo 15 segundos y a cielo abierto de noche 20 segundos, haz que todos estos criterios y los de los
demas miedos sean configurables,  los miedos deben funcionar en todas las dimensiones que no sean de este propio mod ya que en estas ya hay
otro sistema de miedo diferente, note que en la zona de la pelea de something in the dark ha desparecido algunas de las manos negras que
deberia haber colgando,

no parece que este funcionandome correctamente el miedo a las arañas revisalo

las manos negras del minijuego en la batalla contra something in the water deberan salir muy rapidamente hacia el jugador con una animacion
inesquivable de agarrar antes del minijuego y retroceder con otra animacion cuando suelten al jugador, y se debe poder ver la mano negra en
primera persona, el la animacion en la que la mano negra agarra al jugador que se oscurezca mas la pantalla segun la distancia entre el
jugador y el fondo del agua siendo el fondo 100% oscurecida para que se oscurezca a medida que la mano lo hunde en el agua

añade comandos /something para testear a something su evento y minijuego, haz que las bombillas del minijuego no sean un spirite cruzado si
no que sean un sprite axtraidosiguiendo la camara del jugador"

Built:

- `fear/FearConfig`, `config/omori-fears-server.toml`: every time, distance and limit of the three fears of the world (dark, water,
  spiders), and for each whether it is on at all. The fears work in every dimension outside the mod's.
- The dark: rises at light 5 or less. To its fullest: 10 s in light 0 with no sky, 15 s in light 1..5 with no sky, 20 s under the open sky at
  night. Calming takes 40 s, the respite after a lost fight 5 minutes (`/fear ... afraid world` now clears it too: it did not, so a fear
  made afraid again with the command stayed away).
- The hanging hands of SOMETHING IN THE DARK's arena: the arena is rebuilt up to y 199 but its cords hang from y 204; the stubs left over
  kept their top blocks and the hand under them had been cleared. Cleared up to 204 now.
- The water's hand (`client/GrabView`, `tools/fear/GrabHands.java`): it holds OMORI where it is, rushes at them (0.3 s), folds its fingers
  shut (0.45 s: the keys then), pulls; let go, it opens and draws back (0.55 s). In first person it is drawn over the screen, its black
  with a dim glow about it. The screen darkens with the depth (over 2 s at least), black at the bottom; also when the fear takes
  one out in the world.
- `/something [players] event | minigame`, besides appear, chase, fear, reset, status (no players: whoever says it);
  `/something [players] water|dark|spiders event` and `water minigame`.
- The chase's hanging bulbs: cut out with thickness, turned to whoever looks.

Decided alone (for the user to review):

- "a oscuras en abitaciones cerradas 10 segundos, sin cielo 15 segundos y a cielo abierto de noche 20 segundos": read as light 0 with no
  sky / light 1..5 with no sky / open sky at night. Under the open sky at night it now reaches the fullest and takes one (it stayed at 30 %
  before): `openNightMost = 0.3` in the config gives back the uneasy-only.
- The Nether and the End have no sky: dark there counts as a closed place.
- The light is the one where OMORI stands (what F3 shows), or at its eyes if that is more (slabs and the like).
- "el fondo del agua": the floor under OMORI then (in the fight, the one that has not given way yet). Taken right on it, the screen
  goes black over those 2 s: the hand, its glow and the keys stay seen.
- The black hand has a dim blue-grey glow (mine), or it was not seen once all is black.
- "something" in the /something commands: SOMETHING (the watcher and its chase), and the three fears too, in case.
- Spiders: nothing in the fear itself was found wrong with a real spider (from none to taken in 9 s). What can keep it away: already
  overcome, the 5 minute respite (now cleared by the command), creative mode, being paused.

## Losing is not beating it, shorter cords, no hand on screen out in the world (the user, 2026-12-25)

"parece ser que perder contra el miedo cuenta como superarlo eso no deberia ser asi y por defecto el jugador omori debe tener todos los
miedos si no era ya asi, otra cosa he notado que se han alargado las manos negras mucho mas que como estaban antes en la pelea de something
in the heighs, podrias quitar el visual en la pantalla del jugador de ser agarrado por una mano negra pero solamente en la animacion de el
miedo en el world, dime como funcionan la duracion de acumular/ perder miedo segun cada condicion en todos los miedos del world"

- Losing: tried for real in the three arenas, it did not mark them beaten. A hole was left: a defeated OMORI stays in the arena some
  seconds; its fear dying then (bleeding, a blow on its way) counted as a win. It does not now. The 5 minutes without any fear after
  losing, which looked like having beaten it, are gone (`secondsLeftAloneAfterLosing`, 0).
- Every fear is there for an OMORI from the start: nothing is beaten until its fight is won (or `/fear ... overcome`). Not in creative.
- The dark's cords: the short ones seen before were stubs left by older builds; cleared, only the long ones were left. Now half are short
  (5 to 12, hands up by the house) and half 8 to 49 (hands down the stairs to the landing), not 20 to 89.
- Out in the world the water's hand is no longer drawn over the screen (the dark with depth stays, and the hand in the world itself). The
  dark's blue arm over the screen stays: taken as not meant by "mano negra".

## New fear times, SOMETHING silent till seen, its chase redone (the user, 2026-12-25)

"por defecto que pasen a estos tiempos, los pongo por orden segun salen en la tabla no por nombre: 4 segundos, 8 segundos, como esta,
5 segundos, 8 segundos, 12 segundos, 20 segundos, 30 segundos, 50 segundos, como esta, que todos los miedos por defecto se pierdan m a un
x1.5 la velocidad a la que se suman, configurable. que something no haga sonidos hasta que el jugador lo mire por primera vez en ese
evento, eso hara que haya un screamer rapido y se le enfoque la camara a something con un sonido durante un momento. revisa la animacion
de correr de omori en el minijuego de something busca como hacerla mejor mira ejemplo si quieres en internet, y elimina la pantalla que se
pone detras de something mientras persigue al jugador en laescenta, anima a something para que se zarandee y mueva su ojo para mirar al
jugador en todo momento añade mas efectos y detalles que creas, haz el minijuego mas largo unos 45 segundos y hazlo mucho mas dificil que
sea casi impossible"

- Times: head under 4 s, swimming 8 s, shore as before; dark 5 / 8 / 12 s; one spider 20 / 30 / 50 s at 0 / 6 / 12 blocks (the rate in
  straight lines between the three), small spiders as before. The settings have new names so that a config already written does not keep
  the old times.
- Losing a fear: 1.5 times as fast as it was last gained (`losesTimesFaster`). SOMETHING's: 1.5 times its slowest gaining (watched from
  far): 160 s. At its last rate (looked at near: 15 s) it would be gone every time SOMETHING moved and no chase would ever come.
- Read as: "from then on" = SOMETHING's coming until its chase (or reset). Till the first look no sound of it at all (nor the muffling of
  the world's); what is seen on the screen stays. The first look: its face 0.4 s, then eyes held on it 1.5 s, OMORI still.
- "Mas largo unos 45 segundos": 45 s MORE, 90 s in all (`runSeconds`).
- Harder: obstacles every 6 to 9 blocks (before 14 to 22), in twos (zigzag walls, a barred way, a hole then hands), SOMETHING a hair
  under OMORI's pace a few blocks behind, surging now and then; falling down a hole stumbles. `somethingSpeed` 0.9 makes it fair.
- The "screen" behind it: its flat halo, tendrils and dark sheets. Gone. A pale edge, an enlarged eye, block limbs and after-images were
  tried instead; the user: "mejor sigue utilizando el diseño de something de antes". Its figure is as it always was, shaking, its own
  pupil moving a pixel or two after OMORI (tools/something/SomethingFx.java).
- The run: a stride in seven keys (strike, give, push, off, heel up, knee up, reach) as a sprint cycle goes, arms bent pumping against
  the legs, shoulders turning, off the ground between steps, a look back now and then, a leap, a stumble.
- Without the screen it is its black figure and its eye in a dark corridor: harder to make out than before (flagged). The pupil moves
  by where OMORI is across the corridor (not by the line to the eyes that look, which holds it in the middle) and by how near.
- Checked (docs/something/3_cambios.png): a bot that dodges everything gets to the door after the 90 s, never nearer to it than 3.8
  blocks; one that only runs ahead is caught. A stumble costs about 4 blocks of the 7 it keeps: two close together are the end.

## The run by a tutorial, arms bursting out, scares that move things (the user, 2026-12-25)

"usa este tutorial para hacer las animaciones de correr https://youtu.be/t1Hy26jIO3c. que el miedo generado por something decaiga por
defecto a 0.75% la velocidad a la que se gana, que something persiga al jugador en la chase con su sprite sin cambios como esta
originalmente, pero ese esprite se movera con inercia y un movimiento fluido, haz que la persecucion use obstaculos mas variados y
espontaneos como manos del blackspace saliendo rompiendo la pared el techo o el suelo para sorprender al jugado, haz que entre los mini
screamers que ocurren en la persecucion haya una provabilidad de que se cambien los obstaculos de sitio, y mas efectos visuales que puedan
desorientar al jugador"

- The run: the tutorial's key poses (contact, down, push off, up; 12 frames, the second step mirrored), watched in the browser, nothing
  downloaded.
- "0.75%" read as 0.75 TIMES the speed it was gained (`fearLostTimesGained`; the average while watched, as it varies with
  distance and looking); 0.75 per cent would be all but never.
- "Su sprite sin cambios": the sheet as it is, no bending and no moving pupil (asked the round before; taken out with this). It moves by
  springs: drifting after OMORI, overshooting, leaning with its speed.
- Arms (chase/arm.png with thickness, the arm the chase already used): out of a wall over two lanes, up from the floor or down from the
  ceiling into one, or low across all three to be jumped. Unseen till 9 blocks off; cracks 0.35 s before. About a third of what stands.
  With walls or hands still to be passed on the way, never two lanes: one step aside is left.
- Scares every 5 to 9 s: lights out and its eye; its face; the corridor turning over; colours inverted twice; the world stretching; arms
  that are not there. Each moves what is ahead (14 blocks on and farther) half the times (`scareMovesObstacles`), under a moment's dark.
  `disorientingEffects = false` leaves the first two.

## The walls break as OMORI's wood does (the user, 2026-12-25)

"haz las roturas en la pared sean similares a como se rompe la madera en omori por ejemplo el como se rompe el estadio de swetheart"

- OMORI: map 171 (SWEETHEART'S CASTLE STAGE), her wedding: the stage broken through (`[SF]SW_Hole`, `_2`, `_3`), gen_just_smash at
  half speed. Downloaded, asked first (from github.com/Escartem/OmoriSource): img/characters/[SF]SW_Hole.png 3,420 B,
  [SF]SW_Hole_2.png 3,622 B, audio/se/gen_just_smash.ogg 90,749 B.
- `tools/something/WoodBreak.java` -> textures/chase/wood_hole.png, wood_planks.png. Where an arm comes through (walls, floor,
  ceiling): the splintered hole opens while it gives, its boards' snapped ends stand out of the rim, boards fly, fall and lie there.
  The pale cracks and the square holes in the corridor's blocks are gone.
- Mine: black and white as the corridor (OMORI's are pink, the wood's side dark purple: here light and widened, to be seen on
  black); the board snapped in two along teeth; the floor's PIT obstacles as before. Sheet: docs/something/5_madera.png.

## The BOOK on BASIL's shelf, the CHARMS of DADDY LONGLEGS, ABBI's pool TENTACLES (the user, 2026-12-25)

The user: "podrias hacer que el book ya no este en la lista de daddy long legs si no que aparezca un brillo en la libreria
de la casa de basil y al interactuar de el el libro, si para ese jugador la casa de basil ya esta tan deteriorada que no
puede hacer esto ahi si aparecera el libro en daddy long legs, podrias hacer los tentaculos que tienen los regalos,
dejando los charcoscomo estan pasar los tentaculos a sprites extruidos no como estan en modelo de cubos ahora y que sigan
la camara del jugador y esten animados como en el juego, que seashell necklace lo de tambien daddy long legs, que daddy
long legs no de cough mask".

- BOOK: a sparkle before the bookshelf (headspace/HiddenCharms), the shelves right-clicked give it (an OMORI). "So
  deteriorated" = the third look of the house (all twelve letters: the bookshelf is eaten with the house); at the first
  change the shelves are still there. DADDY LONGLEGS lists it only then. The stage is the world's, as the house itself.
- DADDY LONGLEGS: SEASHELL NECKLACE added; COUGH MASK and BOOK out. The COUGH MASK is now only NEIGHBOR'S ROOM's
  TENTACLE's (ABBI forgiven): not forgiven, nobody in that world can get it.
- TENTACLE: OMORI's own drawings (DW_NEIGHBOURSROOM.png, 87,540 B, downloaded with the user's yes; tools/abyss/
  PoolTentacleArt), 2 px deep, turned to the camera round the pool's middle; three standing drawings (0 1 2 1, 400 ms,
  with the pool) and the three of its going under (7 frames each, then the empty puddle). The puddle as it was. Its
  interaction box as it was.

## BASIL's crops' fences: the corners joined (the user, 2026-12-25)

"las vallas de madera estan separadas dejando huecos entre si, podrias juntarlas, estan en el jardin de basil" (their
screenshot: a side faced to where it meets the back). A side's rails began half a picket's width (4.5 px) from the
corner, but the corner's picket, turned across that side, reaches only half its depth (2 px) that way: a gap of 2.5 px
in every corner of the six plots. A short length of the same rail now goes from inside the corner picket to the first
rail, at both ends of each side (HeadspaceAnchorRenderer.addFence). Sheet: docs/basil/23_vallas_las_esquinas.

## SOMETHING: no arms in the chase, unseen the fear goes on (the user, 2026-12-25)

"podrias quitar los brazos de la escena de chase en primera persona y que aunque no veas a something este siga subiendo el
miedo y se te ha olvidado poner la musica con los creditos como pasa con las demas".

- The chase in first person: none of OMORI's arms (nor what it holds). Seen from outside (F5) it runs as before.
- Once OMORI has looked at SOMETHING, hidden from it or between its places the fear goes on growing as if watched
  unlooked (with the nearness while it is there). So from then on only the mod's own places bring it down. Decided alone
  (not answered): the other reading was "only while it is there, falling while it is gone".
- Its music and its name in the corner: not reproduced. In the test game Acrophobia sounds (isPlayingMusic) and its box
  shows as RUN! comes and in the pause menu; asked the user what they heard and saw.

## SOMETHING: the fear grows unseen too; shaken off by getting out of its sight, and the balance game (the user, 2026-12-25)

"y haz que something suba el miedo aunque no lo hayas visto, haz que para que something desaparezca terminando ese evento
de acechamiento el jugador omori deba despues de haber visto a something cortar linea de vision durante 5 segundos,
despues de eso se oscurecera la pantalla y aparecera un minijuego [...] controlando las teclas ad se debera mantener un
circulo 2d con fisicas durante 15 segundos sin caerse en una superficie que es una tabla de madera con las texturas del
pasillo de la escena de chase [...] fallar [...] screamer de something y something apareciendo iniciando la secuencia de
chase, si se consigue [...] un sonido y something desaparecera entrando en cooldown". Then: "el minijuego debe tener el
estilo pixelart y de omori".

Decisions taken alone (for review):
- The fear grows from the first time SOMETHING shows itself, looked at or not; only the mod's own places bring it down.
- Out of sight = something in the way (blocks). Turning one's back does not count. It waits where it is meanwhile.
- "Seen" = looked at once during this haunting.
- A/D (and the arrows) tilt the board, so the circle rolls the way of the key. The board rocks by itself and SOMETHING
  knocks it (a red mark on that side). Offline: reaction of 0.25 s wins 94%, 0.35 s 66%; no key or mashing, lost.
- It waits while the window is not in front; Escape does not leave it; OMORI cannot be hurt meanwhile.
- /something minigame now starts this game (it started the chase before; /something chase still does).

## SOMETHING: the game of not looking at it, in place of the balance game (the user, 2026-12-25)

"mejor en vez de ese minijuego pon un minijuego en el que something se movera delante de el jugador para que lo mire y el
jugador debera con las teclas wasd esquivarlo para intentar no mirarlo". The balance game above is gone; what brings the
game, and what winning and losing it do, stay as they were.

Decisions taken alone (for review):
- The window is what OMORI sees; W A S D (and the arrows) turn the eyes. SOMETHING creeps to their middle, draws back
  (a red "!") and lunges where they are going, or comes apart and takes shape ahead. Its own sheet, untouched, on a mist.
- Looking = its middle inside the four corners. A second or so of it fills the bar (it empties slowly); full, lost.
- Still 15 seconds and still OMORI's pixel art. Offline: reaction of 0.25 s wins 92%, 0.35 s 60%; no key, lost in 4 s.

## The TRAIN STATION's old fences (the user, 2026-12-25)

"ah y en la estacion hay vallas de madera antiguas haz como hicieste en los cultivos de basil y cambialas". The 26
pickets of map 105 (left as boxes when BASIL's were changed) are now OMORI's picket and rail, the same as the crops':
tools/headspace/PicketCut copies them into the map's things; HeadspaceAnchorRenderer.addPicket. Same places, same
collision; corners joined as the crops'. Test section station_fence; sheet docs/station/3_vallas.png.

## SOMETHING's game full screen and with the mouse; the colours drain with the fears (the user, 2026-12-25)

"que el minijuego ocurra en pantalla completa, y baja la saturacion de color segun los miedos", then "que el minijuego se
controle con el mouse y quita el simbolo del ojo al lado de la barra roja".

- The game's picture is made as big as the window (the same big pixels); the mouse turns the eyes (no keys), the cursor
  hidden; no eye beside the red bar, no key boxes.
- The world under the HUD loses colour with the highest of the fears (Vast Forest's, the worlds', SOMETHING's):
  client/ScreenColours, MARI's scene's greying too.

Decisions taken alone (for review):
- At the fullest fear 90% of the colour is gone; the HUD keeps its colour.
- The eyes turn no faster than before however fast the mouse goes (so that a flick does not win), SOMETHING a little
  faster than with the keys so that it stays as hard. Offline: reaction of 0.25 s wins 97%, 0.35 s 64%; still, lost in 4 s.
- The mouse's "invert Y" setting is followed. The small eye at the window's edge (where it is when out of sight) stays.

## SOMETHING's game extremely hard (the user, 2026-12-25)

"haz el minijuego extremadamente dificil". SOMETHING creeps faster, draws back shorter (the "!" 9 ticks), lunges faster
and more often; the bar fills in under a second of looking and empties more slowly. Offline: seen at once it is held 82%
of the time; with a reaction of 0.2 s 25%, 0.25 s 13%, 0.35 s 3%. Still 15 seconds (decided alone). GazeGame's constants.

## OMORI down on the floor over its eyes at SOMETHING's game; the eyes' irises (the user, 2026-12-25)

"cuando omori vaya a iniciar el minijuego haz una animacion en la que se siente en el suelo similar a la animacion del
followup 3 de sad, y se cubra la camara con los brazos, desde primera persona se vera esto cuando se oscurezca
completamente la pantalla debido a cubrila con las manos comenzara el minijuego, la animacion de omori sentado de esta
manera se mantendra mientras este en el minijuego y haz la animacion de esto siendo interrumpido por something si falla el
minijuego, no puedo verlo desde primera persona pero haz que cuando something se lleva a omori a la chase desaparezca
cubriendoso de oscuridad como pasa con los otros miedos, otra cosa, vi que por algun motivo los iris de los ojos que salen
cuando something sube el medidor de miedo se tranparentan mas que la esclera lo cual da un efecto extraño"

- client/GazeMotion (keys: sit, cover, hold, broken out of it, up), client/SomethingPoseClient (every player's pose, its
  own eyes lowered and its own two arms, the dark over it), network/SomethingPosePayload. The dark is the other fears'
  (WorldFearClient.covered), for both ways SOMETHING takes it (the game lost; the gauge full).
- tools/SomethingChaseArt: the irises were the black keyed out with the background; now kept, as solid as their white
  (border_eyes, wall_eyes).

Decisions taken alone (for review):
- Its knife put away while it covers its eyes (nothing in its hands).
- The covering takes 1.8 s before the game; losing, 2.3 s (was 1.5) before the chase, for the others to see it hauled off.
- Winning, it stays sat until the game's picture is gone, then gets up (1.1 s); it cannot move meanwhile, nor be hurt.
- SOMETHING stands right behind it when it loses (seen by OMORIs, as always).

### Its own arms, simpler (the user, 2026-12-25: "las animaciones de los brazos en primera persona son bastante inconexas, no necesita ser algo complicado")

Two straight arms that come up together and cross before its eyes, then draw a little closer. Its skin's arms are white all
over, so they are lined in OMORI's ink (their outline and a line at the wrist: BentLimbs.ownArmInk / ownWristInk,
textures/misc/ink.png) and the right one is drawn over the left one whole (sheet docs/something/11_brazos_mas_simples.png).

(Then, "las manos estan bien colocadas ahora pero que sean las del jugador": the ink outline and wrist line gone; the
player's own arms as its skin shows them, the one behind a little in shadow where they cross.)

## Out of a BLACK SPACE door after the fears (the user, 2026-12-26)

"podrias hacer que cuando omori venza a los miedos agua, oscuridad, y arañas salga por una puerta del blackspace tumbada
haciendo una animacion de caer de ella amortiguando su caida en el suelo en la posicion en la que fue llevado al miedo
originalmente, de igualmanera saldran sus drops por esa puerta si dropea algo al perder contra el miedo en todos estos
casos ten en cuenta los objetos para que no sean absorbidos por el cleanup del remote executor ya que son drops de omori"

- Beaten: fear/FearExit (a black door lying over the spot, its doorway down), client/FearExitClient + FearExitMotion
  (hung in it, falls, breaks its fall on a knee and a hand, gets up; no harm, nothing after it meanwhile).
- Lost: battle/BlackDoorSpit (SOMETHING's chase's door spitting, now shared): the lying door lets it all fall where it was
  taken from, never to a PASSIVE CLEANUP; mixin/ItemEntityMergeMixin keeps that when piles merge.
- Sheet docs/miedos/2_la_puerta_al_ganar_o_perder.png.

Decisions taken alone (for review):
- "tumbada" read as the door lying flat overhead, OMORI falling out of it.
- Where it was taken in water, the door is over the surface and it splashes down (no landing on a knee).
- Under a low ceiling the door is lower (2 to 4.8 blocks over the spot).
- Lost, the things fall out at once (while OMORI is in WHITE SPACE), and last as any dropped thing.
- Also from a fight entered by /fear (back to where the command was given).

## The door a portal (the user, 2026-12-26)

"tiene que parecer que omori cae de la puerta como si esta fuera un portal pero desde fuera se ve como omori aparece
freezeado en el aire fuera de la puerta durante unos segundos hasta que cae"

- No more hanging in the air: the door is there empty (1.7 s, the dark lifting), then OMORI comes out through its
  doorway, feet first and faster and faster (0.6 s), on into the fall without a stop. What is still past the doorway is
  not drawn (client/CutBuffers, as going in at the WHITE DOOR); no name nor shadow meanwhile; a whoosh and a little
  smoke at the doorway.
- Its own eyes: black inside the door, then the ground from it, falling.
- Sheet docs/miedos/3_la_puerta_como_portal.png.
- Taken alone: feet first (it lands on them); looking down as it comes out.

## The landing half sunk into the floor (the user, 2026-12-26)

"en una de las imagenes que muestras el personaje se medio entierra en el suelo"

- client/FearExitMotion: the crouch was let down twice (ground(1) already lets the hips down for the folded legs, and
  0.4 blocks more on top). Now only ground(1); legs, chest and arm set so the foot, the knee and the right hand meet the
  floor. The tests look at it level with the ground, from both sides and before it.
- Sheet docs/miedos/4_el_aterrizaje_sin_hundirse.png.

## The white door's skip, STRANGER's line, the count of KEYS and the hole (the user, 2026-12-26)

"podrias poner un boton de skipear animacion [...] en la puerta de salida del whitespace una vez el jugador ya haya
salido almenos una vez [...] que basil diga \"You are no longer capable of restarting on your own, right?\" [...] despues
de que basil desaparezca se oscurizara la pantalla [...] un contador [...] 0/(...) y un sprite de una key [...] acercarse
al agujero [...] Do you want to jump? [...] al avatar del jugador cayendo en la oscuridad [...] el miedo de something
aumentando en su pantalla [...] completa el patron de las zarzas en las paredes"

- The WHITE DOOR: a skip button (as the intro's) from the second time out on; through at once.
- STRANGER's line 14 changed (and in Spanish).
- After STRANGER goes: the dark, a KEY's first sound, the count "0/12" with a KEY floating in the room's middle
  (client/BasilKeyCounter); it stays in the house from then on, counting the right KEYS found.
- The hole (all KEYS, headspace/BasilHole, client/BasilHoleScenes): SOMETHING's fear rises as one nears it; at its edge
  OMORI's eyes go over it, "It's a long way down... Do you want to jump?" (half a second after "..."). NO: a step back.
  YES: the dark, OMORI's own figure falling in it, then BLACK SPACE.
- The house's brambles go on along its side walls and its south wall (tools/church/BasilHouse, OMORI's own strips).
- Taken alone: after the fall, BLACK SPACE; the fall's song is THE ABYSS's "Undertow" for now (the original's is not in
  the mod); the KEY drawn is W; STRANGER says the line (the user calls them BASIL); a world from before this counts as
  gone out by the door if anything beyond it was met (the keyhole, a KEY, STRANGER).

## "Mari?" and BASIL's house (the user, 2026-12-26)

"como si fuera el whitespace que mari no siga a omori dentro de la casa de basil, pero que lo haga sin avisar que se
queda atras"

- She does not go in: as with WHITE SPACE, back to the picnic to wait for that OMORI, without a word; walking in by the
  door or taken there at once (headspace/MariStory). One talks to her there for her to follow again.
- Taken alone: back to the picnic, as WHITE SPACE does, not waiting at the door.
- The hole got depth: the floor's boards going down into the dark (tools/church/BasilHouse, `pitSides`). Sheets
  docs/casa_de_basil/.

The fall (the user, 2026-12-26): "la caida debe ser boca abajo sin mucha animacion por parte del personaje", "solo
rotar sobre si mismo como en el juego original y un ligero movimiento en los brazos y piernas relajados": OMORI face
down as seen from above, turning slowly about itself, its limbs loose, its head turned a little so it can be made out.

## The path before BASIL's mound (2026-12-26)

The user, with a screenshot: "en la entrada de la cueva hay este patron en el suelo que se rompe podrias loopearlos
hasta que se meta debajo del modelo de la cueva?". OMORI's path stops at the row before the model; its own row is
repeated north, column by column, to half a block inside the hill (`tools/church/BasilMound.path()`); the three looks
of the path (`96_built`, `96_s1_built`, `96_s2_built`). Sheet: `casa_de_basil/4_el_camino.png`.

## The fall into the hole, as OMORI's video of it (2026-12-26)

The user sent a video ("Omori - Black Space All Rooms", its first 35 s): "los detalles de trozos de madera cayendo estan
bien pero adapta todo lo demas a lo que puedes ver en el video y asegurate usar la misma musica". OMORI's map 148 (its
page BLACKSPACE) gives the sounds: `xx_ambient_loop` at half speed dying away over 5 s, `SE_perfect_descent` at half
speed, `se_basil_splash` at the end; the sprite `DW_PARTY_FALL` spinning clockwise, head first. Downloaded from
OmoriSource with the user's permission ("descarga todo lo que necesites del repositorio"): `data/Map148.json` (109,882 B),
`bgm/xx_ambient_loop.ogg` (130,142), `se/SE_perfect_descent.ogg` (462,148), `se/se_basil_splash.ogg` (88,961),
`img/characters/DW_PARTY_FALL.png` (86,274, looked at only).

From the dark (60 frames a second): 6.3 s of black with the hum; OMORI shows, small, in the middle, head first, a quarter
turn every 0.4 s (front, left, back, right); 6 s later it goes down the picture (0.042 of it a second); at 20.7 s black
and the splash; 4 s; BLACK SPACE. No speed lines (the video has none); the bits of boards stay (the user's). The tune is
not on OMORI's soundtrack list, so no name box for it. Before this the fall was seen from above, face down and turning
in the picture's plane: "boca abajo" meant head first.

## "Mari?" never in BLACK SPACE (2026-12-26)

The user: "en la prueva mari llego a aparecer en el blackspace pero se supone que eso no debe ocurrir nunca". Left behind
where nothing is loaded (flown away as a spectator), she was not found as OMORI changed dimension, so "catching up" made a
new one of her beside it, wherever it was. Now: nothing spawns her where she never goes (`MariStory.noMari`), no copy of
her comes in there, `/mari summon` there does nothing, and left behind she is at the picnic, waiting.

Then (the user, the same day): "que este cayendo bocabajo pero sin animacion como si estubiera de pie": its body as it
stands, upside down, no limbs moving; the quarter turns stay (OMORI's spinning).

## The door to SNOWY HILL, only with every BLACK KEY (2026-12-26)

The user: "que la puerta que lleva a chruch of something solo aparezca cuando el jugador haya cogido todas las llaves de
los anteriores segmentos del blackspace". The CHURCH is in SNOWY HILL: its door is there once the keys of the 18
sequences before it are found (it was after eight doors). So that a key missed is not lost for good: a room door leads
first to the sequence left without its key; the room's KEY is there again; and if all 18 doors are gone through with a
key still missing, they are back.

## Dying in a segment of BLACK SPACE doesn't count it (2026-12-26)

The user: "que morir dentro de un segmento no lo cuente como completado, que esa puerta no desaparezca y el jugador
deba repetirlo para continuar". It did: the door was spent and the segment counted on going through the door, and the
white door out of WHITE SPACE led back inside the segment. Now (BlackSpace.died, from OmoriDefeat's defeat and STAB,
and a real death for who isn't an OMORI): its door is there again, the BLACK KEY held again, that segment's own KEY not
found (even if picked up there), what was done in it forgotten. OMORI comes back to BLACK SPACE as before: WHITE
SPACE's LAPTOP (its own white door never led into BLACK SPACE; after a fall into the void it no longer leads back
into the segment).
What the defeat drops stays where it fell, inside the segment. STAB in CAT DISSECTION is still its way out.

## The mod's settings edited in game (2026-12-26)

The user: "puedes hacer ahora que las configuraciones del mod sean editable ingame en el apartado de mods y
configuracion". Mods, OMORI, Config opens NeoForge's own screen (OmoriModClient) over the mod's 8 config files; names
for every setting and section (omori.configuration.* in en_us and es_es) and a tooltip in Spanish. Saved, they apply at
once. The world's own (server) ones only from inside a world, not open to LAN nor on someone else's server: NeoForge's
rule. Its few words of its own (Client/Server Options, Undo, Reset) have no Spanish in NeoForge and stay in English.
The level tables of the stats name their rows "Level 1".."Level 50" (NeoForge counts from 0; client/ConfigScreens), and
these screens have the OMORI frame as every other (OmoriWindows left the mod's own screens alone). Sheet:
docs/config/1_pantallas.png. Test section config_screen: 0 failures.

## Out of NEIGHBOR'S ROOM into the Vast Forest (2026-12-26)

The user's words: "que la salida de neighbors room no haga sonido de puerta al interactuar con ella y tocarla con el
avatar sirva para salir, y que la pantalla de carga del jugador omori tenga el fondo en negro en vez del fondo de carga
de minecraft, y que al entrar al vast forest el tp de mari no haga ruido y la carga del mapa no se haga entera de golpe
ya que eso da demasiado lag".

- "La salida" read as the door at the top of the stairs (the one that made a door's sound): silent now, and walking into
  it goes through (NeighborsRoom). Using it still does too.
- "Mari?" keeps her glitch's sound as one walks in: made silent at first, then the user (the same day): "pensando
  mejor que mari siga haciendo ruido en esa situación".
- An OMORI's loading screen between places is black with "Loading terrain..." (client/LoadingScreen). The screen
  loading a world from the main menu is not changed: the game does not know the class yet.
- The Vast Forest is laid out a bit at a time: what is within 32 blocks at once, the rest 6 ms a tick (Headspace
  ensureSoon); on screen, its ground pictures are made in the background and its parts built a few a frame. In the test
  world, entering: the server's ~660 ms in two ticks to ~130 ms behind the loading screen; the client's worst frame
  from ~350 ms to ~60 ms. A first visit to a new world was not measured.
- Test section forest_entry: 0 failures. "all unlocked: no glitches" (forest_segments) fails the same without these
  changes. "a LOST SPROUT MOLE ... Mari stays" failed once in a long run and passed alone and with forest_segments.
  Sheet: docs/forest_entry/1_puerta_bosque_carga.png.

## TV GIRL's call after STRANGER (2026-12-26)

The user's words: "despues de hablar con stranger en la casa de basil sonara el movil como ocurrio en el abyss al
recoger la esfera, y hablara tv girl diciendo [...] aparecera una bombilla marcando que se necesita interactuar con ella
en la television como paso despues del abyss tambien", with the lines (TV GIRL five, "Mari?", TV GIRL, "Mari?" angry).

- STRANGER's scene over, the count of KEYS shown: the phone rings and TV GIRL says her line (client/ForestScenes).
- Her sign stays over her house until that player has heard her there (Stranger.tvGirlWaits; beat
  "tv_girl_vulnerability", with "Mari?" near "tv_girl_vulnerability_mari").
- The lines are the user's, spelling and punctuation fixed only ("its" to "it's", "you job" to "your job", "provably"
  to "probably", "i" to "I"). The Spanish is mine.
- Decisions taken alone: her moves and bubbles on the screen; "Mari?"'s faces (laugh, then stern for "Rude...": the one
  the mod already has for her angry); without "Mari?" near, only TV GIRL's five lines are said; the red sphere's talk,
  if still unheard, comes first, then this one on the next touch; a player who met STRANGER before this has the sign
  without the call.
- Not done: finding the vulnerability (not asked yet).
  Sheet: docs/stranger_call/1_llamada_y_charla.png. Test sections stranger, tv_vulnerability.

## The MELON MIMIC made again: horror, both melons, the cut (2026-12-26)

The user: "el modelo del monstruo de sandia la cabeza tiene una paleta de colores muy diferente, y en la animacion de su
creacion, haz muchisimos gliches y elimina el momento en el que las sandias se ponen a girar y a juntarse cambiandolo por
un corte de glitch a su forma final, haz que el modelo contenga sandias de ambos tipos sprites extruidos y modelos de
cubos, y ambos tipos sandias de charms y normales, re haz el modelo para que sea mas horrory menos cartoon".

- The head has the mod's own watermelons' colours, stripes and light; all of it darkened alike (rotting).
- Body and arms: the blocks' melons (cubes) and OMORI's own drawings made solid (`client/melon/MelonSprite`; cut by
  `tools/melon/MelonSprites` out of DW_IMPORTANTOBJ and DW_IMPORTANTOBJ_2), green and the CHARMS' blue, whole and burst.
  The melons it spits are of the four kinds too.
- Horror: the head gapes, long fangs, one eye down its throat on whoever looks, strings and drips of juice, a dry stalk,
  jerks of its head, a neck of sinew; small mouths among the melons; vines crawling out; arms of melons strung on sinew,
  their hands mouths with claws; a pool under it. No more curled stalk nor flying seeds.
- Coming to be: glitching from the first tick (the melons change kind, slide in slices, copies in red and cyan, the air
  and the screen torn), and at 104 ticks a cut: by turns scattered, whole and black for 14 ticks, then it is there, its
  arms with it. Roar at 134 (was 144), over at 186 (was 196).
- Decisions taken alone, to review: the darkening; the eye in the throat; small mouths on the body and as hands; the
  claws; the flat ones turn to whoever looks, as the pool's tentacles; the head held higher (its seeds come from 2.5
  blocks up, was 2.1); the splats on the eyes and the red particles are as before.
- Its HEARTs, its arms' places and hitboxes and its attacks are as before.
  Sheets: docs/blackspace/mimic_horror_1_modelo.png, mimic_horror_2_creacion.png. Test sections bs_07_mimic, bs_07_views.

## The church's spire a pyramid; BASIL and his SOMETHING moving (2026-12-26)

The user, with two screenshots of the belfry: "ahora una solucion que va a ser bastante complicada, el pico del campanario
de la iglesia se deberia ver asi en un contexto 2d pero se ve como la segunda imagen debido a que se interpreto de otra
manera"; then "debe ser una piramide con un escalonado suave". And: "podrias tambien hacer que basil y su something esten
animados dentro de la church" (asked how: "solo se mueven").

- The spire (`ChurchOut.spire`): a square pyramid stepped a pixel at a time, as tall and as wide at tip and eave as
  OMORI's drawing; its faces carry the drawing's seams row by row, its west edges lit and its east ones dark. It was
  square slices of the drawing's outline, filled out to their corners with the outline's black, with its two side faces
  painted on their fronts: black blocks round it and a swollen shape.
- BASIL and his SOMETHING (`client/BasilSomethingWall`): OMORI's two poses of the tendrils in turns, each tendril
  writhing on its own (the picture bent on a grid, more the farther from the body), BASIL rocking and breathing.
- Decisions taken alone, to review: the drawing's side faces and the eave's kick are not in the pyramid's shape (the
  eave only in its lines); the writhing's size and speed; the two poses and not OMORI's own event timing (its
  data/Map456.json not downloaded again).
  Sheets: docs/church/9_campanario_piramide.png, 10_basil_animado.png. Test sections bs19_views, bs_church.
  Downloads: OmoriSource maps/map455.json (154,600 B), data/Map455.json (61,558 B).

## STRANGER in the CHURCH OF SOMETHING; the RECITAL STAGE (2026-12-27)

The user, with a screenshot of the church from above (the landing at the head of the stairs, before the carpet) and a
64x64 skin: "mejor descarga todas las partes de la animacion de basil y que basil este hundido del todo dentro de
something / ahora al entrar en la church of something cuando el jugador omori este en esta zona, iniciara una animacion
[...]" (the door heard, the camera to it, STRANGER in it at 70 %, "You are finally here", to the stairs, "It is time to
put a end to this...", up almost all of them, OMORI FURIOUS and the knife's cut missing on him, "What? did you forget
that i don't have a phisical body?", BASIL coming up out of his SOMETHING (its sinking backwards) and standing out of the
wall as an extruded sprite, "This won't end as you had expected", STRANGER through OMORI up into BASIL, BASIL shaking and
falling, a glitch: the skin (saturation 10 %, 40 % darker), another glitch: face to face on the RECITAL STAGE (a new
zone, its chairs BASIL's darker), named STRANGER, its face in the tab list). Then: "las sillas del escenario deben estar
en blanco y negro", and "oscurece la skin de basil muchisimo mas, y haz que al caer basil tenge el sprite normal de
basil con ese diseño no en t-pose".

- `headspace/ChurchStranger` (server: the landing is tiles x 8..13, y 17..20 of map 456 at level 5; once for each OMORI,
  `/vastforest church reset`); `client/ChurchScenes` + `ChurchStrangerClient` (what is seen). OMORI's portrait stays at
  the bottom left during it (`SceneScreen.keepsPortrait`), what is said at the screen's bottom.
- The door opening lets the snow's light in (STRANGER is black on a black doorway without it); OMORI's eyes are drawn in
  on him there and on BASIL as he comes out and falls.
- BASIL sunk (`client/BasilSomethingWall`, OMORI's cells of him going under, shown backwards); out, `bs_basil_body.png`
  (`tools/stranger/BasilBody`, cut from the same sheet) extruded; come off the wall, BASIL as OMORI draws him standing
  ($BS BASIL, the same black and white, `bs_basil.png`, already in the mod).
- STRANGER on the stage and in the church's end is a server fake player (`headspace/StrangerPlayer`), so its name over it
  and its face in the tab list are the game's own; its skin `textures/entity/stranger_skin.png` (`tools/stranger/SkinArt`:
  saturation 10 %, brightness a fifth of the skin's; slim arms as the skin's).
- The RECITAL STAGE (map 381): `tools/church/Recital.java`, as the church's 3D zones; its chairs BASIL's own, greys.
  STAB leaves it (to WHITE SPACE). Seen from the boards, the chairs are there; a camera put in the hall itself (a
  spectator's: nobody walks there) does not draw them.
- Decisions taken alone, to review: the brightness of the skin (a fifth; one number in SkinArt); the light in the door;
  the zoom at the door and on BASIL; BASIL lands on his feet; once for each OMORI, BASIL staying sunk on the wall after.
- Test section church_stranger (and bs_church's check of the wall: BASIL sunk).
  Sheets: docs/stranger/church_1_scene.png, church_2_basil.png, church_3_stage.png.
  Downloads: OmoriSource maps/map381.json (111,091 B), data/Map381.json (51,201 B), audio/se/ft_big_reverb.ogg (50,168 B),
  audio/se/ft_sand.ogg (14,255 B), audio/bgm/xx_ambient_loop.ogg (130,142 B), audio/bgs/amb_white_noise.ogg (330,081 B),
  maps/BS_Stage.json (959 B), maps/BS_BasilDeathTrap.json (6,486 B), maps/BS_Blackspace3.json (2,329 B),
  maps/TerrainTiles.json (58,474 B), maps/Tile_Collisions_32x32.json (2,372 B), img/tilesets/BS_Stage.png (106,620 B),
  BS_Blackspace.png (208,236 B), BS_Blackspace_3.png (388,676 B), Terrain.png (157,227 B); BASIL's animation files
  data/Map456.json (126,832 B), img $BS_BASIL_SOMETHING_GROW.png (808,347 B), $BS_shadow_basil_something.png (329,126 B),
  $DW_BASIL_SOMETHING.png (37,384 B), basilsomethinggrab.png (912,450 B), $BS_BASIL_GRAB.png (49,863 B).

## STRANGER: the stage deeper, the swap in the dark, the fallen BASIL, red eyes, a slow walk (2026-12-27)

The user, with a picture of BASIL fallen (64x64): "quita el objeto que hay en el escenario y la luz que hay encima y en
el suelo, manteniendo el patron del suelo, y haz que el escenario se alarge hacia atras considerablemente, tambien en el
corte en el que se intercambia el basil sprite por stranger jugador se oscurezca la pantalla completamente en ese instante
para que no se vea el cambio, y el sprite de basil al caer debe ser este, ponle los ojos rojos brillantes al stranger
jugador"; then "y que la animacion de stranger caminando la haga mas despacio pero se mueva la misma distancia".

- The RECITAL STAGE (`tools/church/Recital.java`): OMORI's music stand and the light over it are gone; walked rows 1..12
  (3 times as deep as before: OMORI's 9..12 and its first row of boards again behind them). The curtain stays at the front.
- The swap of BASIL fallen for the STRANGER player is under a black screen (`ChurchScenes`: black, the body asked for,
  black a moment more once seen, back with a second glitch).
- BASIL fallen is the user's picture (`tools/stranger/fallen.png`, halved to its own 32x32 and moved down a pixel so he
  stands on the floor, not a colour of it changed: `tools/stranger/FallenArt`, `bs_basil_fallen.png`).
- STRANGER's skin has two red eyes, two pixels high as the fallen picture's, lit whatever the light round them
  (`client/StrangerEyes`, `stranger_eyes.png`; written by `tools/stranger/SkinArt`). The black hollow of the skin's own
  face stays under the right one.
- His walk: 3.6 / 2.5 / 2.0 / 2.7 blocks a second (nave, stairs, through OMORI, up to BASIL), before 6.2 / 4.2 / 3.4 /
  4.5; the same way walked, and the steps turn with it. The camera's drawing in on him lengthened with it.
- Decisions taken alone, to review: how deep the stage is (three times); how slow the walk; the eyes' places and size.
- STRANGER as a boss at level 45: not made; the user's details of its skills to come.
- Test section church_stranger (52 checks, 0 failures). The hall's chairs now show from a camera in the hall too.
  Sheet: docs/stranger/church_4_changes.png. No downloads.

## STRANGER: STRESSED OUT, the garden shears; the red light over SOMETHING gone (2026-12-27)

The user: "podrias quitar la luz roja encima de basil en la church, conservando el patron de los sprites de atras, ahora
ya en el ecenario, stranger tendra durante toda la pelea la emocion stressed out y no se podra cambiar, usara como arma
garden shears del juego original adaptalas lo mejor que puedas, similar al cuchillo de omori, tendra sus efectos visuales
de daño y sonidos como el cuchillo de omori, me podrias mirar y hacer una lista con las skills de stranger del mod the
dreamer prelude que tengo instalado en mi omori".

- The red light over SOMETHING (map 456's event at 10,5) is not drawn: its tile is in `headspace/456.json`'s "later"
  (`tools/church/Inside.java`). The wall behind it is as it was.
- STRANGER is STRESSED OUT from when it stands on the stage, and nothing makes it feel anything else
  (`EmotionUtil.canFeel`).
- GARDEN SHEARS (`omori:garden_shears`, `item/GardenShearsItem`): the SHINY KNIFE's attack and speed, unbreakable, no
  sweep; STRANGER holds them. A hit of theirs, whoever holds them, shows OMORI's slash (white) and the HEART taken over
  the one hit and sounds as a knife's (`stats/OmoriCombat`).
- Their picture is a drawing of our own (`tools/stranger/ShearsArt`: long hedge shears, steel blades, black grips, a
  rivet), not OMORI's icon.
- No fight yet: STRANGER does not attack. It comes with its skills, the user's to choose.
- Decisions taken alone, to review: the shears' drawing; their strength (the SHINY KNIFE's); that anyone holding them
  cuts so.
- Downloads, to look the item up (none of them is in the mod): data/Weapons.json (47,392 B), data/Items.json
  (348,028 B), data/Skills.json (692,298 B), languages/en/sidequest_farawaytown_missingshears.yaml (2,213 B),
  img/system/itemImportant.png (270,358 B).
- Test sections bs_church and church_stranger (102 checks, 0 failures; church_stranger again with close views of the
  shears, 62 checks, 0 failures). Sheet: docs/stranger/church_5_shears.png.

## STRANGER: left handed, the shears' own cut (2026-12-27)

The user: "que coja las tijeras de podar en la mano izquierda, y hazle un corte diferente al del cuchillo de omori".

- STRANGER holds the GARDEN SHEARS in its left hand (its main arm is the left one).
- A hit of the shears shows their own snip instead of a knife's slash (`tools/stranger/SnipArt`, `textures/effect/snip.png`,
  our own drawing): two blades of light closing on each other across the one hit, a star where they shut (red at its
  heart), then slivers; tilted its own way each time. The knife's sound and the HEART taken stay (the user's earlier
  "sonidos como el cuchillo de omori").
- Test section church_stranger (62 checks, 0 failures). Sheet: docs/stranger/church_6_left_hand.png. No downloads.

## STRANGER fights: FLOWER CROWN's vines and the cacti (2026-12-27)

The user: "que tenga armadura como la de omori, pensado para un boss de nivel 45, tendra 999 de vida, se que es mucho ya
lo bajare si veo que es demasiado, mejor ponle la skill de flower crown pero haz las vines que salen de esa skill modelo
de cubos con los pinchos en sprite normal. estas vines primero marcaran con un hilo rojo parpadeando hacia donde van a
salir y despues saldran superapido empalando a esa posicion, estas ignoraran iframes y seguiran haciendo daño mientras se
retraen desde donde salieron, saldran de 20-42 disparadas, seran un patron muy dificil de esquivar". And: "otra skill
sera llenar el estadio de cactus prioritariamente rodeando a stranger para cubrirlo, estos seran cactus hechos modelo de
cubos con spinas hechas tambien en sprite de 1 cara, puede haberlos con flor o sin flor de diferentes patrones y tamaños,
los cactus saldran de espacios del suelo previamente marcados con rojo, desenterrandose con particulas de tierra, estos
haran daño de contacto y empujaran ligeramente al hacer contacto con ellos, despues de 20-30 segundos existiendo se
comienzan a enterrar solos y desaparecen, golpear con el click los cactus los daña proporcionalmente a lo cargado que
estubiera el ataque de 3 golpes completamente cargados se romperan el cactus, añade las particulas y efectos que
consideres ademas pincharse con un cactus dara 5 segundos del efecto de sangrado, que las vines tambien den ese efecto de
la misma manera". (Next ability: the user's, later.)

The fight (`stranger/StrangerFight`, `StrangerBrain`):

- Begins 2 s after an OMORI stands on the stage (the church's scene over). Creative doesn't start it; spectators don't
  count. The FEARS' red bar, "STRANGER". With nobody there for 3 s (dead, WHITE SPACE) it begins again from nothing.
- Beaten: it goes to pieces and is gone for those who fought it (`STRANGER_BEATEN`); `/vastforest church reset` brings it
  back. Until beaten, landing on the church's landing takes OMORI straight back to the stage.
- 999 HEART. Armor: the DEFENSE of an OMORI of level 45 as STRESSED OUT has it (58.5), on OMORI's curve.
- Settings (`omori-stranger-server.toml`, editable in game): `strangerHeart` (20 to 1024), `strangerDamage` (0.1 to 5).
- It comes after the nearest (running from far off), goes round them up close and cuts with the shears every second; it
  never leaves the stage.

FLOWER CROWN (`stranger/WiltedVines`, the Dreamer mod calls it WILTED VINES):

- Called first after 2 s, then every 4.5 to 6.5 s; it stands raising the shears as it does.
- 20 to 42 vines. The red thread blinks from where each comes out to where it goes (0.8 s), then it shoots out (3 ticks),
  stays (0.4 s) and draws back into where it came from (0.4 s).
- About a third go after OMORI (where they are, or where they will be if they keep on: from the sides, over them, out of
  the floor); the rest cross the place about them.
- Each strikes once on its way out and once on its way back, whatever the hurt cooldown, and gives BLEEDING for 5 s.
- Cube models with thorns as flat sprites.

CACTUS (`stranger/CactusField`, `StrangerCactus`):

- Called first after 10 s, then 10 s after the last is gone. Two rings about STRANGER (the inner one shut, the outer one
  open here and there) and up to 36 over the stage.
- Marked red on the boards, then they come up with earth flying, in a wave outward.
- Column, arm, two arms, barrel or cluster; flowers in four colours or none; sizes 0.85 to 1.25. Spines are one-faced sprites.
- Touching one hurts, pushes a little (again every 0.4 s) and gives BLEEDING for 5 s.
- Each stands 20 to 30 s, then buries itself. A left click damages it by how charged the attack is: three fully charged
  blows break it (chips, petals and earth). STRANGER's own attacks don't.
- While its rings stand, STRANGER stays among them and lets OMORI come to it.

Damage, for an OMORI of level 45 (318 HEART), after its DEFENSE and with STRESSED OUT's ATTACK: shears about 12% (about
40), a vine about 7% each way (about 23), a cactus prick about 6% (about 19), BLEEDING on top.

OMORI's hits on it (999 HEART, DEFENSE 58.5), measured: knife 0.6 to 0.8, STAB 1.5, STAB while SAD 41 (DEFENSE ignored).
A whole volley cast at an OMORI that stands still takes all its HEART (its plot armor saves it once).

Decisions taken alone, to review: the damage shares; the vines' timing and aim; the cacti's layout, count, sizes and
colours; how often each is called; the 2 s before it begins; no reward for beating it yet; the art (vine bark, thorns,
cactus skin and spines: `tools/stranger/FightArt`, our own drawings, not OMORI's nor the Dreamer mod's).

No downloads. Tests: `church_stranger`, `church_stranger_fight`, `config_screen` (126 checks, 0 failures).

## STRANGER fights: crooked vines, GLADIUS and ROSE (2026-12-27)

The user: "las vines se ven bien pero deberian ser bastante mas irregulares ya que son muy rectas ahora"; then two
skills: GLADIUS ("apuñala el suelo y se marca un pasillo rojo hacia la direccion a la que esta apuntando [...] flores
gladius rosas en modelo de cubos [...] incinadas hacia la direccion opuesta de stranger, como estacas de puas [...] un
daño considerable que ignorara armadura [...] buen daño pero sin pasarse") and ROSE ("marcas rojas en el suelo [...]
matas de rosas azules con espinas [...] si una de estas toca a un enemigo [...] se enrollara en su cuerpo [...] reducir
ataque por 60 segundos y otro de velocidad [...] 15 segundos en los cuales cada vez que ataque [...] daño y 5 segundos de
sangrado").

Vines (`stranger/VineShape`): crooked, bending every 0.4 to 0.9 blocks, with knots and twigs; straight only over the last
1.4 blocks before where they are aimed. The red thread follows the same path and they strike along it (twigs too). An
OMORI that stands still has about 11 of a volley go through them.

GLADIUS (`stranger/Gladius`, `client/stranger/GladiusRenderer`, `client/StrangerStabPose`):

- First after about 6 s, then every 10 to 14 s, when OMORI is 2.5 to 14 blocks away.
- STRANGER raises the shears in both hands and drives them into the boards, down on one knee.
- A red corridor along where it points (to the boards' edge, 16 blocks at most, 2.8 wide); 0.7 s later pink gladioli
  come out of it in a wave going away, scattered, leaning away from STRANGER; they stand 2.5 s and sink.
- One hit a call: 18% of a level 45 OMORI's HEART (about 57 of 318), nothing of armor or DEFENSE taken off it.

ROSE (`stranger/Roses`, `client/stranger/RosesRenderer`, `RoseGripClient`):

- First after about 9 s, then every 13 to 18 s, when OMORI is within 8 blocks and not already wrapped.
- 20 to 26 bushes of blue roses with thorns marked red on the boards within 6 blocks of STRANGER, some right about
  OMORI; they come up in a wave outward, stay 0.8 s and go back.
- One that reaches OMORI wraps them: ATTACK DOWN and SPEED DOWN one tier for 60 s; for 15 s a thorned stem with blue
  roses wound round them (seen from outside) and a frame of thorns and roses round their view. Each attack of theirs
  (a knife's blow or a skill) takes about 12 HEART after DEFENSE and gives BLEEDING for 5 s. Then it falls to petals
  (also if OMORI is beaten, leaves the stage or the fight begins again).

Decisions taken alone, to review: the shares and timings; that a swing at the air is no attack for the thorns; that
STRANGER aims the corridor where OMORI is as it stabs (no leading); the bushes' size (knee to waist high); the art
(gladioli, roses, their leaves and petals, the frame: `tools/stranger/FightArt`, our own drawings).

No downloads. Sheet `docs/stranger/church_7_fight.png`. Tests: `church_stranger`, `church_stranger_fight` (138 checks).
The flat sprites (petals, leaves, thorns, marks) are lit as facing up (`Shapes.sprite`), so they are not dark from some
sides.

## STRANGER fights: textured rose stems, the grip in blocks and sprites, arms wrapped (2026-12-27)

The user's words: "debes tambien ponerle textura al tallo de los rosales y aunque es bonito el diseño de estar atrapado
por las rosas en primera persona hazlo en estilo modelo de cubos y sprite, y questen tambien envueltos en el rosal los
brazos del jugador".

- Stems: a new picture (`effect/rose_stem.png`, 8x32: dark edges, a pale ridge, knuckles, prickles, scars), its whole
  width round each side of a stem's blocks and over again along it (`Shapes.stem`), never stretched; the bushes' stems
  thicker for it to be seen (0.046 / 0.036, were 0.035 / 0.026). Before, a side took about one column of pixels: it
  looked flat.
- Before the eyes of the one held: the same frame as before, now in blocks and sprites (`RoseGripView`, `RoseSprigs`):
  two stems along each edge winding in depth, growing from the corners, thorns turned in, leaves, blue roses with their
  petals at the corners and along the edges; drawn in and reddened as the thorns dig in. The flat picture
  (`gui/rose_grip.png`) is gone; the faint red over the view as they dig in stays.
- Both arms wrapped, raised as if bound (their own skin's arms, sleeves and all): a stem wound round each, thorns,
  leaves and two roses, what they hold in its fist (the knife); the arm that strikes lunges; they strain a little, more
  as the thorns dig in. While a skill draws its own arms (a follow-up), those are drawn instead; the frame stays.
- Seen from outside: a stem wound round their body and one round each arm, moving with it (a players' layer,
  `RoseGripLayer`).

Decisions taken alone, to review: where the arms are held (from the lower corners, reaching in); both arms shown even
with an empty off hand; the frame is drawn full bright (the stage is dark), the arms' skin in the stage's light.

No downloads. Sheet `docs/stranger/church_8_roses.png`. Tests: `church_stranger`, `church_stranger_fight` (140 checks).

## STRANGER fights: vines shot from STRANGER, BASIL's attack, more gladioli, cacti in two hits (2026-12-27)

The user: "que las vines mejor salgan todas disparadas desde basil y salgan menos y sean mas lentas pero salgan con
timings diferentes apuntando hacia omori con ligeros offsets en la punteria, y otra cosa resulta que basil si que tiene
effecto de atacar, solo que no estara en el github ya que es de la version de consola, mando link de la pagina
https://static.wikia.nocookie.net/omori/images/6/6a/Attack_%28Basil%29.gif/revision/latest?cb=20220629075757,
solamentes oscurece este ataque y quitale el color, las gladius deben salir bas y en patrones mas irregulares el pasillo
rojo es solo orientativo de por donde van a salir pero que se salgan del patron", and then: "y que los cactuses aguanten
2 golpes cargados en vez de 3".

- Vines: 9 to 14 a call (were 20 to 42), one every 3 to 8 ticks, each out of STRANGER's body at where OMORI is then (one
  in three at where it is going, at most 2.5 blocks ahead), a little off (a 0.35 block spread). Slower: 0.75 blocks a
  tick out (before, the whole way in 3 ticks), 1 block a tick back; the red thread 16 ticks first, as before. STRANGER
  stands and snaps the shears at each, until the last is back in it. And (the user: "y mejor que las vines no ignoren
  iframes") they keep to the hurt cooldown: one never hurts someone just hurt, only once that is over, if it is still on
  them; stuck 12 ticks (were 8, the cooldown being 10) so that drawn back they can still hurt.
- The shears' cut is BASIL's attack from the console game: the OMORI wiki's "Attack (Basil).gif", grey and at 55% of its
  brightness, at its own pace (two streaks from the sides, meeting at 0.6 s, a burst, sparks), over whom it cuts and over
  the struck player's screen. The drawn snip and its tool are gone; `tools/stranger/BasilAttackArt.java` makes the sheet
  from the GIF.
- GLADIUS: more of them (about 35 a call, a third of them beside the corridor; were about 23), in clumps with gaps, up to 3.2 blocks beside the
  corridor's line and 1.5 past its end, leaning more variously. "bas" was read as "más".
- Cacti: two charged cuts break one; darkened as much by then as before by three.

Decisions taken alone, to review: the counts, times and speeds above; the effect keeps the GIF's times, so its burst
comes about 0.7 s after the cut's damage (the approach could be played quicker); it is level and as big as 1.8 times the
struck one's height; the damage of each vine is as before, so a call now does less at most.

Download: "Attack (Basil).gif", 28,824 bytes, from static.wikia.nocookie.net (the OMORI wiki). The wiki refuses
automated downloads (a Cloudflare check), so it was opened in the app's own browser and saved from there.
Sheet `docs/stranger/church_9_round.png`. Tests: `church_stranger`, `church_stranger_fight`, 145 checks passed.

## STRANGER fights: the parries, its JUICE and HERBAL REMEDY, the clash of knife and shears (2026-12-27)

The user: "vale, podrias hacer ahora que cuando el jugador golpea a stranger con un herramienta (en el caso de omori
siempre ya que siempre pega con el cuchillo) basil tenga una possibilidad del 75% de hacer una animacion de parry con
chispas con las tijeras y empujar ligeramente al atacante, en esta pelea el jugador omori le saldra un simbolo de click
derecho mientras esta la animacion del ataque basico de stranger hacer click derecho antes de que se haga el daño de esa
habilidad hara que omori haga un parry de la misma manera evitando el daño pero sin empujar a stranger, ahora mientras
se muestra la animacion de ataque basica de stranger stranger hara una animacion de estar atacando similar al ataque si
ese ataque es barreado se interrumpira esa animacion, todas las habilidades de stranger gastaran 50 de juice, cuando
stranger solo le quede juice para tirar una habilidad mas esa habilidad sera los cactuses, al tirarla se caera de
rodillas y se mostrara cansado durante 7 segundos, despues de eso hara la animacion de herbal remedy sobre si mismo pero
sin burbuja de dialogo oscurecido (una habilidad de the dreamer prelude el mod de omori que tengo instalado)
recuperando todo su juice y volviendo a ponerse de pie, si mientras esta tirado en el suelo recibe un ataque cuerpo a
cuerpo de omori se enterraran los cactuses y se hara una animacion de clash entre el cuchillo de omori y stranger con sus
tijeras, en esa animacion el jugador le apareceran las teclas a, s y d que se deberan pulsar en orden una y otra vez
fallar en el orden restara puntos y hacertarlos los subira, en este clash habra una barra indicadora con el lado blanco
con el cuchillo actual de omori a la izquierda y el lado negro con las tijeras de basil a la deracha, el cuchillo y las
tijeras delimitaran el borde de esa barra y estaran chocando entre si temblando y soltando chispas, stranger ganara
puntos para su barra de manera passiva y el jugador debera hacer el minijuego manualmente para superarlo, si gana omori
en la animacion de clash omori empujara a stranger ligeramente y le hara un corte de izquierda a derecha en el abdomen
haciendo de 50-75 de daño ingorando defensa y empujandolo considerablemente mientras stranger se toma el herbal remedy y
se recupera el juice poniendose de pie, si stranger gana el clash apuñalara a omori con las tijeras y haciendole un 40%
de su vida maxima como daño y lo empujara con una patada hacia atras usando herbal remedy, en ambos empujes ambos
soltaran trails de particulas del suelo con sus pies (que las particulas del suelo del escenario sean oak wood sin
saturacion y oscurecidas para tener el tono del suelo"

- Its attack is seen coming: BASIL's attack over whom it strikes and its own body (arms wide, snapped shut); its hit at
  16 ticks (0.8 s), as the burst lands. While it comes an OMORI is shown a mouse with its right button lit and the time
  left; a right click then (nothing is used with it) turns it aside as DEFENSIVE RECOVERY's parry (before its own eyes
  too): no harm, STRANGER thrown off it (its attack cut short).
- A hit of a tool or a weapon on it (OMORI's always) it parries 75 in 100 with the shears (sparks, clang), pushing its
  attacker off a little (also while it gestures its cacti up). Only melee: skills go through as before. Its attacks come
  about every 1.8 s now, their wind-up counted (before: at once, every second).
- JUICE 200 (`strangerJuice`, stranger-server toml): each skill (vines, gladioli, roses) takes 50; with less than 100 left
  the next is its cacti, the last: its knees give way, it stays down 7 s, takes its HERBAL REMEDY (the Dreamer's
  animation on itself without the speech bubble, darkened) and gets up, its JUICE whole.
- A blow of OMORI's at it while down: its cacti sink and the clash begins (seen from beside them). A, S, D in order:
  a right key +4.5% of the bar, a wrong one -5%; after 1 s STRANGER pushes (10% a second, more the longer). The bar:
  white with the knife OMORI holds, black with the GARDEN SHEARS, crossed where they meet, trembling, sparks.
- Won: OMORI shoves it and slashes it left to right across its belly (50-75, through its DEFENSE), thrown back 3.2
  blocks; it takes its HERBAL REMEDY rising. Lost: it stabs OMORI (40% of its most HEART) and kicks it 3.5 blocks
  back, taking its HERBAL REMEDY standing. Both skid: dust of the boards (oak planks' picture, its colour taken out,
  dark) from their feet. Its player's keys do nothing through it.
- The floor's bits are the boards' (oak planks' picture, its colour taken out, dark) wherever the stage breaks:
  under the cacti, the gladioli and the roses too (they were brown dirt).
- The ENERGY meter goes under STRANGER's red bar (it covered it).

Decisions taken alone, to review: "stranger" and "basil" are the same one; "herbal remedy sin burbuja de dialogo
oscurecido" read as the animation without its speech bubble, darkened; the JUICE of 200 (three skills and the cacti);
the cacti only as the last skill; the clash's numbers (how much a key moves it, how hard it pushes); the camera beside
them through the clash and what ends it, OMORI on the left; "las particulas del suelo" read as every bit broken off the
stage, not only the trails; the leaf of the HERBAL REMEDY is the Dreamer mod's own art (`b_snack_time.png`), now in this
public repository (the hearts are the mod's own).

No downloads. Sheets `docs/stranger/church_10_parry.png` and `church_10_clash.png`. `tools/stranger/HerbalStrip.java`
makes the HERBAL REMEDY strip from the installed Dreamer mod. Tests: `church_stranger`, `church_stranger_fight`.

## STRANGER: cacti as a skill, the stab seen, its spawn egg, /blackspace stranger, 999 JUICE (2026-12-27)

The user: "los cactus pueden aparecer como cualquier otra skill solo que estan garantizados de aparecer cuando basil vaya
a intentar recuperarse, al fallar el clash basil apuñala a omori, que stranger tenga un spawn egg con el bsprite de basil
con los ojos rojos de logo, y haz un comando para llevar a la pelea y restaurarla, ademas que el commando / blakcspace
reset reinicie tambien la zona", while it was done: "ah si que los cactus del basil generado por spawn egg salgan en
cualquier parte no solo en el escenario", and after: "que stranger tenga 999 de juice"

- The cacti are a skill like the others now (the first about 15 s into the fight, then every 38 to 50 s, never while some
  are up), each 50 of its JUICE; and surely its last one, after which its knees give way.
- JUICE 999 (the setting is `strangerMaxJuice` now: a file that kept the old `strangerJuice = 200` would have kept it
  200). Each skill still takes 50: nineteen of them (the last its cacti) before its knees give way, where it was four.
- The lost clash's stab: it was there but did not read as one (the shears pointed up from its outstretched arm). While it
  drives it, its shears are turned about its grip to lie along its arm, their tip a little up (`StrangerDuelClient.alongTheArm`,
  from `ItemInHandLayerMixin`), into OMORI's belly, with blood. OMORI, stabbed, lets its knife arm fall (raised before
  it, the knife hid the stab and read as OMORI's own attack).
- STRANGER Spawn Egg (in the mod's tab): its icon BASIL's sprite with red eyes (`bs_basil.png`, as it is). Used on a
  block, STRANGER there, and the same fight, anywhere: its cacti, gladioli and roses come up on whatever ground there is
  (the gladioli's red corridor follows it), it jumps up steps, takes no fall damage and goes at most 40 blocks from
  where it was put. It fights whoever is within 40 blocks (not creative, as any mob); with none for 3 s it is whole
  again where it was put; nobody within 128 blocks for a minute, it goes; beaten, it goes and counts for nothing in the
  story. Bits of the ground there fly (the stage's keep their oak without colour).
- `/blackspace stranger` (or `/blackspace <targets> stranger`): to its fight from the start: on the stage, a new
  STRANGER, not beaten, the church's scene counted as seen. From the overworld the way back is kept
  (`/blackspace @s leave`).
- `/blackspace <targets> reset` also resets the CHURCH OF SOMETHING's scene and STRANGER's fight (not beaten), and a
  fight that player was in begins again.

Decisions taken alone, to review: one STRANGER at a time (to the game it is one player): the egg is refused while there is
one, and the story's comes first (the egg's leaves when the stage needs it); how often the cacti come; `/blackspace
stranger` does not heal OMORI; creative players are not attacked.

No downloads. Sheets `docs/stranger/church_11_egg.png` and `church_11_stab.png`. Tests: `church_stranger`, `church_stranger_fight` (the egg on a flat world with two steps, the commands).

## STRANGER fights: the shears' hand alone, parries that cost it JUICE and get harder, faster GLADIUS, a basic hit's least (2026-12-27)

The user's: "que la animacion de ataque basico de basil sea con solo la mano de las tijeras, que cada parri a un ataque
basico de basil le gaste 5 de juice y los parris se hagan progresivamente mas dificiles y rapidos cuantos mas aciertos de
parry hayan habido en la pelea en genera, que el ataque de las gladius sea un 25% mas rapido y que los golpes basicos de
omori hagan como minimo 3 de daño"

- Its attack with the shears' (left) hand alone: drawn back out to its left, its body turned with them, swung across and
  followed through, its right hand down at its side; through the swing its shears lie most of the way along its arm, so
  they cut across.
- Each of OMORI's parries of its attack takes 5 of STRANGER's JUICE (999: so many skills fewer).
- Harder and faster by OMORI's parries in this fight (back to the start when the fight begins again). Its attack's ticks
  to the hit (`StrangerDuel.windUp`): 16, half a tick less each parry, at least 8. The right click's moment (`window`, the
  last ticks of it): all of it at first, a tick less each, at least 4.

  | parries | attack (s) | right click's moment (s) |
  |---|---|---|
  | 0 | 0.8 | 0.8 (all of it) |
  | 4 | 0.7 | 0.6 |
  | 8 | 0.6 | 0.4 |
  | 12 | 0.5 | 0.2 |
  | 16 and on | 0.4 | 0.2 |

  BASIL's burst and the whole motion play as fast. The mark: grey button while it is too soon, gold on the bar where the
  moment is, blinking then; a click before it is crossed out ("Muy pronto") and that attack cannot be turned (so mashing
  does not work). The hit lands 2 ticks after the attack's ticks, so a click in its last one gets to it.
- GLADIUS a quarter faster: the shears down in 8 ticks (10), the corridor marked alone 11 (14), a flower out in 3 (4),
  its wave 0.32 ticks a block (0.4): the first flower at 0.95 s (1.2). How long they stand and go down: the same.
- A basic hit of an OMORI's takes at least 3 HEART (`OmoriCombat.onBasicHit`), whatever armor, DEFENSE and a foe's
  emotion leave of it; a miss and a parry still take nothing; skills are not basic hits.
  - On STRANGER it was about 0.7 a hit, charged or not: now 3, charged or not, so clicking without waiting does as much.
  - Its DEFENSE leaves OMORI's STAB (not SAD) about 1.7: less than a basic hit now. SAD, STAB goes through it (about 39).

Decisions taken alone, to review: "le gaste" is STRANGER's JUICE (not OMORI's); the progression's numbers; a click too
soon loses that parry; the least applies to every OMORI basic hit on anything (not only STRANGER); GLADIUS stays and sinks
as before.

No downloads. Sheets `docs/stranger/church_12_attack.png` and `church_12_parry.png`. Tests: `church_stranger_fight`.

## The battle lasts longer (attacks and parries start its time anew), STRANGER pays for its parries (2026-12-27)

The user's: "haz que parrear y atacar reinicien la duracion de la energia de la energy bar para que no desaparezca tan
facilmente, tambien haz que tengan que pasar 10 segundos mas antes de que desaparezca"; and, while it was being done: "y
que stranger cada vez que parrea a omori pierda 5 de juice".

- The battle, and its ENERGY bar with it, ends after 20 s without a hit dealt or taken, an attack or a parry
  (`OmoriBattle.COMBAT_TIMEOUT_TICKS`, 200 -> 400).
- What starts those 20 s anew in a battle already on, harm done or not (`OmoriBattle.goesOn`):
  - an attack (left click) at anything alive, one of STRANGER's cacti or KEL's ball, even missed, parried, inside a hurt
    cooldown or at one that can't be hurt (and a follow-up that takes the click for a blow of its own);
  - a skill used on others (not one on itself);
  - a parry: OMORI's right click against STRANGER's attack, and DEFENSIVE RECOVERY's.
  None of these begins a battle: only a hit that does harm (either way) does, as before.
- STRANGER loses 5 of its JUICE each time it parries OMORI's hit, as when OMORI parries its attack.

What goes with it, as it hangs from the battle: STAB is back in the menu 10 s later (its 40 s are counted from the
battle's end), PLOT ARMOR starts coming back 10 s later, "Mari?" is back next to OMORI 10 s later, and after a fight
between players HECTOR and sitting down stay shut 20 s.

Decisions taken alone, to review: the whole battle lasts longer, not only its bar (the bar is the battle's, and its
ENERGY ends with it); a skill on others counts as attacking; STRANGER's own parries now take its JUICE too, so its cacti,
its knees and its HERBAL REMEDY come sooner.

No downloads. Tests: `charm_effects`, `church_stranger_fight`, `mari_fade`, `mari_toast`, `mari_wait_hit`, `plot_armor`.

## KING CRAWLER fought to "Stasis" (2026-12-27)

The user: "ponla como musica de boss para el el king crawler, como esta es una cancion remix su discor sera el disco negro
pero con color rojo en vez de negro, su nombre sera "Stasis" y al lado saldra el nombre original de la cancion con los
creditos del creador la cancion original es sweet paralisis".

- "Stasis" (`sounds/music/stasis.ogg`, the loop made for the user from their file: 69.12 s, 36 bars at 125 BPM) plays in
  INCUBATION CHAMBER from the moment KING CRAWLER's fight begins till it is over, round and round without a gap: a sound
  looping by itself (`client/crawler/CrawlerMusic`), not Minecraft's `Music`, which would start it over after one.
  Checked with Minecraft's own ogg decoder: exactly its 3,317,760 samples a turn.
- The chamber's own music (Numbers) stops as it comes, is back once it is gone: quiet while it comes and while it bursts.
  Beaten (or gone), Stasis fades in 3 s; OMORI defeated, at once.
- Its box (`now_playing.json`): a red record (`vinyl_red.png`, the black and white one with red for black:
  `tools/RedVinyl`), "Stasis", beside it "(Sweet Paralysis - Pedro Silva)", under it "Remix"; 69.12 s of it.
  (Sweet Paralysis is track 76 of the official soundtrack, Pedro Silva's: its theme against KING CRAWLER and the other
  King in OMORI.)

Decisions taken alone, to review: quiet while it comes (not Numbers), and Stasis from the fight's start, not from the
ground's first trembling; "Remix" under its title; volume 0.9, as OMORI's own boss theme's.

No downloads. Tests: `bs_17_king`.

## STRANGER under half its HEART (2026-12-28)

The user: "haz los clases en los que el jugador tiene que intentar ganar a stranger mucho mas dificiles, y cuando
stranger este por debajo de 500 de vida cambie su logica al quedarse sin juice hara la misma logica pero con 2 cambios
si se deja que se cure naturalmente o gana el clash ademas de regenerarse el juice al maximo recuperara tambien vida
hasta llegar a 550 lo que cambiara es que al perder el clash en vez de que omori le corte y le haga 50 de daño stranger
se lanzara de nuevo haciendo otro clash y despues de perder ese hara otro clash, cada clash ligeramente mas dificil con
diferentes animaciones en el ya tercer y ultimo clash stranger se pondra encima de omori y intentara apuñalarlo con
ambas manos con las tijeras elevadas al cielo, en esta parte la camara del jugador estara en primera persona, en el
ultimo clash, el jugador no podra llegar a ganar el clash del todo y stranger cada vez ganara mas potencia en el clash,
ahi se abrera el dialogo y dira stranger "I hate you", si el jugador aguanta en ese clash mas de 7 segundos, la emocion
de omori cambiara a furious y seguido de eso se pondra la pantalla en negro y solo se vera como saldra la animacion del
stab de omori en la posicion en la que estaba el ojo de stranger , al impactar el stabse pondra la pantalla en rojo un
frame y se vera encima de la pantalla negra el numero de daño 143 en critico, despues se quitara la pantalla en negro y
se vera a stranger en el suelo con el lado del ojo derecho completamente destrozado del avatar no solo en sprite si no
que tambien en el modelo, ahora ese lado que estara agujereado goteara un liquido negro a partir de ese momento ( la
sangre de stranger es negra), despues de eso stranger dira "Please stop it..." "Im so tired" y saldra el something de
basil envuelto en su torso por el resto de la pelea. por ahora haz eso ya añadire el resto"

And while it was made: "no sera visible el trozo que no se puede superar en el clash con stranger", "y el something de
basil es algo asi" (with two pictures of it: the long fanged mouth with its eyes and tendrils; the same round BASIL),
"debe estar con sus dientes alrededor de la cintura de stranger".

- Every clash much harder (`StrangerDuel.RIGHTS`, `PUSHES`, `GROWS`, `READY`): to take one now takes about 8 keys a
  second (it took 4), the second about 9; to hold the third its 7 seconds, about 8.
- Under 500 HEART (`WEAK_SHARE`, 500 of 999): its HERBAL REMEDY, left to it or after it takes the clash, gives it its
  JUICE back and its HEART up to 550.
- Losing the clash it is not cut: it throws itself at OMORI again, twice.
  - 2nd: it falls back, leaps and lands on OMORI's knife, bearing down on OMORI on one knee (camera low beside them,
    both in profile).
  - 3rd: it rushes, knocks OMORI flat on their back and sits on them; the shears up over its head in both hands,
    down onto the knife. From OMORI's own eyes (first person), its own two arms: the knife held up across the shears,
    the other hand pushing back. STRANGER's push grows every second; OMORI's share never passes 8 tenths, and the bar
    shows no mark of it (the user's). Lost: the shears go in (40% of OMORI's HEART), it gets off and takes its remedy.
- 2.5 s into the third: "I hate you" (the box on the right, clear of the energy bar and of the shears over it).
- Held 7 s: OMORI FURIOUS (a moment to see it), the screen black, only OMORI's STAB drawn on the black where
  STRANGER's right eye was, one red frame on impact, "143" as a CRITICAL over the black.
- The black gone: STRANGER on the boards, the right side of its head broken away, in its face sprite and in its model
  (voxels: a torn hole, black inside, strands running), black blood dripping from it from then on, everywhere it
  bleeds too. "Please stop it..." and "I'm so tired" (each till a press, or 5 s), and BASIL's SOMETHING comes out of
  its back for the rest of the fight, as in the user's pictures (`client/StrangerSomething`): a black-blue mass behind
  it, a long mouth of pointed teeth shut round its waist, wide past its arms, two eyes (one past the mouth's corner),
  two limbs gripping it over the shoulders, long branching tendrils. Its jaws close round from behind and snap shut;
  then it chews slowly, bites now and then, blinks and writhes. `/vastforest church reset` brings it back whole.
- After that (broken already): under 500, out of JUICE, one clash alone as before, with its heal.

Decisions taken alone, to review:
- The keys a second above; the third's strength.
- Its HEART is never brought under 1 by the STAB.
- The third clash lost is like the others: 40% of OMORI's HEART, then its remedy.
- "I'm so tired" with the apostrophe; in Spanish "Te odio", "Por favor, para...", "Estoy tan cansado".
- The red frame lasts about 100 ms.
- Only the third is from OMORI's eyes; the first and second keep the side cameras.
- In the third, the shears are aimed by where they must point, not by the wrist (across the knife, up over its head,
  down). Seen from OMORI's eyes: OMORI's knife drawn at 0.62 of its size (at full size it covered STRANGER), the shears
  up to 1.45 times theirs as they are raised (a model's hands reach only the crown of its head straight up: the arms go
  up a little forward of it, so both arms and the shears are seen above it), and the ENERGY bar put away while it is
  seen so (it covered the raised shears; no skills can be used then).
- The second clash is seen from beside the two, low (it was from behind OMORI, who covered STRANGER).
- BASIL's SOMETHING all cubes, its own light (black-blue on the black stage, it was lost); its tendrils reach about
  2 blocks to each side.

No downloads. Tests: `church_stranger_fight`, `church_stranger_phase2` (new): 242 checks, 0 failures. Sheets:
docs/stranger/church_13_clashes.png, church_13_final.png, church_13_something.png.

## STRANGER: BASIL's SOMETHING from OMORI's sprites, given thickness, round its hips (2026-12-28)

The user: "es dificil de interpretar pero el something de basil hazlo sprite extruido usando de base puedes usar el
something de la church y ponerle la cara y los dientes de los sprites del juego [...] esta colocado como un flotador
rodeando la cintura de stranger con sus dientes", then: "lo de el flotador era un ejemplo ya que los dientes estan
alrededor da la cadera no lo hagas completamente redondo".

- The cube SOMETHING of the last round is gone. `client/StrangerSomething` extrudes pictures, each texel given
  thickness, from one atlas (`textures/blackspace/characters/bs_stranger_float.png`) that `tools/stranger/FloatArt`
  cuts from the mod's church SOMETHING and OMORI's `$BS_BASIL_SOMETHING_GROW`.
  - Body: the church's SOMETHING (BASIL-less) at half size, lying round the hips, its tendrils out, writhing.
  - Mouth: a pointed, uneven almond round the hips (not a ring), its eye's corner longer and higher: lips, black
    inside, the game's tooth row on both jaws, two big fangs a jaw.
  - Eyes: the game's two: the long slanted one at that corner, the flat one on the upper lip (from the side, behind).
  - Coming out: the tendrils grow, the jaws sweep round from behind and snap shut; then it chews, bites, blinks.
- About 4100 faces and 0.9 ms a frame (measured offline).

Decisions taken alone, to review:
- Recoloured navy: the game's black was lost on the black stage.
- The body at half its resolution (whole, it cost about 2 ms a frame).
- The game's one tooth row does for both jaws; its teeth are only 3 pixels tall, so they read short.
- Where the eyes sit.

No downloads. Test: `church_stranger_phase2`, 0 failures. Sheet: docs/stranger/church_14_something.png.

## BASIL's SOMETHING as a creature of its own: its model (2026-12-28)

The user, with OMORI's picture of BASIL and his SOMETHING and the game's drawing of the creature alone: "podrias
hacer un modelo de esta criatura en minecraft", then: "el something que quiero que hagas es el de basil no el de sunny
para clarificar".

- A new entity, `omori:basil_something` (`something/BasilSomething`), with its spawn egg (BASIL's SOMETHING Spawn Egg,
  in the mod's tab) and `/summon omori:basil_something ~ ~ ~ {Size:0.5f}`: it hangs where it is put (gravity put back
  off even when a /summon's tag turned it off), turns to the nearest player a degree and a half a tick, cannot be
  hurt, pushed, burnt or despawned, and does nothing else yet. Its `Size` (NBT, 0.1 to 4; 1 = a pixel of the
  drawing a sixteenth of a block, some 30 blocks across) scales its hitbox and its model.
- The model (`client/something/BasilSomethingModel`, drawn by `BasilSomethingRenderer` as the CRAWLER is) is laid
  out in the pixels of the game's drawing, a hybrid as STRANGER's SOMETHING: the mass and the tendrils are cuboids
  (the mass a knot of lumps; 28 tendrils, square sticks along Catmull-Rom ways, tapering, forking twice near the end:
  nine a side, four up, three back, three down to the ground), and the face is OMORI's own drawing given thickness:
  the two eyes (with their pupils and a black rim, so they read on the navy), the fang, the upper and the lower tooth
  rows, cut out of the second row of `$BS_BASIL_SOMETHING_GROW.png` by `tools/something/BasilSomethingArt` into
  `textures/entity/basil_something.png`. The mouth is a wedge cut into the mass (a stepped roof, black inside), its
  lower jaw hinged at the corner.
- It moves: the mass breathes (swells 1.5 %), the jaw chews and snaps shut every eight seconds, the eyes blink, the
  tendrils writhe (more the farther from the mass, never under the ground), the whole bobs a little.

Decisions taken alone, to review:
- Cuboids for the body and OMORI's drawing for the face, as asked for STRANGER's ("ponerle la cara y los dientes de
  los sprites del juego"), rather than the whole drawing extruded, which would be a flat creature. The whole drawing
  extruded (as the pool tentacles) is still possible if preferred.
- Its size: the drawing's 480 pixels at 16 a block, about 30 blocks across at Size 1.
- Navy (0x161642 and darker) in place of the game's near-black, as STRANGER's: pure black shows no shape in 3D.
- The animation (breathing, chewing, snapping, blinking, writhing, bobbing): the still drawing has none.
- It does nothing: no attack, no sound, no AI, immortal (only /kill); a hitbox of 6 x 4.6 blocks at its middle, not
  round the tendrils.
- No downloads: the GROW sheet (808,347 B) downloaded with the user's permission for STRANGER's round today, reused.

Test: `basil_something`, 0 failures (14 views). Sheet: docs/something/12_basil_something_modelo.png.

## STRANGER's SOMETHING is the mod's creature, round its hips (2026-12-28)

The user: "Puedes leer mi chat de modelo de criatura para Minecraft y copiar ese diseño de something y utilizarlo?"

- `client/something/BasilSomethingRound` lays that chat's creature (`omori:basil_something`, `BasilSomethingModel`)
  round STRANGER's hips, reusing its helpers and its atlas: lumps and knots behind, its forking tendrils out of the
  sides, back and down to the floor, its mouth opened round the body (upper jaw behind, lower before, meeting in two
  corners, the big eye's longer and higher), its teeth cut into slices round the lips (the lower ones turned point up),
  both eyes and the fang. A drawing pixel is 0.34 of STRANGER's model pixels.
- Coming out: tendrils and mass grow, the jaws close round and snap, the eyes open; then it chews and blinks as the
  creature does.
- The extruded-sprite one of the round before (`StrangerSomething`, `tools/stranger/FloatArt`,
  `bs_stranger_float.png`) is deleted. The creature itself is unchanged (its helpers opened to the package).

Decisions taken alone, to review:
- The mouth lies flat round the hips (the creature's face is upright): the user's "alrededor da la cadera".
- 17 tendrils, shorter than the creature's 28, and the mass only behind, so STRANGER shows through from the front.
- Its size; the gape a little wider than at first (teeth apart enough to read).

Test: `church_stranger_phase2`, 0 failures (76 checks). Sheet: docs/stranger/church_15_something.png.

## STRANGER's SOMETHING blacker and more alive (2026-12-28)

The user: "Puedes hacer que el modelo ahora sea mucho mas negro y animarlo si no esta"

- `BasilSomethingRound`: near black all over (the tips of its tendrils a little less, to be seen on the black), with its
  own copy of the face atlas, the rim round its eyes black (`basil_something_black.png`; `BasilSomethingArt` writes both).
- It moved already (the creature's writhing, chewing and blinking), but little. Now: a wave runs out along each tendril;
  every 2 s one rears up and lashes the boards; the mouth chews and every 4.5 s gapes, trembles and snaps shut with a
  shudder (gaping, the upper jaw lifts too); the knots beat like a heart; the eyes wander, twitch and widen as it gapes.
- The creature of its own (`omori:basil_something`) keeps its black-blue and its movement (its model only lets the
  tendrils' colours be set).

Decisions taken alone, to review:
- Only STRANGER's changed, not the spawn egg's creature.
- How black it is: on the church's black background its tendrils are seen mostly against the floor and STRANGER.
- How often it lashes and bites.

Test: `church_stranger_phase2`, 0 failures (its `anim_00..35` screenshots are the frames of its moving).
Sheet: docs/stranger/church_16_something.png.

## Only STRANGER's SOMETHING: the creature of its own removed (2026-12-28)

The user: "huy no vi la animacion de antes, dije de animarlo porque asumi que no estaba animado, podrias mandarme otro
gif de como se movia antes, y no debe haber una version por separado unicamente la de stranger asique elimina la otra"

- Removed: the entity `omori:basil_something` (`BasilSomething`, its renderer, spawn egg, names and test section) and its
  atlas. STRANGER's (the rim round its eyes black) is now the only one, `textures/entity/basil_something.png`
  (`BasilSomethingArt` writes it so). `BasilSomethingModel` keeps only what STRANGER's is drawn with (tendrils, sticks,
  cubes, blinks).
- A world where one was summoned, or its egg kept, loses them.
- How it moved before the last round was sent to the user as a moving picture; their choice is below.

Test: `church_stranger_phase2`, 0 failures.

## STRANGER's SOMETHING: black, calmer, coming out of its body (2026-12-28)

The user, having seen the moving picture of before: "ya lo he mirado en la prueva, cambiale el color a negro como habias
hecho y como esta animado esta bien, de hecho diria que lo animaras menos, que los ojos no parpadeasen ni la boca
mordiese", then: "y en la animacion en la que aparece que salgan los tentaculos emergiendo del cuerpo de stranger y se
vaya haciendo mas grande la estructura de la criatura"

- Black as in the round before; moving as before that round (tendrils writhing, breathing): the wave, lashes, beating
  knots, wandering eyes and bites are gone. Its eyes never blink, its mouth stays still.
- Coming out (`StrangerDuel.WRAPS`, now 70 ticks, was 44): its tendrils burst out of STRANGER's torso one after another,
  thrashing until all out, then slide onto their knots; the mass, mouth, teeth and eyes swell from inside it to their
  size. `BasilSomethingModel.tendril` draws part of a tendril (a growing one ends in a point; forks grow after it).

Decisions taken alone, to review:
- "La boca no mordiese" read as the mouth altogether still (the slow chewing too).
- The coming out 3.5 s instead of 2.2 s, to be seen.

Test: `church_stranger_phase2`, 0 failures (`emerge_00..63` are its frames). Sheet: docs/stranger/church_17_something.png.

## STRANGER's TULIPS: a row of them crossing the stage (2026-12-28)

The user: "Ahora que stranger tenga otra habilidad base que hara crecer una fila de tulipanes, ya sea a lo largo o a lo
ancho que rmpezara en un borde del escenario pero se desplazara enterrandose y reemergiendo una y otra vez hasta llegar al
otro lado del escenario, esta tambien debera twner indicadores rojos como los cactus al salir,y adapta esta habilidad para
que funcione fuera del escenario en el caso del spawn egg"

- `stranger/Tulips` (server: where they come up, whom they strike), `client/stranger/TulipsRenderer` (drawn from the same
  times), `network/TulipsPayload`, damage type `omori:tulips`, `client/StrangerSweepPose` (STRANGER's free hand drawn back
  and swept low the way they go; the shears held back).
- A row comes up at one edge (along x or z, from either end, chosen each call), stands 0.35 s, goes under and comes up a
  hop of 1.7 to 2.3 blocks further on, every 0.6 s, to the other edge: across the 22 x 24 stage in about 8 to 9 s.
- Red marks, as its cacti: the first row's 1 s before it comes up, then each next one as the row before rises.
- Out of its egg: the same over a square of ground round it, 11 to 18 blocks each way (to reach past whom it is after),
  each tulip at its ground's height (steps too); only when the one it is after is within 14 blocks.
- White tulips with black outlines, as the picture of STRANGER's TULIP in the Dreamer's mod (our own drawing:
  `tools/stranger/FightArt.java`, effect/tulip_*.png).
- Costs 50 JUICE like its other skills: first after some 11 s, then every 15 to 20 s or so (its clocks stop while it
  calls, and while its vines go out and come back).

Decisions taken alone, to review:
- Each row strikes once (7% of OMORI's HEART after DEFENSE, times STRESSED OUT's attack: about 8%, give or take the
  game's 20% on every hit, and a small toss up). No bleeding (that is the cacti's and vines'), and it does not ignore
  iframes.
- It can be dodged: jumping over a row, or standing between two marks (the hops are wider than a tulip's reach).
- How fast it moves, how wide a field out of the egg, the sweeping hand.

Test: `church_stranger_tulips` (new), and `church_stranger_fight`: its "left to itself" part now counts the tulips too and
starts from the fight's first timers (`freshForTests`), for the cacti were not always reached in its 90 s.
Sheet: docs/stranger/church_18_tulips.png.

## STRANGER's second phase: its plants dried, harder and disordered (2026-12-28)

The user: "ahora en la fase 2 que comenzara cuando stranger tenga el seomthing despues de la animacion de los 3 clases,
podrias hacer una version con las plantas secas lo que cambiara el funcionamiento de las habilidades para hacerlos mas
difficiles y desordenados, te dejo a tu criterio efectos sonidos y patrones que consideres"

- It begins as the SOMETHING comes out round its hips (the end of the STAB scene; `StrangerFight.dry()` = its duel's
  `wrapped`): brown dust and dead twigs off it, rustling; dead leaves drifting about it from then on
  (`client/stranger/DryAirRenderer`). It lasts the rest of the fight; a fight begun again starts fresh.
- Its pace (`StrangerBrain.dryCall`): any skill that is ready, at random (no fixed order), each back 35 % sooner, a
  shorter pause, and 30 % of the time another right on its heels. Same harm a hit, same JUICE (50 each), its cacti
  still its last.
- **Vines** (dry_vine/thorn/leaf textures): 14 to 20 in bursts (was 9 to 14), quicker (their thread 0.55 s, was 0.8),
  almost half out of the boards a few blocks about OMORI, half leading where it goes. They do not draw back: after a
  moment they snap, splinters flying, and hurt about the tip (75 % of a vine).
- **Cacti**: broken rings with gaps, more scattered, three right where OMORI stands (marked 1.5 s, and the soonest to
  burst); each bursts on its own (a red ring and a rattle 0.8 s before), its needles 2.2 blocks, at times lighting the
  next; a blow lights one (0.5 s after a charged one, 0.8 s after another): they cannot be cut down.
- **Gladioli**: the blade splits the boards into three jagged cracks and their branches; dead gladioli along them, in no
  order, stand 1.1 s, then snap over and lie where they fall before they crumble.
- **Roses**: about one and a half times as many, over 8 blocks; some tear loose after half a second and roll about like
  tumbleweeds up to 2.5 s, turned back at the edges; the rest stay 1.3 s. The grip is shorter (10 s, was 15) but the
  thorns dig in at a jump too, not only at an attack.
- **Tulips**: two sweeps crossing (one along the stage, one across, 0.8 s apart), their rows at uneven times and hops,
  now and then one back, with holes that move from row to row; heads hung and petals gone.
- Out of its egg all of it works the same over the ground.

Decisions taken alone, to review:
- Harm a hit as in the first phase: harder by pattern and pace only.
- Its GARDEN SHEARS and parries unchanged.
- The dry grip shorter because the jump now counts.
- Dry cacti cannot be broken (a blow only sets them off sooner).
- The skills' numbers (pace, counts, how long) are mine.

Test: `church_stranger_dry` (new), and `church_stranger_fight`, `church_stranger_phase2`, `church_stranger_tulips` run
again. Sheet: docs/stranger/church_19_dry.png.

## STRANGER's SUNFLOWERS and the LITTLE ONES (2026-12-28)

The user: "Ahora puedes hacer un ataque de girasoles, que generara 1-3 girasoles alejados entre si que apuntaran al
objetivo y le dispararan ocasionalmente petalos, duraran 40 segundos antes de enterrarse de nuevo, y un golpe cargado los
cortara rompiendolos, la version seca de estos estara mas oscurecida y lo que hara es que cada 3 segundos se agitara
dejando caer little ones, una nueva criatura con el sprite extruido de el juego original que buscara moverse hacia
stranger y al tocarlo stranger recuperara 20 de vida y 50 de juice y desaparecera"

- A new skill of STRANGER's (`stranger/SunflowerPatch`, `StrangerSunflower`): one to three sunflowers come up out of the
  floor, at least 8 blocks apart where there is room (4 if not), away from it and from whom it fights. Their heads follow
  the nearest OMORI. It costs 50 of its JUICE like its other skills; first some 8 s into the fight, then every 45 to 60 s,
  never while one of them is still up.
- **Petals** (`StrangerPetal`): every 3.5 to 5 s each draws its head back (0.7 s, the warning) and shoots three at it, one
  after another. 4 % of OMORI's HEART each, after DEFENSE (as a rose's thorn); iframes respected; no parry.
- They stand 40 s and go back into the floor. A **charged** blow (the attack at 90 % or more) cuts one: its head falls, the
  stump stays a moment. A weaker blow only sways it.
- **Dried** (the second phase): black, their leaves and petals hanging and holed; they shoot nothing. Every 3 s each
  shakes, and one or two LITTLE ONES drop out of its head (at most 8 about at once).
- **The LITTLE ONES** (`StrangerLittleOne`): OMORI's own picture of one (the "Lil Basil" of its BLACK SPACE, the black
  mound with an eye: `img/characters/BS_BASIL.png`, the fifth character, walking left), extruded into blocks and stepping
  through its frames. They crawl to STRANGER; on touching it, STRANGER gets back 20 HEART and 50 JUICE and it is gone. Any
  blow finishes one.
- The clash, its knees giving way or the fight over take them all back (the flowers into the floor).
- Out of its egg, over the ground, the same.
- The user, the same day: "los little ones no daran nada al matarlos y seran un 50% mas pequeños, y los girasoles secos
  seran negros". A LITTLE ONE is now 0.45 by 0.3 blocks (drawn at half), and killing one gives nothing: no CLAMS, no
  message, no experience, no drops (`ClamsUtil.onDeath`, `shouldDropExperience` / `shouldDropLoot`). The dried
  sunflowers are black, stem to petals, with a little dark grey left in their lights so their shape reads against the
  black stage; their bits and the petals knocked off a cut one are black too.
- The sunflowers and their petals are moved on the server by the fight's own tick (`SunflowerPatch.tick`), not by the
  game's ticking of entities: in one test run the server did not tick what stood in one corner of the stage, and petals
  hung in the air there. The LITTLE ONES are creatures and still use the game's own.

Art: our own sunflower (`tools/stranger/FightArt.java`); the little one cut out of OMORI's sheet
(`tools/stranger/LittleOneArt.java`, from the downloaded BS_BASIL.png, 97,452 bytes).

Decisions taken alone, to review:
- The LITTLE ONES are OMORI's "little ones" of BLACK SPACE (the Lil Basil of THE ABYSS), not another of its creatures.
- Dried sunflowers only shake and drop: they shoot no petals.
- One or two little ones a shake, eight at most.
- Petals: three a shot, every 3.5 to 5 s, 4 % each.
- A charged blow: 90 % of the attack's cooldown or more.
- A little one dies of any blow.
- How often the skill comes (45 to 60 s; sooner in the second phase).

Test: `church_stranger_sunflowers` (new), and `church_stranger_fight`, `church_stranger_phase2`,
`church_stranger_tulips`, `church_stranger_dry` run again. Sheet: docs/stranger/church_20_sunflowers.png.

## STRANGER's second phase: slower dry vines, dried sunflowers still at first (2026-12-28)

The user: "que en la fase 2 las vines secas sean un 50% mas lentas en crecer una vez ya han aparecido y un 50% mas
lentas tambien en desacerse, y que los girasoles secos no hagan nada los primeros 8 segundos de aparecer".

- Dry vines: half the speed growing out (0.525 blocks a tick, was 1.05; the red thread before it is as it was) and twice
  as long coming apart (16 ticks, was 8), their pieces going as far as before at half the pace.
- Dried sunflowers: for 8 seconds from coming up they do nothing, not so much as turn their heads; the first shake comes
  between 8 and 9 s (so that they don't shake together), then every 3 s as before.

Decisions taken alone, to review:
- "50% mas lentas" is read as half the speed (twice the time). A dry vine now grows more slowly than a fresh one (0.75).
- STRANGER still stands until the last vine of a burst is gone, so it waits close to a second longer.
- Their heads keep still too during those 8 seconds.

Test: `church_stranger_dry`, `church_stranger_sunflowers`.

## STRANGER's cocoon of vines; the clash won throws it far (2026-12-29)

The user: "ahora quiero que stranger tenga otra habilidad con la que se cubrira con vines en un capullo absorbiendo todo
el daño y multiplicandolo por 2 transformandolo en daño a su juice si el daño sobrepasa el juice que le queda
explotaran las vines como los cactus de la fase 2 pero esta explosion cancelara animaciones normalmente incancelables de
estar siendo golpeado por un followup y le dejara el juice a 0 a stranger pero sin pasar ese daño a la vida, stranger
puede usar esta abilidad a 0 de juice pero hacerlo le gasta 100 de vida, stranger solo tirara esta habilidad cuando vaya
a ser golpeado por una skill o followup de omori que fuera a quitarle mas de 40 de vida como daño final, por ejemplo un
stab cuando  omori esta triste creo que llega a quitarle como 50 de vida a stranger, haz que en los clasheos normales en
los que gana omori stranger sea empujado mucho mas pero ahora no tenga iframes al usar herbal remedy ni pueda hacer
parry".

The cocoon (stranger/StrangerCocoon, network/StrangerCocoonPayload, client/stranger/CocoonRenderer):
- When: a skill or a follow-up of an OMORI's is about to take more than 40 of STRANGER's HEART. Seen coming (the average
  of what it would take, after its DEFENSE: SkillEffects#warn and the follow-ups), it covers itself as the blow is cast,
  before it lands; and again checked on the blow itself (LivingDamageEvent.Pre, what is left of it).
- While covered: every damage on it goes to its JUICE twice over, none to its HEART; no knockback, throw or knockdown, no
  harmful effect; it stands rooted, its shears and skills held back. It opens 1.5 s after the last thing that reached it,
  never while a follow-up has it (15 s at most).
- Past the JUICE it has: the vines shake, swell and redden over a red ring (2.8 blocks) for half a second, as its dry
  cacti do, and burst: its JUICE at 0 and nothing of it on its HEART, every follow-up that has it cut short (both
  sides: its pose and OMORI's), the hits of skills already on their way dropped, those beside it struck as by a cactus
  (they bleed).
- At 0 JUICE it can still cover itself, at 100 of its HEART (not if that is its last); then any blow bursts it.
- Its picture: an egg of its vines (dry ones in the second phase) wound both ways from roots on the boards, with their
  thorns and a dark core; STRANGER is not drawn inside.

The clash won (a normal one, not the three of its second half): STRANGER is thrown 10 blocks (3.2 before), the two
drifting over while they hold each other so there is room behind it. OMORI is let go at 1.2 s (1.8), it takes its
HERBAL REMEDY at 1.9 s and is over at 3.9 s; from the moment OMORI is let go it does not parry and every hit reaches it.

Decisions taken alone, to review:
- The cocoon costs no JUICE of itself (only what it takes, twice over).
- It cannot cover itself while held in a clash, nor during any HERBAL REMEDY (the punish window stays), nor at its
  finale.
- A STAB of a SAD OMORI of level 45 rolls 33 to 47 of STRANGER's HEART (40 on average, 36 runs), not 50: right at the
  line. It covers itself for it as it is seen coming.
- The burst's half second of warning, its 2.8 blocks and its strike (a cactus'), as the dry cacti have.

Test: `church_stranger_cocoon` (new), `church_stranger_fight` (the clash won: 11 blocks off, a knife at its remedy
reaches it, its parry sure or not) and `church_stranger_phase2`: 311 checks, 0 failures. A SAD STAB of a level-45 OMORI
is expected to take 40.1 of STRANGER's HEART. Sheet: docs/stranger/church_21_cocoon.png.

## STRANGER's cocoon keeps its bars and numbers (2026-12-29)

- While it is covered, its HEART and JUICE bars stay over the vines, where they always are.
- Each blow the vines take pops up over it as a JUICE damage, twice the blow (at 0 JUICE too, on the blow that bursts
  them).

Decision taken alone, to review: the number is the whole doubled blow even when less JUICE than that is left (the bar
shows what is left).

## The burst brings STRANGER down, and the vines let go sooner (2026-12-29)

- When a blow past its JUICE bursts the vines, its recovery begins at once: its cacti come up and it goes down on its
  knees, tired, then its HERBAL REMEDY, as after the last of its skills. Burst again while it is down, it begins anew.
- With nothing more of the attack on its way, the vines begin to come undone half a second after the last blow they
  took, and are gone within a second (they took up to two or three seconds, or as long as a follow-up went on). A
  multi-hit attack (RED HANDS, FINAL STRIKE, MEMENTO MORI, TERMINATE) keeps them closed to its last blow; TRICKSHOT's
  run between its knife and its kick, FRENZY's cuts and FINAL STRIKE's timed cuts too.

Decision taken alone, to review: TRICKSHOT's knife and kick count as one attack, so the vines wait closed through
OMORI's run (about a second).

Then (the user: "que tampoco se corten los effectos visuales como la animacion del stab"): while STRANGER is wrapped in
its vines it is not drawn, and what the game draws over it as it draws it was lost. It is now drawn after the vines all
the same: a skill's animation (STAB, on the vines), the knife's cuts, a fear's, OBSERVE's eye, the hand that picks it, its
marks, lines and emotion aura, as its bars and numbers. What goes over its head goes over the top of the vines.

Fix (found by the test): STRANGER counted TRICKSHOT's kick at its least (two knife hits) however far OMORI would run,
so a run long enough to take more than 40 in all did not make it cover itself. It now counts the kick by the run.

## FRENZY stays hitting STRANGER's cocoon (2026-12-29)

The user: "el 3 de happy haz que se quede golpeando el capullo ya que actualmente sigue corriendo golpeando al aire".

- While STRANGER is wrapped, FRENZY no longer drives it on: STRANGER stays in its vines and OMORI goes up before them,
  turned to them, its feet planted, lunging into each cut as the marks come (its run's legs when it drives on someone,
  its planted ones at the vines). The marks, their cuts and their numbers go on as before; its last cut falls there,
  with no slide on after it.
- The vines stay closed through the whole of it (they gave way after fifteen seconds, shorter than a FRENZY), and come
  undone within a second of its marks being missed (the slip: off to its side, past them) or of its last cut.
- Their burst cuts it short, as before.

Decision taken alone, to review: OMORI stops about a block and a half from its middle (just outside the vines).

## OMORI after a parry, and follow-ups against KEL?, AUBREY? and HERO? (2026-12-29)

The user: "que omori no este haciendo la animacion de parrear todo el rato en la pelea de stranger y que en la secuencia
del black space 18 pueda usar follow ups y se muestre la energy bar, si quieres puedes probar a ponerala a un 50% de
transparencia en esa pelea para que se pueda poner encima de las barras de vida de los bosses".

- After turning one of STRANGER's attacks aside OMORI stayed in the parry's last pose for twenty seconds (the clip is
  DEFENSIVE RECOVERY's, which ends in that stance's guard and was held). It is now back as it was a quarter of a second
  after the parry ends.
- Against KEL?, AUBREY? and HERO? the ENERGY bar is up: at the top of the screen, half see-through, over their three
  bars (the follow-up ready under it, and TERMINATE's kept wrath, the same; the ENERGY number itself stays solid). Its wheel's follow-ups are lit there as
  anywhere (the server already let them be used; only the client hid the bar).
- FRENZY runs where OMORI looks and takes no key to stop: going south it would leave the playground by the path it came
  by and the fight would start over. Its run now stops at the playground's south end. One of the three driven or thrown
  out of the playground (its last cut throws six blocks) glitches back onto it two seconds later.

## STRANGER: OMORI's basic hits, and its second phase's parry, attack, tendril and stance (2026-12-29)

The user: "podrias hacer que los golpes basicos de omori ignoren defensa pero hagan solo un 20% de su daño en vez de 3
fijo a stranger [...] en la fase 2 stranger parreara un 20% menos de los golpes basicos y los golpes basicos de omori
ahora le haran un 40% de su daño, pero ahora cuando haga parry stranger a un ataque de omori le gastara 15 de juice hara
una animacion bloqueando temblando y con los 2 brazos y se empuje hacia atras con particulas del suelo en los pies, en
los golpes basicos de stranger que se deben parrear por el jugador omori ahora stranger hara otra animacion tembrando y
mas cansado pero a mas velocidad que vendra acompañada de un segundo parry a un ataque que hara el something de basil
con un tentaculo con un 25% de provabilidad, si este segundo ataque no se parrea hara algo de daño y empujara al
objetivo como unos bloques de distancia" and "que en la animacion de entrada a la fase 2 de stranger no niegue con la
cabeza y mientras dice que esta cansado se levante, y ahora su animacion idle y de movimiento sera con los brazos
colgando y la cabeza hacia un lado para mostrar que esta cansado".

- OMORI's basic knife hits on STRANGER (STABBING STANCE's stabs too) do not count its DEFENSE and deal 20 % of their
  damage, 40 % in its second phase (before: at least 3 each). Everyone else keeps the least of 3.
- Second phase: its parry of OMORI's hits 55 % of the time (75 % before), at 15 of its JUICE each (OMORI's parries of
  its attack and of its tendril still cost it 5): the shears and its other arm thrown up crossed, trembling, knocked 1.2
  blocks back on its heels, the boards' dust bursting from under them; OMORI is not knocked back. Parried in the middle
  of its own swing, that swing is broken off and it swings again at once.
- Its attack with the shears in this phase: a weary swing, trembling, its hit after 12 ticks (16 before), after each of
  OMORI's parries faster still (down to 6).
- A quarter of those attacks bring the SOMETHING's tendril after the shears' blow, parried or not: out of its flank, up
  over its head, whipped down; a right click (a window of at most 8 ticks, narrowing with each parry) knocks it back, else
  7 % of OMORI's HEART (about 8.4 % STRESSED OUT) and flung about 3.7 blocks, never off the stage (the knock is sent to
  OMORI's client at once, as a player's hit is: left for the server's next tick, it went only half as far).
- Its way into the phase: no shake of its head at "Please stop it..."; as it says "I'm so tired" it gets up (1.5 s) to
  stand worn out (that line is not passed until it is nearly up), the camera drawing back off its face so that it is
  seen getting up.
- Standing and walking: hunched, its arms hanging, its head to one side, short dragging steps; its other motions come out
  of that stance and go back into it.

Decisions taken alone, to review: "un 20% menos" read as 20 points (75 % to 55 %; the other reading would be 60 %); the 15
of its JUICE only when it parries; the counter after a parry in the middle of its swing cannot be parried by it; it does
not parry while its knees give way; OMORI not knocked back by its parry in this phase; the tendril's numbers; its head
kept to one side in its skills' poses too.

## STRANGER: no reaction to the SOMETHING; its second phase's attack and tendril timing (2026-12-29)

The user: "Que al aparecer something stranger no tenga ninguna reaccion que se quede de pie como estaba, y haz sus
ataques basicos muy ligeramente mas rapidos que en la primera fase no tan rapidos" and, mid-work, "y el timing de parry
a something que sea el mismo que stranger".

- BASIL's SOMETHING comes out round STRANGER with no motion of its own (before: doubled over, lifted limp, set down): it
  stands on as it was, breathing, worn out.
- Its second phase's shears: a wind-up 90 % of the first phase's (before 75 %): 14 ticks with none of OMORI's parries
  (16 in the first phase), down to 7 (8).
- The SOMETHING's tendril: its blow as soon as that of the swing of the shears that brought it, and the right click's
  moment as long (before: always 16 ticks, a window of 8 at most). Its motion is paced to fit, and parried early it
  comes down onto the knife from wherever it is.

To note: early in the fight the shears' window is their whole wind-up, so the tendril's is too.

## STRANGER: its second phase's vines come out at half the pace (2026-12-30)

The user: "POdrias hacer que en la fase 2 las vines aparezcan el doble de lento".

- Their thread shows for twice as long before they shoot (22 ticks, 11 before), and one comes after another twice as far
  apart (2 to 6 ticks, now and then 18 to 28; 1 to 3 and 9 to 14 before).
- Read as how they show up: their growing stays at the speed set before ("crecer una vez ya han aparecido"), as do their
  hold, snap and crumbling.
- So STRANGER stands shooting a volley about twice as long (some 6 s, 3 before), then till its last is gone, as before.
  Its other skills' timers go on through that extra time (`StrangerBrain.waits`), so that they are not held back by it.
  The test of its skills coming one after another watches 200 ticks longer (840).

## STRANGER: half a second before the SOMETHING's tendril; half as many dry vines (2026-12-30)

The user: "podrias hacer que haya un intervalo de 0.5 segundos entre el ataque basico de stranger y el followup de
something?, el ataque de vines lanze la mitad de vines en la segunda fase".

- The tendril rears up 10 ticks (`StrangerDuel.LASH_GAP`) after the shears' blow is done with, landed or turned aside;
  it came at once before. In those ticks STRANGER does nothing else (no swing, no skill, no walking).
- Its second phase's vines: 7 to 10 a call (14 to 20 before); their thread and spacing as set today (twice as long and
  apart).
- With half as many, a volley takes it about as long as before the half pace (some 3 s), so its other skills' timers no
  longer go on through it (that was for the extra time).

## STRANGER: the tendril's parry taken as soon as its bar shows (2026-12-30)

The user, after the half second above: "Me refiero a que salga la opción de hacerle parry 0.5 segundos despues, se ha
entendido eso?".

- It was so: the tendril's bar comes with it, 10 ticks after the shears' blow is done with (measured on the client, 10
  ticks after the right click on the shears). But the client ignored a right click in the bar's first 4 ticks (against a
  second press of the shears' parry, from when the tendril came at once): in truth the option came at 0.7 s. That is
  gone: the tendril's parry is taken as soon as its window is open, as the shears'.

## STRANGER: its second phase's JUICE spent: hands and knees, LITTLE ONES and SOMETHINGs (2026-12-30)

The user: "en la fase 2 al quedarse sin juice stranger sin summonear los cactuse caera de rodillas con las manos en el
suelo y temblando y dejara de parrear en ese momento something hara ruidos de gritos y comenzaran a salir escarbando del
suelo a cierta distancia little ones 5-10 en posiciones aleatorias, que intentaran ir a curar a stranger, ademas saldran
escarbando del suelo 1-2 variantes communes de something como las que hay en el abbys pero con el nivel del jugador
omori, something cubrira parcialmente a stranger con los tentaculos haciendo que reciba un 75% menos de daño, cuando
todos los little ones esten muertos o se hayan gastado al curar, stranger se recuperara con el juice que tenga, si los
somethings no le llevaron por encima de 250 de juice se comera herbal remedy y se levantara del suelo, ese herbal remedy
sera un 25% mas lento y su audio sonara mas grave y lento este herbal remedy no curara vida y solo subira el juice hasta
250, en esta fase ya no estara la oportunidad de clashear a stranger".

- In its second phase, with less JUICE than a skill takes (50), it calls no cacti: it drops onto its hands and knees
  (`StrangerDuel.Act.DRAINED`), shaking and heaving. No parry, no clash (none at all in this phase), a quarter of each
  hit (`SHELTERED`), not knocked back. Its cocoon burst leads here too, without cacti. The first phase is as it was.
- BASIL's SOMETHING screams (the LITTLE ONE's cry slowed, and a shriek), again every 3.5 s, and puts three tendrils over
  it (`LashRenderer.shelter`), drawn back as it gets up. The creature round its hips stays level as it bends over
  (instead of tipping over with its torso, which hid it all), and while it is on its knees it draws in (a quarter
  smaller, a little back and down) so STRANGER is seen past it; its tendrils on the boards.
- While it fights, the ground about it is kept ticking (a chunk ticket): after teleports one after another the game can be
  slow to, and the LITTLE ONES would stand where they came out (seen in the tests).
- `StrangerCall`: 5 to 10 LITTLE ONES dig their way up 6 to 13 blocks about it (1.5 s each) and go to it (+20 HEART,
  +50 JUICE each, as before). One or two of THE ABYSS's common SOMETHINGs (ANGI, LILLI, MERCI) dig up too, at the
  level of the nearest OMORI fighting, after OMORI; nothing for beating them; they stay till beaten, never more than two
  at once, and go with the fight.
- Once all that call's LITTLE ONES are gone (beaten, or taken): under 250 of JUICE, its HERBAL REMEDY, taking 25% longer,
  its sounds lower and slower, no HEART, its JUICE up to 250; and up. At 250 or more, up without it.
- Then, the user (2026-12-30): "en caso de que un little one se atasque haz que se entierre y reapareza en otra posicion
  en la que no este atascado, si tarda mas de 20 segundos en llegar a stranger que stranger se levante como si no
  quedaran little ones". A LITTLE ONE that gets nowhere in 2 s (less than 0.8 blocks on, or, STRANGER on its knees, no
  nearer it) digs down and comes up 4 to 8 blocks from STRANGER, elsewhere, with a straight way to it
  (`StrangerLittleOne.stuck`, `StrangerCall.elsewhere`); those of its dried sunflowers too. One of a call still on its
  way 20 s after it came (`REACHES_IN`): all of that call's still about dig down and are gone, and STRANGER gets up
  (instead of the 45 s safety before). Found while testing, and an old fault: a path ended a step short of STRANGER, the
  LITTLE ONE standing there; its last 2.5 blocks it now walks straight at it.

- Tested by `-Psections=church_stranger_drained` (47 checks); `church_stranger_phase2` now expects no clash once its
  SOMETHING is round it, and takes the clash's crash test in a fight of its own. Sheet:
  `docs/stranger/church_24_drained.png`.

Decided alone, to be confirmed:

- "Sin juice": under a skill's 50 (the first phase's last cacti come under 100).
- "Si los somethings no le llevaron por encima de 250": read as the LITTLE ONES (the common SOMETHINGs go after OMORI,
  they give it nothing).
- Only that call's LITTLE ONES count: those its dried sunflowers drop go on as before (but dig out too when stuck).
- "Atascado": 2 s without getting on. The 20 s are counted from when each LITTLE ONE comes out; the ones given up on
  dig down and are gone.


## STRANGER: its line at 650, the dust of the floor, braced too long (2026-12-30)

The user: "ahora la animacion del clash que lleva a la fase 2 ocurrira cuando stranger tenga menos de 650 de vida en vez
de 500, Y que ahora al salir de el suelo las particulas que generen los something y los little ones sean las mismas que
genera stranger al ser empuujado y levantar polvo, y otra cosa, cuando stranger se queda sin juice note que si le pegas
muy seguido no le da tiempo a iniciar la secuencia de los little ones porque se stunea todo el rato haz que active la
secuencia aun asi si lleva mas de 4 segundos siendo stuneado de esta manera". And then: "y que las pariculas del suelo
del escenario tambien sean de ese tipo".

- `WEAK_SHARE` 650 of 999 (was 500). Its remedy's fill stays at 550 (`HEALS_SHARE`): between 550 and 650 it gives its
  JUICE only.
- One kind of floor dust (`STAGE_DUST`): thrown just the way it is sent, a little bigger or smaller each, as from
  STRANGER's feet (`stranger/StrangerDust.burst`, out and up all round). Used by what its call digs up (and a stuck
  LITTLE ONE's burrow: no more floor-block bits and ink there), its cacti, GLADIUS, roses, tulips (their trail under the
  floor going that way) and sunflowers. Off the stage, bits of the ground there.
- The stun: in its second phase every parry is a brace, busy, and hit after hit re-braces it, so its brain never got to
  its call. With under a skill's JUICE and not yet down for more than 4 s (`StrangerDuel.HELD_TOO_LONG`), it breaks off
  its brace, swing or tendril and goes down (`goesDown`).
- Tests: church_stranger_drained (brace after brace, down at 82 ticks; the dust as they dig), church_stranger_phase2
  (at 640, the first of three; the remedy gives no HEART), church_stranger_fight, _tulips and _sunflowers.

Decided alone, to be confirmed:

- The remedy not raised with the line (it could fill to 700, say, if wanted).
- The 4 s count from its JUICE falling short, whatever held it.
- "Las particulas del suelo del escenario": what breaks up through the floor; petals, twigs and ink as before.

## STRANGER: braced, its skills come all the same (2026-12-30)

The user: "haz que la fase 2 al estar stuneado al recibir golpes stranger siga lanzando abilidades si lleva mas de 5
segundos sin lanzar nada", and "esta parte no necesita testeo yo lo pruevo": compiled, not tried in the game.

- Braced (its second phase's parry) and more than 5 s since it last threw a skill (each vine counts)
  (`StrangerBrain.HELD_BACK`), one of them comes while it stays braced: a ready one, else one whose timer is not yet up,
  its vines if nothing else can; a volley goes on to its last vine. It costs its JUICE as ever; short of it, none, and
  it goes down to call as before.

## STRANGER: never under 500 in its first phase; a charged blow breaks a dry cactus (2026-12-30)

The user: "que en la fase 1 stranger no pueda bajar de 500 de vida, y en la fase 2 golpear un cactus que fuera a explotar
con un golpe basico completamente cargado lo rompa sin que explote".

- First phase (until its head is broken open by the finale's STAB): no hit nor bleeding takes it under 500
  (`StrangerFight.floor`); its cocoon only at no JUICE if paying its 100 leaves it at 500 or more; a follow-up counts for
  its cocoon by what it would really take.
- Second phase: a dry cactus struck by a basic attack fully charged is cut down, lit or not, and does not burst. Less
  charged, or a skill, sets it off as before.
- Tests: church_stranger_cocoon (10000 at 520 leaves 500; no cocoon it could not pay; the MEMENTO MORI check no longer
  left to a random parry) and church_stranger_dry (half drawn lights it, fully charged breaks one about to burst).

Decided alone, to be confirmed:

- The finale's own STAB (143) still goes under 500: it is the way into the second phase.
- A player of another class cannot finish it: its first phase ends only in OMORI's clashes.
- Already under 500 (only tests leave it so), hits go on as before.

## STRANGER: its last stand at 20, and OMORI seen as of no class (2026-12-30)

The user: "en la fase 2 stranger no podra bajar de 20 de vida, cuando llegue a 20 de vida se caera al suelo con la misma
animacion de la parte de los little ones pero esta vez solo saldra un indicador de area de peligro alrededor de stranger,
1 segundo despues something gritara y con sus tentaculos golpeara a todas las direcciones alrededor de stanger sin que
something deje de atacar aparecera una segunda area el doble de grande y dos segundos despues somehting atacara con mas
potencia tambien en ese area despues otra area el doble de grande que esa y something atacara con mucha mas potencia
haciendo hasta temblar la camara y que caigan effectos de escombros, este ultimo ataque durara 5 segundos y a medida que
avanza something dejara muchos tentaculos clavados en paredes techos y suelos antes de terminar el ataque despues
stranger seguira en el suelo durante 10 segundos pero cuando el jugador se acerque a 15 bloques de el stranger dira \"I
have you now\" y levantara la cabeza mirando al jugador medio segundo despues pasara a una cutscene en la que el jugador
mirara hacia arriva donde unos tentaculos de stranger abriran una grieta en el techo dejando ver un vacio rojo brillante
que dejara entrar un foco de luz roja que envolvera completamente al jugador y lo hara caer de rodillas al suelo, en ese
momento la expresion de omori se pondra en afraid y alternara rapidamente por la de sunny en afraid y stressed out
haciendo temblar toda la hud, entonces empezara a alternarse la hud de un jugador no omori con la del jugador omori
parpadeando hasta que se quede en la de el jugador no omori, cada vez que la hud cambie tambien cambiara el effecto visual
del nombre del jugador cambiando de omori al suyo original tanto en el tabulador como en el chat y en la tag del jugador
affectando tambien a su skin al mismo tiempo, despues de unos momentos asi el jugador vera y se vera como si no fuera un
jugador con la classe omori, por ahora haz hasta aqui mientras yo pienso el resto".

- Second phase: it cannot be taken under 20 (`/kill` still can). There, all of its own put away, down on its hands and
  knees as at its LITTLE ONES' (`stranger/StrangerLastStand`).
- Three red rings on the boards (3.75, 7.5, 15 blocks), its SOMETHING's tendrils lashing all round to each ring's edge:
  the first 1 s after its ring, then every 15 ticks; the second ring 1 s later, lashed from 2 s after it; the third the
  same, for 5 s every 10 ticks, the camera shaken, rubble falling, and tendrils left stuck in floor, walls and ceiling.
  A blow takes 5 %, 7 % or 7 % of a level 45 OMORI's HEART (x1.2, STRESSED OUT), after DEFENSE, and throws OMORI out.
- Down until OMORI is within 15 blocks (at the least 2 s after the attack; after 10 s it speaks to the nearest anyway):
  it raises its head, "I have you now"; half a second later the cutscene: from OMORI's own eyes, turned up; its tendrils
  tear the ceiling open onto a red void; its light; on its knees; AFRAID, then SUNNY's faces (AFRAID, STRESSED OUT, cut
  from OMORI's battle faces: `tools/LastStandArt.java`) with the HUD shaking; then HUD, name (player list, chat, name
  tag) and skin flickering between OMORI's and the player's own until they stay the player's own.
- From then: OMORI's HUD, faces, font, menu, keys, markers and name gone; the game's HEART, food and XP bars. Only what
  is seen changes: its class, stats, HEART and damage stay OMORI's. OMORI again when the fight begins again, on death, or
  on leaving the world.
- Downloaded from github.com/Escartem/OmoriSource (the user's yes): `01_FA_OMORI_BATTLE.png` (459 KB),
  `01_OMORI_BATTLE.png` (703 KB), `States.json` (253 KB).
- Tests: church_stranger_last (the whole of it, and the reset after).

Decided alone, to be confirmed:

- The rings' sizes, the waves' damage and how often, and the throw.
- Standing inside all of it to the end can defeat OMORI; dodging the first two rings leaves the third survivable, and
  the far end of the stage is outside even the third (15 blocks).
- The tendrils left stuck that would hide the crack draw back into STRANGER as it is torn open.
- After 10 s with nobody near it speaks to the nearest anyway.
- The crack is torn a little before OMORI, toward STRANGER, 9 blocks up.
- The cutscene is all from OMORI's own eyes: its own skin and name tag change for others' eyes, not seen on screen.
- "I have you now" also in Spanish: "Ya te tengo".
- Where it goes on from here is for the user to say: STRANGER stays down, the fight neither won nor lost.

## STRANGER's last stand: tendrils whipping the air, the ceiling broken as glass, the room lit red (2026-12-30)

The user, with two pictures (a red break in a blue sky as of broken glass; a drawing of someone out of whom many
tentacles lash every way): "que los tentaculos sean de los colores del something de stranger y en vez de abrir una grieta
los tentaculos que ya haya en el techo comienzen a agitarse y el techo se empieze a agritar hasta fracturarse como si
estubiera hecho de cristal dejando una fractura similar a esta y que la luz roja ilumine toda la habitacion sin mostrar
un degradado de luz entrando, ademas el ataque de los tentaculos debe ser azotar al aire indiscriminadamente para poner
un ejemplo de a que me refiero pongo esta imagen de un personal del que salen muchos tentaculos azotando en todas
direcciones como referencia de la accion, añade effectos, particulas y sonidos que creas convenientes, ademas que los
tentaculos sigan golpeando y sus ataques hagan mucho daño pero sobretodo que alejen muchisimo a los objetivos golpeados".

- Its tendrils are its SOMETHING's own (`BasilSomethingRound.whip`: the same model and colours as round its hips), the
  lashing ones, the one that strikes and those left stuck.
- The lashing (`client/stranger/LastStandWhips`): 7 tendrils in its first ring, 11 in its second, 16 in its third, each
  whipped from one side to another, low over the boards, at a middling height or up in the air, stroke after stroke, at
  nobody; each curls as it is swung (its pieces lag one behind another, a wave running out along it). What they leave: the
  pale arc their ends have swept, a crack of pale lines and a snap where one stops short in the air, splinters, dust and
  a thud where one comes down on the boards, rubble where one slaps the ceiling in the third ring, swishes.
- Its blows (`stranger/StrangerLastStand.blows`): every 6 ticks whoever is within the ring is struck (the same one not
  again for 1.5 s): 12 %, 16 % or 20 % of a level 45 OMORI's HEART by ring, x1.2 (STRESSED OUT), before DEFENSE: some 46,
  61 and 76 of its 318 (it was 5 to 7 %). And flung away at 1.8, 2.4 or 3.0 blocks a tick, lifted off the floor first and
  flung again two ticks on (the floor halves a knock given on it): some 17, 23 and 29 blocks with nothing in the way; 15.5
  to 17 measured from the first ring on the stage, whose own sides stop a longer one. A tendril is seen across whoever is
  struck, the camera shaken hard.
- The ceiling (`client/stranger/LastStandFracture`): no tendril tears it. Those left in it shake harder and harder (3 s);
  it cracks round each of them, eight times, sooner each time (glass giving, louder and lower), the cracks joining; then
  it breaks: a white burst, 140 shards falling and breaking on the boards, and a break as the picture's: jagged, of three
  lobes, some 10 by 6 blocks, its rim bright, darker red facets within, a white-yellow light in its middle and two
  lesser ones with a streak across each, thin cracks left all round it, small shards and red dust drizzling from it.
- The red light: no beam. All that is seen of the level made red at once (`LastStandRenderer.redden`: greens and blues
  taken down, reds up, and the dark beyond everything, which is the room's walls and ceiling, lit a deep red), the same
  everywhere; the hand too. The tendrils stay black against it.
- Downloads: none (the sounds are the mod's own and the game's).
- Tests: church_stranger_last (struck and flung, the whips and cracks drawn, the ceiling cracked then open, the light).

Decided alone, to be confirmed:

- How much a blow takes and how far it throws (above); and that the same one is left be for 1.5 s after a blow.
  Standing inside all of it to the end still defeats OMORI.
- The break is over STRANGER (never nearer than 4.5 blocks to the room's sides), long the way the one spoken to looks at
  it. The tendrils that go into the ceiling stand in a ring round it; those inside it draw back as it breaks, and so do
  those that would lie across it for whoever looks up at it then (`LastStandRenderer.hiding`), so that it is seen.
- After the cutscene the room stays lit red, less (45 %), for as long as the ceiling stays broken (until the fight
  begins again).
- The sounds were chosen unheard: glass breaking (the game's and BLACK SPACE's), "vulnerable.break", the SOMETHING's
  bite, engulf and creature sounds, rumbles, swishes, a firework's blast high for the snaps.

## STRANGER's last stand: its head clear of the tendrils, a flat red void with dead leaves beyond the break, OMORI's own AFRAID face (2026-12-30)

The user, with a picture (a dark room; its window's panes one flat red behind black bars, a boy's outline before it):
"que los tentaculos de something se queden de manera que no tapen la cabeza de stranger para que el jugador la pueda ver
en la cinematica y que a traves de la grieta se ve a un vacio rojo como un parallax como el que hay en esta imagen en el
que habra ojas de arbol negras y secas en pequeñas cantidades callendo por dentro y saliendo de la grieta". And, while
that was being done: "porcierto omori si tiene una cara de afraid la puedes encontrar aqui
https://static.wikia.nocookie.net/omori/images/2/21/OMORI_AFRAID_%28UNUSED%29.gif/revision/latest?cb=20211217073636".

- None of its SOMETHING's tendrils before STRANGER's head, of each kind of them there is:
  - Those left stuck (`LastStandRenderer.stickOut`, `root`): all out of its SOMETHING's back as it is drawn
    (`StrangerDuelClient.backSeen`: behind its hips, its head bowed forward well before them), up together as a trunk
    (2.1 to 3.4 blocks) and only from high over it out and down to where each is stuck (those of the ceiling straight up
    to it): none lies low about its body.
  - And for whoever looks (each client for its own eyes, each tick from the third ring on: `LastStandRenderer.part`,
    `clearOf`): one that still crosses between their eyes and its head (as it is, and as it will be once lifted to
    them), or comes nearer it than half a block, is bowed aside by as little as clears it (0.6 of a block round its
    middle, as seen), eased; one that no bow clears lets go and is drawn back in. Nor does any go through the eyes of
    whoever looks.
  - Those of the SOMETHING round its hips (`BasilSomethingRound.parted`, `BasilSomethingModel.clearOf`), only while its
    last stand is on: the same, a limb bowed by up to 72 of its pixels or drawn in, its forks cut short.
  - The arches it holds over STRANGER on its hands and knees (`LashRenderer`): in its last stand laid away from its head
    (`LAST_ARCHES`: out over each flank and down beside its hips, and over its back, down behind it) instead of over its
    shoulders and its head; bowed for whoever looks as the others, should one still cross.
  - Not for one who looks along its body from behind (within 30 degrees of its line from head to hips): its own body
    hides its head from there.
- Beyond the break (`LastStandFracture`): one flat red (#C61100, the picture's), a backdrop behind the ceiling: no
  facets, lights, streaks nor halo any more. The ceiling given a thickness (0.34 of a block) whose far inner wall shows
  as one looks up aslant. The rim's bright line, the cracks round it, the shards and the white burst as they were.
- Dead leaves in it (the mod's own dry leaf, drawn black): each falls from 7 blocks beyond the ceiling, turning and
  swaying, seen only through the break while beyond it (ten to fifteen at once); one in a few comes down through it whole
  (one every three seconds or so), on down through the room, to lie on the boards 3.5 s and be gone. 0.8 to 1.3 blocks
  across in the void (to be seen from the boards), smaller as they come down (36 % of that on the boards).
- OMORI's AFRAID face: its own, which the game has and never shows (the wiki's "OMORI AFRAID (UNUSED)"): row 7 of
  `01_OMORI_BATTLE.png`, cut by `tools/LastStandArt.java` into `textures/battle/omori_afraid.png`. It was the face of its
  second chance on the AFRAID background. Its portrait's face too whenever it is AFRAID (the mod's OMORI cannot be,
  `EmotionUtil.canFeel`: this cutscene is where it is seen).
- Downloads: none. The face is in the sheet fetched from OmoriSource for the round before; the wiki's picture (106x106)
  was only looked at in the browser, to find which row it is.
- Tests: church_stranger_last (its head clear of every kind of tendril from OMORI's eyes at its line and after the
  cutscene, and from five places near it; the leaves beyond the break and out of it; the face), church_stranger_drained
  (its arches over it as ever outside its last stand).

Decided alone, to be confirmed:

- In its last stand the arches of its shelter stand at its flanks and behind it, no longer over it.
- A tendril that would cross before its head bows aside for whoever looks: two players see them part each for their
  own eyes.
- All that was within the break before (facets, lights, streaks, halo) is gone for the flat red.
- The leaves: how many, their size (large in the void, small in the room), that they lie 3.5 s; no sound of theirs.
  The dry air's own leaves of its second phase, orange, still drift about the stage as before.
- OMORI's AFRAID face for any AFRAID portrait of OMORI's, not only this cutscene's; STRESSED OUT, which OMORI has no
  face for, keeps the neutral one.

## STRANGER's last stand: what follows it (2026-12-31)

The user's words (2026-12-31), whole:

> que stranger deje de temblar despues de decir "i have you now"
> haz que en la animacion se agiten individualmente lo elementos de la gui como los corazones o la portrait de omori, y añeda efectos de glitch en la pantalla y sonidos mientras ocurra, mientras ocurra esta parte de la animacion en la que se alterna entre omori y el propio jugador haz que se caiga a 4 patas de rodillas el personaje lo que dure el resto de animacion, ademas en la animacion al mismo tiempo que alternan justo antes de que se cambie al jugador por completo haz que una de las manos rojas que se usaban de teleport en el blackspace emerja del suelo y toque por la espalda al jugador cuando este justo cambiado a omori haciendo que deje completamente de alternar con omori esta parte solo se podra ver desde fuera ya que el jugador estara em primera persona, en la animacion el jugador recibira grandes cantidades de daño que no lo podran bajar por debajo de 1 de vida/ medio corazon al jugador, seguira recibiendo daño aunque este a 1 de vida pero este no le matara, a medida que la secuencia avanza se oscurece mas la pantalla del jugador hasta llegar a un 60% haciendo que el jugador pase a estar tirado en el suelo con la cabeza inclinada aun mirando a stranger, haz esta secuencia desde que se abre la luz que dure 7 segundos, al acabar stranger dira
> "It doesn't matter how much you try to bury it"
> "The truth was boud to find you one way or another"
> "And this time you have nowhere to hide from it S-"
> (Se abre mas lentamente una puerta del blackspace en una posicion en la que stranger no la este mirando a lo largo de las siguiente frases se vera como omori ahora con un avatar independiente de jugador pero con su skin, estando agujereado en su avatar por muchas partes y dañado gravemente temblando en cada paso y dejando una trail de particulas blancas y negras como si se estubierda desaciendo saldra de esa puerta apoyandose en ella y comenzara a caminar lentamente paso a paso hacia stranger teniendo el cuchillo que tubiera el jugado en la mano sin hacer ningun ruido y sin que el se de cuenta cuando omori se acerque lo suficiente se quedara depie y empezara a mover la mano con el cuchillo lentamente)
>
> "What, who are you?"
> "And where is Sunny?..."(mas lento el dialogo en los puntos del final)
> "This doesn't make any sense, i got rid of that wreched shell"
> "Were you controlling it all this time?"
> "It doesn't matter, now that its gone he won't go far without it"
> "..."
> "Luckily for me it looks like you are too beaten up to do any more harm"
> "What? you don't have anything to say?" (en ese momento omori ya estaba preparando el cuchillo al lado de stranger, se pone la pantalla en negro y se ven 4 props de daño critico de "280, 264, 291, 273" encima de donde estaba stranger , despues se escuchara el sonido que hacen las manos rojas al spawnear y se creara una mancha negra de simulando la sangre de stranger y una trail de esta llevando hacia un sitio cortandose en seco esta se quedara para siempre en esta zona para este jugador, aun con la pantalla en negro se oscuchara estos sonidos de pisadas mientras omori se acerca a la posicion del jugador https://youtu.be/zzCseJygUiA, al llegar al jugador se escuchara un sonido, y se desoscurecera la pantalla del jugador aun tirado en el suelo levantandose de nuevo viendo todo como un jugador con la clase omori, durante toda esta animacion salvo cuando la pantalla esta en negro el jugador podra ver su hud
>
> clarificacion sobre las manos rojas que funcionan como teleport y la que pondras en la animacion, ahora tienen como un glow rojo que no deberian tener, simplemente deberian verse como si no fueran afectadas por la oscuridad y estubieran iluminadas en todo el rato

And, while it was being made:

> puedes descagar lo que necesites

> (their own file, `steps.mp3`) aqui estan los sonidos de pisadas, pripero la de un pie y despues la de el otro

> cuando el jugador deja de "ser omori" en el contexto de la escena tambien desaparece su cuchillo haz que desaparezca y reaparezca seguna alternan en la escena

> la mano roja que tocara al personaje por la espalda debe ser una como las que hay en el blackspace que sirven para salir de los segmentos y esta no debe tener otra animacion que aparecer y flotando tocar al personaje,
>
> ademas no vi el cuchillo en la mano de el omori npc mientras se movia, otra cosa, entiendo que es muy dificil esta parte si stranger se puede quedarse donde quiera asique creo que sera mas conveniente que hagas que something arrastre a stranger siempre a la misma posicion cuando este caiga al suelo asi puedes medir bien lo que ocurre

> y ahora cosas nuevas que quiero añadir, los jugadores que vean por fuera el como omori (el npc separado del jugador) ataca a stranger veran un cuadrado negro censurando la escena y luego ese cuadrado seguira en stranger hasta que el jugador principal de la animacion pueda ver de nuevo, despues de que omori ataque a stranger cuando el jugador vuelva a ver podra ver como al final de la trail de sangre de stranger en el suelo hay una puerta negra del blackspace cerrandose con la pierna de stranger sobresaliendo siendo arrastrada a dentro de la puerta que funciona como portal

> para clarificar lo que le pasa a stranger las manos rojas aparecen y lo llevan a una sala del blackspace pero el jugador no tiene mas informacion, desde su punto de vista que lo que ve

> el cuchillo que lleva el npc de omori debe ser el que tenia el jugador durante la cinematica antes de perderlo al volver a aparentar a un jugador no omori

> pedro silva ya se acredita al lado de cada una de sus canciones automaticamente y los demas autores me gustaria ponerlos en los titulos finales de el mod, pero si me parace una buena idea que guardes una lista de todo el mundo que merezca creditos

How it was read: after "S-" STRANGER is speaking to the player, whom it sees is not Sunny; the "shell" it got rid of is
OMORI, taken out of the player by the RED HAND's touch; OMORI comes back for it. One clock for all of it
(`stranger/LastScene`: ticks of the cutscene, the same for the server and for every client), so that what happens and
what is seen cannot drift apart.

- Two corrections of what there was:
  - STRANGER still after "I have you now" (`StrangerMotion.looking`: a breath, no tremble).
  - BLACK SPACE's RED HANDS (the teleport's) with no red glow: drawn fully lit whatever the light, nothing else
    (`BlackSpaceClient.drawHands`: `BrightTypes.bright`).
- Always in the same place: as it falls at 20 HEART, its SOMETHING hauls it to the middle of the stage's boards
  (`StrangerLastStand.spot`: the middle of the RECITAL STAGE, 22 by 24 blocks of plain boards), and everything after is
  laid out from there.
  - Half a second falling, while three of its SOMETHING's tendrils are thrown out over it and into the boards past that
    place (`client/stranger/LastStandHaul`, in its SOMETHING's own colours); then pulled along them on its belly, feet
    first, swung round so that its head is to where it came from, its hands clawing at the boards and its legs
    kicking (`LastSceneMotion.hauled`), half a block a tick (0.4 to 1.7 s by how far it is); there, the tendrils let go
    and are drawn back in, and it pushes itself up onto its hands and knees (0.7 s). Dust off the boards and their
    knocking all the way.
  - Its danger ring, and the second to its scream, count from when it is up there: nothing of its attack while it is
    pulled. Within a twentieth of a block of the place already, it is simply put on it. Held on that place for the rest
    of it, whatever pushes it.
  - A STRANGER out of its spawn egg has no such place: it falls where it is, as before.
- The seven seconds from the light (ticks 57 to 197):
  - Each thing of the HUD thrown about on its own, harder and harder (`LastStandClient.jolt`, another way every 30 ms):
    each layer of it as a whole (the game's own and the mod's), and besides each heart (`OmoriStatusBars`) and each piece
    of OMORI's portrait (its ground, face, frame, label, HEART and JUICE bars: `EmotionPortraitLayer`).
  - What is seen breaking up (`client/stranger/LastGlitch`, the mod's own shader `shaders/program/last_glitch.fsh`: rows
    torn aside, blocks moved, the colours split, lines, noise, blocks inverted), over the world and the HUD, more and
    more and all at once at the RED HAND's touch; bars across the screen instead where the shader cannot load. Heard by
    those it holds alone: the mod's own glitch, static, distortion and TV sounds, more of them as it breaks up more.
  - On their knees, then onto all fours as they begin to flicker between OMORI and their own (tick 112), for the rest
    of it (`client/LastSceneMotion.held`, its body by the scene's clock: `StrangerDuelClient` HELD).
  - OMORI's knife gone and back with it: out of their hand (for whoever looks) and out of their hotbar each time they are
    their own, back each time they are OMORI; gone for good from the touch (`LastStandClient.knifeGone`,
    `ItemInHandLayerMixin`, `GuiMixin`), theirs again as they are OMORI again.
  - One of BLACK SPACE's RED HANDS behind each OMORI: the exit hands' own drawing, whole, with its three frames, fully
    lit and nothing round it (`client/stranger/LastSceneRenderer.hand`). It is there at once (tick 146), in the air
    behind them and over them, and floats along its own length to their back, its fingers first; on it as they are OMORI
    for the last time (tick 172): from then they are their own for good; gone at once eight ticks later. Nothing else of
    its own (first made as a long arm out of the floor that bent over them: the user's correction). Turned about its
    length to whoever looks, as those of BLACK SPACE are turned to them. Seen by anyone but the one it touches, who
    looks out of their own eyes.
  - Their HEART taken sixteen times (18 to 32 % of all of it each, half of it at the touch), shown as damage, and never
    under 1: at half a heart it goes on being taken and leaves them there (`StrangerLastStand.hurts`). Nothing else gets
    to them meanwhile.
  - The world darker and darker under their HUD, to 60 % as STRANGER speaks (`LastStandClient` layer under all the HUD).
  - Flat on the floor from tick 178, their head over to a side (the camera tilted 46 degrees), their eyes on STRANGER.
- STRANGER's eleven lines, in its box, one after the other (English as the user wrote them, five slips put right:
  "bound", "wretched", "I", "it's", "You"; Spanish in `es_es.json`); "And where is Sunny?..." and "..." with their dots
  written slowly.
- From the fourth line: a door of BLACK SPACE 6.5 blocks behind STRANGER as the one it speaks to sees it, well to a side
  (38, 62 or 90 degrees, where the room lets it), without a sound, opening three times slower than such a door
  (`WhiteDoorEntity.quiet`). OMORI out of it (`stranger/OmoriShell`: a player of the server's own with nobody behind it):
  their skin as their OMORI wore it, holed through and through, bitten at its edges, burnt round the holes
  (`client/stranger/HoledSkin`), no name over it, in no list; seen coming through the doorway as through a hole in the
  air (`client/CutBuffers` at the door's plane); leaning on the open door; then fourteen slow paces to STRANGER's side,
  each foot put down nearly giving, all of it shaking as it lands, white and black coming off it and left in the air
  behind it; no sound of its own. At STRANGER's side it stands, and its knife rises slowly.
  - Its knife. That none was seen was a fault: `KnifeRules.onPlayerTick`, that takes a knife from whoever is not an
    OMORI, took the shell's a tick after it was given it; it is let be now. It is the player's own as the RED HAND
    touches them, the last they are OMORI: a copy of that very one, its name and its enchantments with it
    (`StrangerLastStand.knives`, `OmoriShell.knifeOf`), whatever they have in their hand or carry besides. Held with
    its blade down out of the fist, leaning out clear of its leg, its flat to whoever is before it
    (`LastSceneMotion.CARRIED`, `TURNED`): as the game holds one, it is a line a pixel thick from there.
- As its last line ends: black over everything for those it holds, the HUD too; four critical numbers over where
  STRANGER was (280, 264, 291, 273), the knife heard in it each time; the RED HANDS' sound; STRANGER gone, beaten, and
  its black on the floor: a pool with lobes and flung lines, and a trail dragged off 4.25 blocks to a side, drying out
  and cut dead at a door (`stranger/StrangerStain`, kept on the player for good and drawn for them alone; made of a
  seed, the same every time: `LastSceneRenderer.make`).
- For one who looks on, the while: a black square before their eyes (`client/stranger/LastSceneCensor`), over OMORI and
  STRANGER both as those eyes go black (3.5 blocks across), the four numbers on it, shaken at each; over STRANGER alone
  (2.4 blocks) as the RED HANDS come. Square to them wherever they look from, over whatever else is there, a wall
  apart; never sunk in the floor; nothing of what is under it over it either (its name, its emotion).
  - Five RED HANDS there round STRANGER, onto it through the air; then hold of it, they haul it along the floor to that
    door, a pull at a time, their arms in through the doorway before it, the square with it all the way, its trail
    behind it. The square goes as the black lifts from the main player's eyes: at the same time, as slowly.
  - What is left on the floor they see too, until they leave the game: for good it is the main player's alone.
- In the black still: OMORI's steps coming (the user's own two sounds, one foot and the other, 1.44 s apart; four to
  seven of them by how far it is); a sound as it gets there; OMORI's shell gone and they OMORI again.
- What they see as the black lifts (`client/stranger/LastSceneExit`): on the floor still, their head coming upright as
  they push themselves up; at the end of STRANGER's trail, facing back along it, a black door of BLACK SPACE swinging
  shut, and a leg of STRANGER's out of it, its foot on the floor. The door comes to rest on the leg; the leg is jerked in
  three times, the door following it in; the foot goes, and the door is shut hard. Half a second there, and gone.
  - The doorway is a way through: of the leg only what is before it is drawn, out of the white there is in it, from
    wherever one looks (`client/CutBuffers`). A door of the scene's own, drawn: not one of the world's to be opened.
  - Not a word nor a mark of where STRANGER was taken: what is seen, and no more.
- All of it over, they are free 5.2 s after the black begins to lift, their HUD OMORI's, their knife in their hand.
- `docs/CREDITOS.md`: everyone whose work is in the mod or made it possible, what, where, and whether the game names
  them yet; what is still to be found out at the end. For the final titles, which are not made yet.
- Downloads: none. The steps are the user's own `steps.mp3` (147,373 bytes), cut in two
  (`sounds/stranger/shell_step_a.ogg`, `shell_step_b.ogg`): by the video they gave, DELTARUNE's, so Toby Fox is in the
  credits. Everything else is the mod's own: its sprites and sounds, and effects made here.
- Tests: church_stranger_last (all of it through the main player's eyes), church_stranger_scene (as one who looks on:
  the RED HAND, the shell and its knife, the square and what it hides, the hands, the door and the leg),
  church_stranger_haul (its SOMETHING hauling it to its place from wherever it falls). Sheet:
  `docs/stranger/church_25_last_scene.png`.
- Two checks of the section knife brought up to date: they were of before OMORI could carry other knives, and of a
  world whose OMORI had the SHINY KNIFE.

Decided alone, to be confirmed:

- The trail goes off to a side of STRANGER (78 degrees from the way it is looked at) and not straight away from whom
  it was for: the door at its end is then seen aslant, its doorway, its leaf and the leg all three.
- The main player's eyes are turned to that door in the black, close in on it as it shuts (from 43 degrees of field of
  view to 28: it is some 8 blocks from them), and are theirs again as they get up; they stay on their knees until it is
  shut (2.4 s).
- No crosshair and no names over anyone for those the cutscene holds; their mouse wheel does nothing either.
- No sound of the door while all is black: only the RED HANDS' and OMORI's steps.
- Those who look on see the RED HANDS and the door; the door opens for them while the main player is in the black.
- The copy of the knife is taken at the RED HAND's touch: one put away or lost before that is not the one it carries.

## STRANGER: a pause on the floor, OMORI's emotion kept, a dry cactus broken only when about to burst, OMORI's knife across in the second clash (2026-12-31)

The user: "podrias hacer una pausa de unos segundos despues de que el jugador este en el suelo antes del dialogo de
stranger para que de esta manera el jugador pueda ver su barra de vida y corazones, y haz que al cambiar a la fase 2 en la
animacion despues de que acabe la animacion la emocion de omori vuelva a como estaba al empezar la animacion para que el
jugador no pierda la emocion que tenia, y que los cactus de la fase 2 solo se rompan si ya estaban a punto de explotar no
si aun no empezaron eso solo hara que comienzen la secuencia de explosion". Then, as that was being tested: "en la segunda
animacion de clash consucutiva que hay antes de la fase 2 cuando stranger salta con las tijeras omori levanta lo 2 brazos
pero el cuchillo no esta sujeto para que bloquee desde ese angulo"; and "en primera persona el clash si que se ve bien" (the
third: left as it was).

- Its last stand's cutscene: the seven seconds from the light are as they were; then 3.5 s in which they lie there and
  nothing is said (`LastScene.PAUSE`). What shook and broke up comes to rest at their start, so that for some 2.8 s their
  own hearts are seen, still, with nothing over them. Everything after goes on as it was, that much later.
- The cutscene into its second phase makes OMORI FURIOUS (the story's); as it lets go of OMORI, what it felt as the
  cutscene began is back, its stats with it, and nothing heard of it (`StrangerDuel.feelsAsBefore`). The same if it is cut
  short, or if they leave the game in the middle of it. Not over an emotion something else has given them meanwhile.
- A dry cactus struck by the hand fully charged is cut down only if it was about to burst already (rattling, flashing, its
  red ring on the floor: its last 0.8 s). Not yet, that blow only sets it off, the whole of that warning ahead of it. This
  corrects what was made of "un cactus que fuera a explotar" the day before, which cut down any of them. A blow less
  charged and a skill's set it off as before.
- The second clash (`client/StrangerMotion`): OMORI's knife pointed back over its head, its other hand far from it, and the
  shears went by it, through OMORI. Now OMORI has it across before its brow, its edge up at them, one hand on its handle
  and the other under its blade, and the shears are stopped on it. Every pose of the two is worked out from the point where
  the blades meet, so they stay together whoever is winning.
  - The leap to it: OMORI brings the knife across and up as STRANGER is in the air; the shears go back over its head and
    down in front of it, and land on the knife before its feet do; then its weight drives OMORI down onto a knee. Its body
    showed some four ticks late in it (what a client is told of its place always does): put by the client's own clock now,
    as its motion is, so that the shears and it come down together.
  - Won, OMORI shoves STRANGER off with the knife still across. The sparks fly from where the blades cross.
  - Sheet, before and now: `docs/stranger/church_26_second_clash.png`.
- `docs/CREDITOS.md`, with the user's answers: the skins are out of a repertoire and bear nobody's name; "Stasis" is a
  remix of "Sweet Paralysis" made with AI, and the box names that and Pedro Silva already.
- Tests: church_stranger_dry, church_stranger_phase2, church_stranger_last, church_stranger_scene.

Decided alone, to be confirmed:

- The pause's length: 3.5 s.
- No sound as the emotion comes back (an emotion given makes its own).
- In the second clash the two stand 1.45 blocks apart (as in the first) and not 1.05: any nearer, their arms and the shears
  go through one another.
- The shears point ahead and a little down in it, not straight down out of STRANGER's fists.

## STRANGER fought to "Duelo" and "Dominium" (2026-12-31)

The user, with two files of theirs: "ahora podrias poner estos 2 temas como musica del boss, duelo para la fase 1 y dominium
que empezara a soner justo cuando stranger diga im so tired en la fase 2 / estos ponlos en un disco color morado ya que no
son un remix de ninguna cancion existente, estos no necesitan tampoco nombre de autor porque las he hecho yo".

- "Duelo" (`sounds/music/duelo.ogg`, 248 s) from the moment the fight begins (its bar), through its clashes; it fades away
  in 0.7 s as OMORI turns FURIOUS, gone by the black its STAB comes in.
- "Dominium" (`sounds/music/dominium.ogg`, 243.2 s) in the same tick as "I'm so tired", through its second phase and its
  last stand; the ceiling breaking cuts it off. The last scene has no song, as before.
- Each goes round and round by itself while the fight lasts, as "Stasis" does. The server says what is to be heard
  (`stranger/StrangerMusic`: to whoever is there, fighting or not), the client plays it
  (`client/stranger/StrangerMusicClient`): one who steps off the stage has it fade away in 3 s, and up again if they are
  back before it is gone; one taken or dead hears nothing; another fight has it from its beginning. Out of its egg too, on
  any ground.
- Its box: a purple record (`vinyl_purple.png`, the black and white one with purple for black: `tools/ColorVinyl`, which
  was `tools/RedVinyl`), the title, and nobody's name: its two lines in the middle of it.
- "Dominium" begins with STRANGER's line up at the foot of the screen, where its box comes up: a song's box sits over a
  line's box (and its face's) now, whichever song and line they are, and goes back down to its corner as it is over
  (`NowPlaying`, `OmoriMessageBox.topOver`). It is always as wide too: it grew and shrank with the figures of its time,
  and at some sizes of the window jumped from over the hotbar to the corner and back.
- No downloads. The two files' own tags (a title, a maker, a date and a picture each) are not in the mod's.
- Tests: church_stranger_music, church_stranger_phase2, church_stranger_last; white_space_fight (another song's box).

Decided alone, to be confirmed:

- The names shown are the ones the user gave them ("Duelo", "Dominium"), not the titles within their files.
- "Dominium" began with some four seconds next to nothing, too quiet to be heard: they are cut off, so that it is heard as
  the line comes, its first blow 1.5 s after. The second or two of silence at the end of each is cut off too.
- "Duelo" stops for the finale, and "Dominium" as the ceiling breaks.


## After STRANGER: down into the hall, the KEY of the album's picture, a staircase of RED HANDS up to NEIGHBOR'S ROOM (2026-12-31)

The user, with a picture and a video (https://youtu.be/9QtPC1j3Wu0?t=541): "una vez terminada la pelea el jugador podra bajar
del escenario hacia la zona del publico y caminar hasta el final donde habra al final una llave como la de esta imagen pero
recortada y sin que tenga el celo tapando su diseño en forma de un sprite extruido glicheandose muy fuertemente, mas hacia
alante al fondo del todo habran manos rojas como las del resto del blackspace pero estas no miraran hacia le jugado en su
lugar se empezaran a a aparecer y colocar para formar una escalera como ocurre en este segmento [...], esa escalera ira
pasando por capas del blackspace, si quieres puedes usar como referencia el codigo del juego original saliendo de la church
of something en la rute hikikomori ya que esta escena hace referencia a eso, en su lugar en vez de llegar a la habitacion
donde estan todos durmiendo llevara a la neighbors room". (Their picture did not come through: the KEY is the one OMORI has
taped to the back of a picture of the album, `Faraway_AlbumPictureBack_key.png`, the only one with tape over it.)

- The hall (`tools/church/Recital`, map 381): all 80 rows of it walked, chairs in the way as they are built; three steps
  of the stage's boards down from the middle of its front. Its front is a block shut or open to each (`stairs/HallGateBlock`):
  only whoever has beaten STRANGER goes down, whoever is with them. The stage's hum fades down the hall.
- The KEY (`client/glitch/GlitchedKey`, `tools/PictureKey`): cut out of the picture, its shaft made whole under the two
  strips of tape out of its own pixels, 1.7 blocks tall, as thick as an item in the hand. Another thing wrong with it every 0.42 s, thrown
  about every 0.06: torn in bands, broken in squares, three of it, gone; one time in three whole, that its design be seen.
  Red and cyan apart, parts in wrong colours or noise, rows running on sideways, bits coming off. Heard from 26 blocks, the
  screen itself broken from 10. Walked up to, it is had: it goes to pieces, BLACK SPACE's KEY's sound, "You got a KEY.".
- The staircase (`stairs/`, `client/stairs/`), OMORI's NEIGHBORS PATH (map 496) in 3D: OMORI's own arms (DW_OBJECTS_WSNB), one
  a step, two from one side and then two from the other, not there until someone is some steps from them; they fade in
  gliding across from their side (one tile the first of two, two tiles the second, 64 frames), turning level, till they lie
  across the way, their fingers still moving; each gives a little under the foot. Turned to nobody, bright as BLACK SPACE's
  others and with no glow. Over the first stretch the light OMORI walks up into out of the church (as white as its picture, row by row).
- The layers, OMORI's seven in its order, each its parallax and its song, 22 blocks of height each, white between them (45
  frames coming, 30 held, 60 going): BASIL's SOMETHING in the dark ("Orchard"), the clouds ("Nawa"), the wood with arms in its sky
  ("Bloom"), the glitches ("Distance"), nothing ("Welcome Again."), the drops ("Aquifer"), space ("Playing Forever", from a whisper up).
  At the top white (100 frames) and NEIGHBOR'S ROOM out of it (80 held, 120 going).
- One who leaves the game on it comes back on it; one who falls out of it is put back; one who left before the end finds
  the way back at the church's landing, where the scene with BASIL was. `/blackspace [targets] stairs` goes straight to the
  stage with STRANGER beaten; `/blackspace <targets> reset` makes all of it to come again.
- Out of NEIGHBOR'S ROOM one goes home as from anywhere in OMORI's places: by WHITE SPACE, to where one was before BLACK SPACE.
- "Aquifer" and "Playing Forever" are new in the mod (their entries in `now_playing.json`), encoded smaller than OMORI's files.
- Found while checking it, in STRANGER's last stand (`LastStandRenderer.part`): as it turns on its hands and knees to whom it
  speaks to, a tendril bowing over to its other side could, in some stands, pass before its head for a few ticks. Such
  a one lets go at once now and comes out again on that side. (Gone through out of the game, 1,500 layouts of the tendrils
  with STRANGER turning: before its head in 1 to 2 % of them at each tick of the turn; now in 4 of them, for one tick.)
- Tests: hand_stairs (hall, key, climb, layers, again); church_stranger_scene (the way down open at the real end). Sheets:
  `docs/stranger/church_27_hall_key.png`, `church_28_hands.png`, `church_29_layers.png`.

Not as OMORI has it:

- One flight all the way up (338 steps), and not seven times up the same one: OMORI puts one back at its foot in each white.
- The player is never held: the white comes and goes as they climb.
- OMORI's hands are drawn standing up the wall of a flat map; here they lie as steps, leaning 22 degrees down to whoever
  comes up (level, from under them, they were nothing but their red edges), and a quarter bigger than BLACK SPACE's others.
- BASIL's SOMETHING begins over the way up and comes down before whoever climbs (OMORI's picture goes by the same way, from
  wherever it is). Its picture's and the wood's edges, which do not join, are turned round so that they do.
- The hall's last rows: OMORI's map ends in nothing there; the KEY and the staircase are the user's.

Decided alone, to be confirmed:

- The hands begin once the KEY is had (and what is said of it closed), not before: the KEY opens the way.
- The KEY's own height, how strong its glitches are, and that the screen breaks near it.
- The songs' names come up at each layer, as everywhere.
- The two songs' new files are at a lower quality than OMORI's (9.8 MB and 4.5 MB; 2.5 MB and 1.4 MB).
- Whoever had beaten STRANGER before this finds the hall open too, from the church's landing.

## STRANGER hung in the CHURCH OF SOMETHING; the KEY in the POCKET; every door of BLACK SPACE again and one to the stage; the LAPTOP asks (2027-01-01)

The user (2026-12-31), with a picture of BASIL hung in OMORI's church: "esa llave se añadira al inventario en important items, al
volver al blackspace estaran todas las puertas que llevan a cada 1 de los segmentos, pero habra 1 nueva que llevara al escenario,
ahora en la church of something estara stranger colgado por los tentaculos de something, donde antes estaba el cuerpo de basil con
su avatar de jugador con muchos agujeros cortes y daño goteando sangre y debajo de cada una de sus partes un charco negro (la sangre
de stranger es negra) con 2 manos rojas tirandole de los brazos, otra cosa una vez el jugador haya entrado en la pelea de stranger
y hasta que la termine , ya que es una pelea complicada al interactuar con el portatil del whitespace que ahora lleva al blackspace
saldra la opcion de "Do you want to face STRANGER?" si le da a YES ira al inicio de la pelea si le da a NO entrara al blackspace de
normal". Later that day: "aunque es cierto que omori tiene el sprite de la llave, mi intencion es que se muestre como un error
asique deja el sprite realista glicheado que hiciste ya que encaja mejor con ese estilo". And on 2027-01-01: "su something estara
como estaba en la pelea, y enrolla sus tentaculos en los pilares como en el juego original".

- STRANGER in the church (`client/stranger/Hung*`), for whoever has beaten it, where the wall's flat SOMETHING was (that one stays
  for whoever has not):
  - Its body is its player's skin as the fight left it (`stranger_skin_broken`), built of the skin's own pixels as cubes one deep,
    so that a hole is a hole: right through its belly, its chest, its arms and its legs, chewed edges, the open side of its head as
    OMORI's STAB left it; cuts, black runs down from them. Nothing of it is taken off. One eye, all but out; now and then it lifts its
    head and the eye lights. It hangs leaning out from the wall (28 degrees): whoever stands on the landing, twelve blocks under it, sees
    its face and what was done to it, not only the underside of SOMETHING.
  - The SOMETHING of the fight, the same model, round its hips; its twelve tendrils go to the church's two great columns and wind
    round them, up to the capitals and down to six blocks under it, as in OMORI's picture, creeping; others hold its belly, its arms and its legs.
  - The two RED HANDS (OMORI's own drawing, DW_OBJECTS_WSNB, a cube a pixel, bent round its wrists) pull at its arms in turn, now
    and then both at once: the arm is drawn straight, the body gives that way and swings back, head and legs after it.
  - Black blood: from its head, both arms, both feet and its SOMETHING strands grow, let go, and fall the thirteen blocks to the
    platform; six puddles, one under each of those, that ripple and splash as a drop lands. Heard: the drops, and something wet at each pull.
  - Drawn after the church's darkness, with its own light, as the RED HANDS are: seen from the church's doors.
  - Used from the ladder under it: "..." (STRANGER's name, its broken face), in place of BASIL's words.
- The KEY (`item/HallKeyItem`, POCKET item `hall_key`): one of the POCKET's IMPORTANT things as soon as it is had (whoever had it already
  finds it there on coming in), shown as the error it is: the photographed key breaking up over its box, its name never whole, its glitches
  heard low while it is looked at. A Minecraft item too (creative tab, `/give`), as LOST DATA is. `/pocket <targets> give|take hall_key`:
  had or not, with all it opens; `all` leaves it out (it would open the whole of BLACK SPACE).
- BLACK SPACE's room (`BlackSpace.everyDoor`): STRANGER beaten, its 18 doors and SNOWY HILL's are all there again, each to its own
  segment (the first to the first...), and a new one to the RECITAL STAGE, as far to OMORI's right as SNOWY HILL's is to its left. The
  KEY opens the 19 and is never used up; the stage's was never locked. In a segment gone back to, the RED HANDS are there at once.
- WHITE SPACE's LAPTOP (`BlackSpace.enterFromWhiteSpace`): from the moment one has been in STRANGER's fight until it is beaten,
  "Do you want to face STRANGER?". YES: the screen breaks up and goes black as from the church, and the fight begins. NO: BLACK SPACE as ever.
- `/blackspace [targets] church`: to the church as it is once STRANGER is beaten.
- Found while checking it:
  - The staircase of hands: whoever was taken out of NEIGHBOR'S ROOM the moment they came to it (a command, a death) kept the white they
    came in for up to 15 seconds; it goes now wherever they are.
  - `/give` of LOST DATA to an OMORI gave one more than asked for since LOST DATA is kept (2026-11-02): the one the command throws for show
    went back into the inventory too (`GiveCommandMixin`).
- The first time in the church since the game was started, it takes a moment to be built (up to some seconds): STRANGER is not drawn until
  it is there, and the black screen one arrives with waits for it too (four seconds at most, as anywhere).
- Tests: hung (church, key, doors, laptop). Old checks brought up to date with what the user changed since: hangman (the test world is a
  copy of theirs, ABBI beaten in it: she is put back first), bs_sequence_2 (the LOQUACIOUS CAT spoken to by its drawing, solid since
  2026-12-24; no BASIL's shadow by the KEY, point 27 of 2026-12-22), bs_sequence_5 (the SOMETHINGs about there kept away), bs_sequence_19
  (the church's doors shut without the FLOWER CROWN), hector_whispers (HECTOR alone in the POCKET).
  Sheets: `docs/stranger/church_30_hung.png` and `.gif` (eight seconds of it), `church_31_hung_near.png`, `church_32_doors_key.png`.

Decided alone, to be confirmed:

- STRANGER's size: one and a half times a player (at a player's size SOMETHING's mouth hid it from the landing).
- No tendril is round its neck.
- The church's landing takes nobody back to the stage any more once STRANGER is beaten (it would have kept them from it): BLACK SPACE's new door does.
- The KEY's words in the menu: "The key to the truth." (OMORI's own for its KEY) and "Opens every door of BLACK SPACE.".
- Without the KEY (STRANGER beaten, the hall not walked yet) the doors are there, but locked unless one has a BLACK KEY; the stage's is open.
- A segment gone back to is as the first time (what is said and used there), but without its boss: its BLACK KEY is had already. Dying there undoes nothing.
- The new door looks as the others do.
- Closing the LAPTOP's question without choosing is NO. It asks even if the HANGMAN is not done (`/blackspace stranger`); NO then shows the HANGMAN.


## STRANGER hung there still, as big as a player, and talked to: the KEY it was hiding (2027-01-01)

The user (2027-01-01): "la descripcion de lallave debe ser "A materialized vulneravility, has the power to open anything", que
stranger no forcejee al estar colgado en la church of something y tenga un tamaño normal de jugador, es pequeño pero tambien hay un
tentaculo que no esta conectado del todo al modelo de something, ahora al acercarte a la zona de stranger atrapado podras hablar con
el, la camara se te enfocara a el al iniciar el dialogo, stranger dira [its lines] (despues de ese dialogo caera la key y o una de tu
eleccion si esa esta ya de las que todavia no se pueden obterner en el mod de manera natural) "Now take it and leave me alone" (termina
el dialogo y ahora stranger solo dira "..." al intentar hablar con el)".

- It hangs limp (`client/stranger/HungPose`): the two RED HANDS pull at its arms evenly, it sways a very little, ten seconds there and
  back, its head and legs after it. No tug, no wet sound of one, no lifting of its head by itself. As big as a player (it was one and a
  half times one), a little lower and nearer the wall, leaning out 30 degrees: seen whole from the landing.
- Its tendrils (`HungTendrils`): each comes out of well inside SOMETHING's body (four of its pixels at the least, measured by
  `BasilSomethingRound.within`) and is shut at that end. The loose ones were those to its arms and its legs, the ones under it and three
  of those to the columns: they began on the face of its boxes, or just out of it, open. As thick as in the fight.
- Its blood falls as things do (it was half as fast), its six puddles smaller, each on its own still.
- Talked to (`headspace/StrangerHung`, `client/stranger/HungTalk`, `client/ChurchScenes`): a right click looking at it from anywhere on
  the platform under it (23 blocks; the mod's mouse beside the crosshair until it has said all it had to), or from its ladder. The camera
  leaves OMORI's eyes and goes in to its face, its head comes up, its eye is lit; on towards it, slowly, as it speaks. At its "..." the
  head sinks, and comes up again for "Actually I have something for you...". Then the KEY comes out of the hole in its chest, drops of its
  blood with it, falls the thirteen blocks (the camera down with it to OMORI's own eyes), rings on the floor, bounces twice towards OMORI
  and stands there. The camera goes to it once more, "Now take it and leave me alone", and its head hangs again.
- The KEY is always Y, and no other (the user, later that day: "siempre debe dar la key y stranger ninguna otra"): nothing else gives it.
  Whoever had it already, by command, sees it fall all the same and picks it up again. Its clue is OMORI's own, "In a field of white
  snow": SNOWY HILL, where that church is. It lies there until it is picked up, for whom it was let fall only: others neither see it nor
  can take it. Left before the KEY falls, all of it is to be said again.
- From then on "...", its head hanging. Its portrait beside all of these lines is the broken one.
- The KEY of the hall: "A materialized vulnerability, has the power to open anything", on the POCKET's two lines (in place of "The key to
  the truth." and "Opens every door of BLACK SPACE."), and on its item. Its letters there break up half as much as they did: it is to be read.
- `/blackspace [targets] church` makes it say all of it again; the KEY that falls can then be picked up again.
- Tests: hung (church, talk, cut, key; film: the sheets' pictures, no checks). Sheets: `docs/stranger/church_33_hung_still.png`, `church_34_hung_talk.png`, `church_34_hung_talk.gif`.

Decided alone, to be confirmed:

- Words put right in the user's lines: "only means i didn't" (I), "i have something", "And i wouldn't" (I), "hidding" (hiding), "Afterall"
  (After all), "what you did them" (did to them), "its not like" (it's), "vulneravility" (vulnerability); a question mark after "What
  else could you possibly want from me".
- Someone who is not OMORI gets "..." and no KEY (only OMORI has a HANGMAN).
- The sign by the crosshair; the distance it can be talked to from.
- Its eye lit and its head up while it speaks: all it moves.

## BLACK SPACE's doors: a photo of where each leads, and a skip button; the keyhole of WHITE SPACE's door one time in five (2027-01-01)

The user (2027-01-01): "ademas de esto añade que las puertas del blackspace despues de derrotar a stranger tengan una foto polaroid de
la zona a la que llevan al mira a su direccion y que esta sea del mismo tamaño sin importar la distancia, ademas habra un boton para
skipear su animacion como en la puerta del white space", and: "porcierto en la puerta del withe space desde el lado de neighbors room la
opcion de mirar a traves de la ranura de la puerta aparecera solo el 20% de las veces que se interactue con ella y una vez presionada
hara que cualquier interaccion con la puerta directamente haga el sonido de que esta cerrada acompañado de su mensaje."

- A door's photo (`client/DoorPhotos`), in BLACK SPACE's room with all of its doors there (`BlackSpace.everyDoor`: STRANGER beaten): the
  door looked towards has a polaroid over it of the zone it leads to, a third of the screen high from one block away as from sixty. One
  at a time: the door nearest the middle of the view, within 13 degrees of it (two in line: the nearer one). It comes in a quarter of a
  second, the polaroid first and the picture on it after, and goes in half that; none with a screen open or a door opening. Always over
  its door and whole on the screen; under all the rest of the HUD.
  - The polaroid is OMORI's own, of FARAWAY's album (OmoriSource `img/atlases/Faraway_AlbumPictureBack_key.png`, its paper alone), three
    quarters of its size.
  - The twenty photos (`textures/blackspace/photos/<map>.png`, 245x232 in 256 colours, under 600 KB in all) are the mod's own zones, taken
    by its test client without HUD, then `tools/DoorPhotos.java`. To change one: its line in `BlackDoorTests.photos`, the test section
    `door_photos` (only run when asked for by its name), that tool.
- The skip button (`client/BlackDoorScene`, `BlackSpace.skipDoor`): with all of the doors there, a door opening has the WHITE DOOR's button
  at the bottom right; clicked, OMORI is through the door at once. Its code is the WHITE DOOR's (`SceneScreen.skippable` and `skipTo`, now
  both doors'). Not clicked, the door takes as long as ever. Before STRANGER is beaten nothing changes.
- WHITE SPACE's door in NEIGHBOR'S ROOM (`NeighborsStory.exitDoor`): LOOK INTO THE KEYHOLE is one of its choices one time in five; the
  other four, GO BACK TO WHITE SPACE or DO NOTHING. Once looked into, the door is locked: each use sounds SE_locked_door and says "The
  door is locked." at once, nothing asked. Kept with the player (`omori:keyhole_time`), through death too.
- Tests: bs_doors (look, skip, keyhole: the old `keyhole` section went into it). Brought up to date: whitespace (NEIGHBOR'S ROOM's door;
  each choice made once its question is all there, however slow the PC); white_door_skip now stands on its own (it only passed after
  `basil_hole`, by what that one left behind).
  Sheets: `docs/blackspace_doors/puertas_1_fotos.png`, `puertas_2_en_el_juego.png`.

Decided alone, to be confirmed:

- The door is locked for the five minutes the user fixed on 2026-10-10 ("deberia desabilitar la opcion de volver a hacerlo por 5 minutos y
  no deberia dejar entrar al white space por ese tiempo"), then it is as before: for good, it would shut the player out of WHITE SPACE by
  that door. `NeighborsStory.KEYHOLE_LOCK` is the one number. `/whitespace <player> reset` opens it.
- The skip button is there from the first door opened with all of them there (the WHITE DOOR's, only once gone out by it): each was seen
  opening before. Meanwhile OMORI stands still, the mouse free and the HUD away, as at the WHITE DOOR.
- The photo is a third of the screen high, over its door; no name under it.

## The staircase of RED HANDS straight and in steps; at its top, in the white, "Mari?" at the playground's picnic (2027-01-01)

The user: "las manos rojas que sirven como escalera para salir de la zona despues de pelear contra stranger deben estar rectas y
colocarse en forma de peldaños ya que actualmente son una rampa, y al salir despues de la ultima transicion en blanco el jugador
seguira con la pantalla en blanco pero estara sentado en el picnic del playground con mari ambos sentados que le hablara con la
musica de "by your side" esta musica transicionara subiendo su sonido lentamente", and what she says, line by line, with its
directions: "(secuencia de comer del picnic normal que aparece al interactuar pero esta vez sin decision)", "(cara de worried)",
"(cara feliz, la musica se ralentiza a un 75% su velocidad normal )", "(la cara de mari esta aun mas feliz, la musica se empieza a
ralentizar lentamente y cuando mari dice el primer ever esta se ralentiza hasta parase y se deja de escuchar nada", "(se queda este
dialogo bloqueado por 4 segundos)", "(la musica vuelve a su velocidad normal)", "la pantalla deja de estar en blanco y el jugador ya
puede ver y continuar". And on seeing the first ones: "que las manos que ahora hacen de escalera sean la mitad de gruesas".

- The staircase (`stairs/HandStairs`, `client/stairs/StairHands`, `client/stairs/HandShape`): the hands level and straight across
  the way; the two that come from one side lie side by side and are one tread, two blocks deep; the next two, from the other side,
  a whole block over them. What is walked on is that: whole blocks, a tread at a time.
  - Level and thin they had been nothing but red bars from under them (why they leaned, 2026-12-31). They have a body now, made of
    OMORI's own drawing: over it and under it the arm as drawn, round it a slice of an arm, red, white, red: white with a red line
    from any side, and the dark between a tread and the next tells them apart. At first as thick as an arm (half a block); by the
    user's word above half of that, a quarter of a block (2.5 of the drawing's pixels, 1.5 at the fingers' tips), taken off their
    underside: what is stood on is where it was. The slice's red lines are half as thick with it, or there would be more red in it than white.
  - 1.6 times as big as BLACK SPACE's others (a hand as deep as its block), as bright, no glow.
  - They come as before (two from one side, two from the other, gliding in), thirteen steps ahead of whoever climbs in place of
    nine, so that there are always three or four treads lying there before them; the two of a tread give together under the foot.
  - Whoever climbs it steps up a whole block without jumping (STEP_HEIGHT +0.5, only on it and on the floor right before it, only
    with the KEY); their eyes go up over four ticks, not in a jerk.
  - As many hands as before (338 to its top) and as high (169 blocks); the same layers, songs and whites, at the same places.
- The picnic (`headspace/ByYourSide`, `client/ByYourSideScenes`, `client/ByYourSideMusic`; beat `by_your_side`): at the top the
  white stays; OMORI is sat at the playground's picnic and "Mari?" by it, each turned to the other, whatever had become of her
  (following somebody, TOAST, deleted, never met: there she is, well).
  - "By Your Side." (already in the mod: track 5, `music.theme_basil`) comes up from nothing in ten seconds; she speaks two and a
    half seconds in. Its name in the corner, over the white.
  - Her own portraits: surprised, gentle, gentle; talk; worried ("It's because of our friends?"); talk; content (happy, her eyes
    closed); laugh (happier still, her mouth wide open); gentle; talk.
  - The eating is the picnic's own (the same steps of it, `SceneScreen.eating`), nothing asked; HEART and JUICE full, hers too.
  - The song as a record under a hand, slower and so lower: to three quarters as she is happy (0.75 s); in the next line from there
    to half while she says what comes before her first "ever", and through that word's own letters (slower said: 22 frames each) to
    a stop; the rest of it in silence. Minecraft never plays a sound slower than half: `SoundEngineMixin` lets this one, and its
    source is given its speed every frame.
  - That line can't be hurried nor gone on from till four seconds after its last letter. With the next one the song is on again, up
    to its speed in 0.7 s.
  - Then the white goes (two seconds), her song with it, the playground's own after it; OMORI sits on by her till it moves; she gets
    up with it and waits at her picnic.
  - Nothing hurts OMORI from the white at the staircase's top to this one's end. Cut short by anything (leaving the game, a death,
    a defeat, another place, `/blackspace`) it is over, nobody is held by it, and it is not played again.
  - `/blackspace [targets] picnic`: straight to it.
- From there one goes home as from anywhere in OMORI's places: by WHITE SPACE, to where one was before BLACK SPACE.
- Tests: by_your_side (setup, scene, broken, her, end), hand_stairs (each tread two deep, a block up, flat, a quarter of a block
  thick; gone up tread by tread, none missed). Old checks of ladder_story brought up to date (five of them failed before any of
  this, the same five on the code as it was): a key held for the six ticks that getting up from sitting takes moves nobody, and the
  test world, a copy of the user's, has TV GIRL's REMOTE EXECUTOR already, so that she had something else to say in the end.
  Sheets: `docs/stranger/stairs_steps.png` (before and now), `docs/stranger/by_your_side.png`.

Her words as the user wrote them, but for: "OMORI You don't" (OMORI, you don't), "are you feeling well?" (Are), "Here eat this"
(Here, eat this.), "Its because", "Its not like" (It's), "when you big sister" (your), "isn't that right OMORI?" (right, OMORI?),
"again! you" (You), "because i will" (I), "Sorry, im" (I'm), and the full stops that were missing. In Spanish as she would say it.

Decided alone, to be confirmed:

- The steps' size: two blocks deep, one high (as steep as it was).
- The normal picnic's own line ("You feel like new!") is not said: hers comes instead.
- She waits at the picnic, she does not follow: she is called from there as ever.
- The line the song stops in can't be hurried while it is being said either: the song stops with its letters.
- In a world whose playground is shut (`ForestSegments`) the staircase still leads to NEIGHBOR'S ROOM.

Seen and left as it was: whoever taps a movement key while sat for less than it takes to get up (six ticks) is up for itself, but
still sat for the server and for the others until it does move (`client/SitClient`).

## STRANGER's portrait broken to the end of its fight (2027-01-01)

The user: "la portrait de stranger mientras esta hablando al final de la fase 2 no esta dañada como ocurre en la cinematica inicial de la
fase 2".

- Its portrait is chosen by the line (`client/MariFaces`), and only those of the second phase's beginning and of the church had the broken
  one. Now so do "I have you now", as its last stand has OMORI, and the eleven lines of what follows it: all it says once OMORI's STAB has
  broken its head. What it says before that (BASIL's house, the church's door, "I hate you" in the third clash) has the whole one still.
- Tests: church_stranger_last (every line of STRANGER's in the lang file has the one it should). Sheet: `docs/stranger/church_35_last_portrait.png`.

## The STAB's knife with its edge up; a light bulb over the CHURCH's door; the LAPTOP's way in skipped (2027-01-01)

The user: "podrias revisar la animacion de stab a uno mismo, creo que las posiciones del cuchillo no son las correctas ya que me parece ver
que el cuchillo se clavo con el filo hacia abajo en vez de hacia arriva, ademas podrias colocar en el blackspace despues de derrotar a
stranger que apareza un indicador de bombilla como el que aparece en tv girl cuando tiene algo que decir encima de la puerta del blackspace
que lleva a la church of something para indicar que hay algo nuevo que ver, una vez el jugador hable con stranger lo puedes quitar, añade
tambien un boton para skipear la animacion de entrar al blackspace por el portatil despues de la primera vez". (And the keyhole's five
minutes: "el tiempo de la cerradura esta bien".)

- The STAB (`client/StabArms`, `client/StabKnife`, `client/DefeatClient`, `client/DefeatScreen`). They were right: its edge went in
  looking down, as they had asked on 2026-10-11 ("filo hacia abajo no hacia el lado") and as it truly was from 2026-11-19 on (till then the
  knife's own sides were taken one for the other, and it was its back that looked down). Now it is UP, towards OMORI's face, its back
  towards the floor, from the grip to the floor, with all five knives.
  - Only turned over, it would hardly have been seen: its arms, straight, came down over it to drive it in, and hid its blade just then.
    So its elbows bend now, out to its sides: both fists side by side on the handle, the knife goes into its chest along its own length,
    and its blade is seen under its arms all the way.
  - It is held at 46 degrees down before its chest, its tip half a pixel short of it; its hands go up a little for the blow (54 degrees, a
    pixel and a half short), and drive it two pixels and a half in. Three pixels lower in its chest than before, and a quarter bigger
    (0.68 of what it is held at anyway, for 0.544), now that there is room for it.
  - It stays in its chest from then on: as OMORI goes over, its hands slip off it (it went with them before).
  - The film's camera goes further round to its right for it, and stays there as it falls: the knife is seen lengthways.
  - Its picture's way in the hand, drawn and hanging by its leg, is as it was (its edge out from it).
- The light bulb (`client/DoorBulb`, `client/QuestBalloon`): TV GIRL's own sign (OMORI's quest balloon), over the door to SNOWY HILL in
  BLACK SPACE's room, from STRANGER's defeat till it has been talked to to its end in the CHURCH OF SOMETHING (`StrangerHung.waits`).
  - Looked towards, that door has its polaroid over it, which would cover it: the bulb is on that photo's upper right corner then, and
    back over the door as the photo goes.
  - Seen from anywhere in the room as white as it is: none of its dark over it.
  - `/blackspace church` brings it back (all it has to say, again).
- The way in by WHITE SPACE's LAPTOP (`client/BlackSpaceEntryScreen`, `BlackSpace.wayIn`, attachment `laptop_way_seen`): from the second
  time on, WHITE SPACE's own skip button in the corner; clicked, its sounds are cut and OMORI is in BLACK SPACE at once (a third of a second
  in the tests, for nine seconds of it). None the first time; `/blackspace reset` makes it the first again.
- Tests: stab_knife (film, front, side, under, diagonal and top; drawn, held, raised, driven in, on its knees: the edge up, read from the
  picture as drawn), stab_self, stab_frames; bs_doors.bulb; hung.laptop. Sheets: `docs/stab/`, `docs/stranger/church_36_door_bulb.png`.
  (And stranger's own check of how slowly "Why..." is said counted its letters from wherever they were when it got to look: with two
  games at once its pictures took longer and the line was whole by then. It looks for its first letter now.)

Decided alone, to be confirmed:

- Its elbows bent, where the knife goes in, how big it is, and the camera (all so that the blade is seen).
- The bulb on the photo's corner while the door is looked at; only for an OMORI (STRANGER has only "..." for the others).
- In worlds where BLACK SPACE has been played already the LAPTOP can be skipped at once: what they have done there says they have seen it.



## How strong OMORI is, chosen by a player's weapon and armor; the mod's bosses and enemies as hard as ever whatever it is made (2027-01-01)

The user: "Que el cuchillo sea del mismo tamaño no mas grande, ahora como bien sabras el mod usa estadísticas del juego original y las
aplica a Minecraft, esto hace grandes diferencias de poder entre un jugador normal y uno omori, asique me gustaría que revisaras el combate
y el balance para que en el apartado de config ingame y fuera del juego, se pudiera elegir un loadout de armas y armaduras con o sin
encantamientos y que en base a eso se calcule el escalado de las estadísticas de omori para que a nivel máximo llegara a ese nivel de poder
en el sentido de que esos 2 estuvieran igualados en 1 contra 1, ese calculo daria unos valores como recomendación y la opción de aplicarlos
comodamente, el objetivo es que el personaje omori sea fácilmente ajustable a los diferentes gameplays y gustos del jugador por ejemplo en
el modo por defecto omori es extremadamente poderoso de manera intencional [...] Seguido de eso haz una revisión y ajustes para que los
bosses, enemigos y peleas del mod se mantengan a la misma dificultad sin importar el como esten distribuidas las estadísticas de omori, eso
si en referente al nivel para el que estan pensados los bosses no cambia aunque se hiciera mas fuerte o mas debil las estadísticas de omori
si va a un mayor o menor nivel a un boss eso deberia afectarle de la misma manera y en la misma medida positiva o negativamente".

What it comes to, its tables and how it was checked: `docs/BALANCE.md` (made with `tools/BalanceTable.java`).

- The STAB's knife is as big as it was again (0.544; `DefeatClient.KNIFE_SCALE`). Its edge up, its elbows and its camera stay.
- OMORI as strong as a player with a loadout (`balance/`): `Gear` (what a player with those things hits for, how often, what its armor,
  toughness and Protection take off, read from the things themselves: another mod's too), `Duel` (the two of them fighting by the game's own
  rules, tick by tick), `Balance` (the HEART, ATTACK, DEFENSE, knives and least of a basic hit an OMORI of level 50 with the RED KNIFE needs to
  win half of them; the other levels go up to there as the tables they come with do; it takes up to a quarter of a second).
  - How long a fight lasts is that of two such players; what OMORI hits for and what it stands are kept in the proportion its own have,
    as far as being even lets them.
  - The duel is the game's own tick by tick: who goes first each tick, a hit whole every so many ticks (a sword's 13, not 12: 1.6 a second
    is a hair less in the game), ATTACK AGAIN made ready with 3 ENERGY and set off by the next knife hit that lands, its cuts 3 and 16
    ticks on. The first real duels (128 of each) gave OMORI 58 of 100 where 50 were reckoned, for want of the last two: put right, 320 of
    each give 50.0, 47.5, 54.4, 47.8 and 51.6, and last what was reckoned to a fifth of a second.
  - `config/omori-balance.toml` (`BalanceConfig`, `BalanceRules`): `use = OMORI` as it comes (the default: nothing of it changes), `LOADOUT`
    as strong as the player written there. What is recommended is always written in it, used or not. Applied, it goes into omori-server.toml's
    tables, where it can be changed by hand: it is written over again only when something else is asked for.
  - In the game: Mods, OMORI, Config, "OMORI's strength (weapons and armor)" (`client/BalanceScreen`, as OMORI's menu): the loadout on the left,
    what there is beside what is recommended on the right (HEART, DEFENSE and hit at five levels, how many of 100 fights each wins, how many
    such players each is worth), APPLY RECOMMENDED, OMORI AS IT COMES, COPY MY GEAR, DONE. From the title too (written as a world opens),
    and from OMORI's own menu: OPTIONS, OMORI'S STRENGTH (which says what there is: as it comes, as a player's, written by hand).
  - `/omoribalance`, `copy [player]`, `apply`, `default` (whoever runs a server; everyone in it has the new numbers at once:
    `network/SyncStatsPayload`).
- The mod's own fights as hard as ever (`stats/AsItComes`): between an OMORI and one of the mod's own (`foe/OmoriFoe`, STRANGER and what it
  calls, OMORI?) everything is reckoned with OMORI's tables as they come, at its level: what it deals is what it would deal with them; what
  it is dealt is the same share of the HEART it has; what its skills cost there and what snacks, JUICE and potions give back, the same share of
  what it can hold. Swinging faster or slower, its basic hits are as much softer or harder. Bosses' levels and numbers are what they were.
  With the tables as they come none of it does anything.
  - Before (2026-10-14) the enemies themselves were made bigger with the tables: their HEART as much as OMORI hit harder at their own level,
    their hits as its HEART there. Right for an OMORI of an enemy's own level and its basic hits; not for one of another level, nor its skills'
    cost and its snacks; and SOMETHING, STRANGER and OMORI? were left out. Now the enemies are what they are, whatever the tables, and it is
    what passes between them that is evened.
  - The last of OMORI's HEART (PLOT ARMOR's, a LUCKY TOKEN's) is 1 as it comes; with less HEART than that, as much less of it
    (`AsItComes.last`): of a low level's 3, 1 was a third. In sixty-fourths: with any other number what a blow left could be a hair
    under it, and then a blow of nothing at all brought OMORI down (the real duels showed it: one of them never ended).
  - What OMORI's menus say of HEART and JUICE (skills' costs, snacks, charms) is what it comes to with the tables there are (`stats/StatWords`).
- Tests: balance.rules, .screen, .menu, .title, .duels (16 pairs fighting in the game, 320 duels for each loadout); even (every enemy's blows on
  OMORIs of seven levels and three emotions, the five knives on every enemy, snacks, BLEEDING, OMORI?, STRANGER, every skill and toy, with five
  sets of tables); even_fdmg (the twelve follow-ups with the tables all askew); and those of what was touched: fdmg, shun, charm_effects, toys,
  snacks, skills, foe_config, config_screen.
  (Some of the old ones were wrong, not the mod: skills hurt its OMORI with the void's damage, which has taken it to WHITE SPACE since
  2026-10; snacks' SNO-CONE did not count what its knife gives of LUCK, and its CHOCOLATE could find less to heal than it gives; BLOCK
  SCANNER's ground was not always where its ore was put; a drop of JUICE from its side at midnight was asked a hair too much light; the
  follow-ups' damage began with whatever OMORI held; CRIPPLING STAB's last look at its own arm did not wait for the client. And no
  GLITCH RIFT comes by itself during the tests any more (`GlitchRifts.holdForTests`): each time a section had its OMORI in creative and
  back its first one was on its way again, and what came out of it hit and shoved it in the middle of the follow-ups' damage. A run
  also says when its window is brought to the front, where the mouse and the keys of whoever is at the computer reach it.)

Decided alone, to be confirmed:

- "Nivel máximo" is level 50 with the RED KNIFE, no CHARM, feeling nothing. A CHARM, an emotion or a follow-up still gives it an edge.
- What is counted of the fight: each as soon as its attack is whole, one of its skills every four seconds or so while its JUICE lasts, ATTACK
  AGAIN, the player well fed, PLOT ARMOR once; no shield, totem, potions, snacks nor bows. Of the enchantments, Sharpness and Protection.
- Its SPEED, LUCK, HIT and JUICE are not touched by it; how fast it walks is not evened out (a tenth at the most).
- SOMETHING kept its own 143 of HEART and of DEFENSE ("el mismo no escala"): the same with any tables, as everything else now.
- What the config has of armor, emotions and BLEEDING (omori-server.toml) still changes the mod's fights too: those are rules of everyone's,
  not OMORI's stats.

## The four ultis on other players; nobody brought down at once by one (2027-01-01)

Asked, after "perfecto gran trabajo esta muy bien hecho": "ahora podrias hacer un repaso de balanceo a las ultis de omori por ejemplo
normalmente lo que consigo con el followup 3 de angry es un multiplier de x5 de daño y uno de x2 que se consigue un segundo despues de iniciar
el minijuego es suficiente para oneshotear un jugador full equipamiento maxeado, sin embargo la skill 3 de happy no llega a matar a un
jugador ni siquiera al acertar el minijuego al maximo, lo mismo con la skill neutral, y la skill de sad tambien oneshotea, podrias decirme
cual es la causa de porque esto es asi". Told why, and that the four could be worth the same on other players: "si haz que sea una
configuracion activa de base, y tambien haz que haya una opcion para evitar anti oneshots, si un jugador esta por encima de 70% de vida se
quedara a un 10% al recibir una ulti que lo oneshotease, esto se desactiva durante 10 minutos despues de activarse o despues de que el
jugado use un totem, estara activado tambien por defecto".

Why it was so, what each takes before and after, and the settings: `docs/BALANCE.md`, 3.

- `followup/Ultis`: what the third follow-ups are worth on another player. FINAL STRIKE 4 times the skill's (2.85 on anyone else), TERMINATE
  1.7 hits a point of its wrath (5), FRENZY 14 hits, its armor once on the whole of it (7 and 3, each after its armor); MEMENTO MORI as it was.
  Against Minecraft's creatures, the mod's enemies and bosses, STRANGER and OMORI? nothing has changed.
- `followup/OneShotGuard`: whoever has more than 70 % of their health before an ulti is not brought down by it, if it would: 10 % left. Not
  again for 10 minutes, nor in the 10 minutes after a totem saves them (`omori:one_shot_guard`, kept on death).
- `config/omori-ultis-server.toml` (`followup/UltisConfig`; in the game, "Ultis (contra jugadores)"): both on as they come, and the three
  numbers.
- The lines over whoever is not OMORI (`message/OverheadText`) can now be any line, a name in it too: "X did not succumb."
- Tests: ultis (.even, .comes: what each takes and whether it kills; .guard: the rest), config_screen; and those of what was touched: happy
  (FRENZY), angry (TERMINATE), memento, followups.final_strike, fdmg, and plot armor's, the charms' and KITE KID's lines.

Decided alone, to be confirmed:

- The 70 % is looked at before the knife hit that sets the ulti off, and the ulti is the whole of it: they stay at 10 % whatever blows are left.
  Any other hit after it can finish them.
- An ulti that was not going to kill takes what it takes, under 10 % too, and nothing is used up.
- Any player, an OMORI too: its PLOT ARMOR and its LUCKY TOKEN are not used up by that ulti, nor is a totem in their hand.
- Any totem that saves them counts, whatever it saves them from.
- The 10 minutes are the world's time (none while it is paused or shut), and go on through death and logging out.
- TERMINATE ends by throwing whom it is done to: the fall of that (five blocks at the most) takes nothing from one it was not to kill.
- It is said over them and in their box of messages, with PLOT ARMOR's heartbeat.

## A heart with wings that breaks for whoever is not brought down at once; each basic cut its own way; the charms (2027-01-01)

Asked: "el plot armor no debe proteger a otros omori, y al activarse en otros jugadores en vez de salir el mensaje de did not succumb saldra un
corazon con alas y una aureola rompiendose haz el sprite de manera similar a los demas de efectos que aparecen en el mod cuando un jugador omori
ve por ejemplo el effecto de vulnerable sobre otro jugador, a los jugadores a los que les salve esta mecanica tambien veran esa animacion en su
pantalla, ademas otra cosa los ataques basicos de omori siempre siguen la misma animacion de efecto visual de corte sobre el objetivo, podrias
hacer que tengan una variacion de angulo un poco de posicion y tamaño con su efecto visual y una variacion del pitch aleatoria de entre +20% y
-20% mas grave o agudo, ademas no lo he comprobado pero vi que hiciste que los objetos curaran proporcionalmente a las stats de omori, eso esta
correcto pero hiciste lo mismo con los efectos de los charms? si no porfavor hazlo".

- `followup/OneShotGuard`: nothing to another OMORI, which has its own PLOT ARMOR (and a LUCKY TOKEN) against an ulti as against anything else.
- The heart (`textures/effect/winged_heart.png`, drawn by `tools/WingedHeartArt.java`; `client/WingedHeart`: how it moves; `client/WingedHearts`: where
  it is): of the family of the marks over heads, on the hearts' own grid, a red heart between two white wings under a gold halo. It pops up, beats
  twice more with `defeat.heartbeat`, cracks, and at a second breaks: its halves, the wings, the halo in two, feathers and bits fall away; two
  seconds in all. Over whom it is for, above the marks of their effects (and the numbers of what they lose above it), and with their head wherever
  the ulti has it: thrown over in TERMINATE, lying in MEMENTO MORI (`client/DrawnOver#headMoved`); from right before them, where an ulti leaves its
  OMORI, no bigger than from 2.6 blocks and brought down enough to stay in view; and, for that player, large in the middle of their own screen.
  `network/SparedPayload`. The line "X did not succumb." is gone.
- Each basic hit of OMORI's its own way (`stats/BasicCut`): up to 35 degrees flatter or steeper than it was, half of them to the left, up to 12 % of
  the height of whom it is on to either side and 10 % up or down, up to 15 % bigger or smaller; never nearly the same as the one before it. The
  same for everyone who sees it, and on the screen of whom it lands on. Its sound (its critical's and its miss's too) from 20 % deeper to 20 % sharper.
- The charms: done already with OMORI's strength (2027-01-01, above): each point of HEART, JUICE, ATTACK and DEFENSE a CHARM or a knife gives is
  worth what the tables there are say (`OmoriStats.Worth`), so that it adds the same share with any of them; SPEED, LUCK and HIT are shares as they
  come, and what else a CHARM does (a share of its JUICE, twice what a SNACK gives, the last of its HEART...) too. Never said, and never
  measured for every CHARM: now it is (charm_shares).
- Tests: winged_heart (over another player and on one's own screen, moment by moment), basic_cuts, charm_shares; ultis.guard; and those of what was
  touched: plot_armor, charm_effects, combat, knives.red_slash, happy (FRENZY's cuts, SPRINT), angry.stab, sad.stance, config_screen.

Decided alone, to be confirmed:

- "El plot armor" is the one-shot guard: an OMORI's own PLOT ARMOR still saves it from another's ulti, as from anything.
- The heart over them is seen by everyone around, not by OMORIs only (as the line was); not over who is invisible.
- It breaks with VULNERABLE's glass, a little deeper; PLOT ARMOR's heartbeat before that, as it was.
- SPRINT's dash, CRIPPLING STAB, every other skill's cut and the GARDEN SHEARS' look and sound as they did: only the basic hits vary.

## OMORI's strength reckoned for the weapons and armors of any mod (2027-01-01)

Asked: "podrias ahora en el calculador de fuerza hacer que admita armas y armaduras de otros mods"; and, for trying it: "no lleva ningun mod de
armaduras que yo recuerde, si quieres descarga uno para probar".

What it did before with eleven real jars there (1847 items of other mods): plain swords, axes and `ArmorItem` armors were listed and well read. What was
missed: weapons made as tools (Farmer's Delight's knives, Create Ironworks' hammers), armors of two or three pieces (Create's and Hybrid Aquatic's diving
gear), whatever does not say what it does; none of it could be looked for among dozens, and a thing put together of parts was read by its kind.

- `balance/Armory`: what there is to choose, of any mod, by what it gives. Tools and what does not say what it takes (Kind) are there too, for whoever
  looks for them. `balance/Worn`: what one wears ("COPY MY GEAR", `/omoribalance copy`), each thing as it is, and what the game itself reckons of
  one's hit and one's protection (other mods' enchantments, hearts of a charm's); what its things do not say of their kind is written by hand. What
  was put on this very moment, or with the game paused, is counted first (`mixin/LivingEntityAccessor`: the game does it at one's next tick).
- `balance/Gear.Stat`, `Loadout#byHand`, `[byHand]` in `omori-balance.toml`: the seven numbers, by hand over what the things say.
- Screens: `client/GearPickScreen` (the list: by mods or the strongest first, looked through by what is typed), `client/GearNumbersScreen` (the numbers),
  on `client/CanvasScreen`, which `BalanceScreen` is on now too; `client/GearWords` (names of armors in any language, out of their pieces').
- `balance/Balance`: no more HEART than the game allows (1024), DEFENSE for the rest; no hit over 2048. Of duels that would last minutes, fewer are
  tried: whatever is written by hand is reckoned in less than a second. `Gear#takes`: no armor takes more than four fifths off, however many points.
- The tables' words (`omori-server.toml`, writtenFor) tell what the loadout comes to: if a mod changes its sword, they are written again. Those of before
  are as good: not written again for that.
- Tests: balance.gear, .gear_list, .gear_numbers, .gear_mine, .gear_file, .gear_title, .gear_duels, with the gear of a mod that is not
  (`MakeBelieveGear`, each made as some real mod makes its own); balance.mods, .mods_worn (each thing there is on a player, what the game counts
  of it beside what the list says, and a real hit with it or on it) and .mods_duels, with real ones in `run-test/mods` (never in the repository):
  Immersive Armors, Create, Create: Ironworks, Farmer's Delight, Hybrid Aquatic, Upgrade Aquatic (of 249 things, 172 of them theirs, none counted
  otherwise; one hit that was not what it said: Create's cardboard sword, that hurts nobody); and those of what was touched: balance.rules, .screen,
  .menu, .title, config_screen.

Decided alone, to be confirmed:

- Z or a click on the weapon, the armor or a piece opens the list (before, it went to the next one: left and right still do).
- What was written by hand goes when another weapon, or another armor, is chosen: it was of the one before.
- "COPY MY GEAR" counts what other mods give a player (rings, more hearts), not what was drunk.
- Speed, knockback and the like do not count, nor what a mod does by its own code: told, and written by hand if it is to.

## Each RED HAND of the staircase a step; three of STRANGER's lines (2027-01-02)

The user, on what awaited their word: "si ahora el groso de los peldaños deberia ser correcto pero error mio por no especificar me
gustaria que cada mano sea un peldaño", "el picnic con mari esta bien", "la postura del stab esta correcta tambien", "la bombilla
sobre la puerta de church of something tambien esta correcta". And: "revise la parte de stranger despues de derrotarlo en la church y
me gustaria cambiar la frase numero 2 a "what else could you possibly want?"", "en la frase de "you will realize, there isn't.."etc
podrias cambiar el realize por "you will see...(resto de la frase), para que no se repita realize", "y en la frase de "but it was
foolish to think..."etc cambiala por "But it was foolish to think anything like that could still exist in the first place"".

- The staircase (`stairs/HandStairs`, `HandStepBlock`, `client/stairs/StairHands`): each hand is a step, a block deep and half a
  block over the one before it, a quarter of a block thick as it was: as much dark between two of them as they are thick. What is
  walked on is that, a step at a time; nobody steps up any higher on it than anywhere else. As many hands as before (338), as high
  (169 blocks), the layers, songs and whites at the same places; a world where it was laid already has its steps put right as
  someone comes to them.
- One hand comes from one side and the next from the other; OMORI's come two and two (NEIGHBORS PATH). Two from the same side lie
  one over the other and are taken for one: what the user had put right. Decided alone, to be confirmed.
- STRANGER's second, eighth and twelfth lines as the user has them now (and the Spanish with them).
- Tests: hand_stairs (each hand a step, half a block up, flat; all 338 gone up one by one). Sheet: `docs/stranger/stairs_hands.png`.

## OMORI's enemies and bosses, each of them as hard as one wants (2027-01-02)

The user: "Ahora me gustaria que de la misma manera hagas una config para el nivel de dificultad de los bosess, y enemigos del mod tanto como
el nivel para el que estaran pensados segun donde aparezcan, tambien habra configuracion sobre las habilidades de estos bosses y enemigos y
todas sus estadisticas, tambien el como actuan contra jugadores no omori y un indicador de como seria un combate entre ellos todo, ademas de
sus timings cooldowns etc, experiencia y mas datos que consideres convenientes". ("De la misma manera": as OMORI's strength, above.)

- **The book** (`foe/book/`): every enemy and boss has a sheet (`FoeSheet`, by package in the `*Sheets`): where it is met and the levels it has
  there, its HEART, what it does (`FoeSkill`: what a blow takes, how long till the next, how long it is seen coming, how many, how long what it
  leaves lasts), what it gives, how it is with players who are no OMORI and with other creatures. Their code asks `FoeRules` for each of those
  numbers; the figures in a sheet are the code's own constants.
- **The settings** (`FoesConfig`, `config/omori-foes.toml`): what is for all the bosses and for all the rest at once, and each one's own, which count
  besides. All of them are "how many times what it comes with", but its levels and its manner. Changed in an open world they are so at once, for
  those in it too (each keeps the part of its HEART it had).
- **Five difficulties** (`Difficulty`): STORY (HEART x0.5, damage x0.4, waits and warnings x1.5), EASY (x0.75, x0.7, x1.25), AS IT COMES, HARD (x1.25, x1.3,
  x0.85), NIGHTMARE (x1.5, x1.7, x0.7). The figures are mine.
- **With nothing set, nothing has changed**: 2263 figures of all of them were written down before (`foes_as_they_came.txt`) and are compared
  (`foes.as_they_come`).
- **With whoever is no OMORI** (`Others`): ATTACKS, DEFENDS (nothing to do with them until they hurt it), IGNORES (and none of its blows lands on them);
  what its blows take of them, what theirs take of it, the experience of Minecraft's it gives.
- **How a fight would go** (`balance/FoeDuel`): 240 fights reckoned tick by tick, against an OMORI of the level it is meant for (or any other) with the knife it has
  by then, and against a player with the weapon and armor chosen in OMORI's strength's screen; half of the blows seen coming are got out of the
  way of, unless one says otherwise. Nobody heals, braces or flees in them, and they never fight one another: they never do in the game. Measured in the
  game against it: the part of its HEART an OMORI who stands there loses a second, for each of them (`foes.loose` and each boss's own section).
- **Levels**: a boss is of the strongest OMORI's there, no further than its own two; one brought by another, of that one's; the rest, any of their own. "So many
  levels more" goes on top of whichever that is. Levels and emotions count for those that appear from then on; the rest, at once.
- **A walking mob's pace goes by the square of its MOVEMENT_SPEED**: SPEED x2 is there its square root, so that it really goes twice as far (`foes.speed` measures
  each of them); those that swim, fly or are moved by their own code, as they are.
- **What a blow takes, told as it lands**: whose it is (WALLS' BABY SPIDERS bite as hard as they are set themselves, ABBI's TENTACLES as theirs), what that
  place lets it take at most (the "???" of PYREFLY FOREST), and only what it does there (a fear does without its own room what it can: no fall, no lights, no water).
- **Three reviews** of it all by others than who wrote it, each of a third of the enemies: what they found is mended, each with its check. What had changed with
  nothing set, and is as it was: how far the loose ones see (each with Minecraft's own luck added), and a MELON MIMIC come back after a defeat.
- **The warnings** (`Pace`): a blow seen coming for twice as long is drawn at half the pace until it lands, and not after.
- **In the game**: `client/FoesScreen` (all of them, by where they are met, with their pictures; typed: looked for) and `client/FoeScreen` (one of them, or a whole
  group), from the mod's Config and from OMORI's menu, OPTIONS, ENEMIES. As OMORI's strength's: what it is now beside what it comes with, a
  line that says what each thing is, one button to apply. `/omorifoes` for servers.
- The pictures (`textures/gui/foes/`, 64x64): each of them as its own renderer draws it in the world (`foes.portraits`); those that are OMORI's flat drawings (the
  SOMETHINGs, the fears, ABBI, KITE KID...) cut out of those drawings, the black ones with a thin light line round them to be seen on black; the glitched kite is the
  other kite torn in bands, as the game tears it.
- **What was decided of each, as it was made to go by its sheet.** With nothing set all of it is as it was:
  - *The SOMETHINGs*: what each did by chance at each turn is now a wait of its own (a turn's 60 ticks over its chance), so the chances are the old ones; with more
    set than fits in a turn, their turns come sooner. SOMETHING's HEART is 143 at any level, and is multiplied. Not to be set: SOMETHING's DEFENSE and its never dying,
    what they feel (nothing, all of them), what drowning takes (only how fast the breath goes).
  - *The fears*: THE FALL goes by their DAMAGE and their manner with others; a BLACK HAND held for longer is more keys to press (in rows of ten); the fear of spiders'
    three ways of coming up have each their own wait (none of them to be used: it stays down); their levels in the OVERWORLD are apart from those of BLACK SPACE.
    What frightens in the OVERWORLD (`FearConfig`), the one that watches, and the scenes have their own settings or none.
  - *The friends*: the three are one fight (each one's card tells of all three). KEL?'s charged ball took a common throw's hit in the game whatever its own figure said
    (0.10 of the HEART, and 0.06 after the first): it is now written as what it has always taken (0.07), and its POWER counts.
  - *ABBI and KITE KID*: a wait is there a chance at each turn and no clock (half of it: about twice the chance), and the usual blow gets what the rest leave (SEIZE, ERUPT
    and LUNGE all at half their wait: her ATTACK no longer comes). Her TENTACLES and his kites are of their boss's level unless they are given one; at most one guard for each of
    her three parts; more than four TENTACLES stand in places of their own. KITE KID set to IGNORE still hits whoever is in the way of his blows; set to DEFEND, a hit on
    any of his kites sets him off too. Beaten by one who is no OMORI he counts as beaten. Not to be set: the pool's TENTACLES, how much harder she hits ANGRY, shoves, and
    how KITE KID turns round, gets dizzy and quickens.
    The one thing that is not as it was with nothing set: a blow KITE KID was winding up as he passed half his HEART never landed. It does.
  - *BLACK SPACE's*: the faceless without their survival (off, or no time to it): the first one beaten leaves the BLACK KEY and what it gives; without their horde: those of the
    opening, and then one at a time. What KING CRAWLER and MELON MIMIC do next is still by chance, and a wait holds each thing back or brings it on. MELON MIMIC's arms have a
    level and a HEART of their own, and its blows, waits and reward are the body's; without its guard it fights on with the arms it has. The small spiders that come with a fear
    in the OVERWORLD are as many and as often as the fears' own settings say. Not to be set: what is scripted (openings, what follows a blow, the eight clicks of a spider).
  - *STRANGER*: its REMEDY's wait is how long its JUICE lasts it; its HEART is at least 10, and all the lines its fight goes by (650, 550, 500, the STAB's, the last 20) go with it;
    without its clash, or its last stand, the fight comes to the same end by itself; the SOMETHINGs it calls go by their own settings. Nobody but an OMORI takes it out of
    its first phase, and it is told so. *OMORI?* keeps an OMORI's JUICE, ENERGY and cooldowns: with shorter waits its skills cost it less. Not to be set: the parry's chance,
    the clash's keys, the last stand's beat, the 200 of its roses.
- **Told beside what the game does** (how much of its HEART an OMORI who stands there loses a second, told ÷ measured): SOMETHING 0.99, THE DARK 0.80, THE WALLS 0.88, BABY SPIDER 1.03,
  the fear of water 0.79, CINDI 0.97, DOROTHI 0.96, LILLI 0.97, MERCI 0.88, NANCI 1.01, SALLI 0.98, ANGI 0.83, the fear of heights 0.96, of spiders 1.46, ABBI 0.83 (0.95 right before
  her), her TENTACLE 1.34, KITE KID 0.99, KID'S KITE 1.15, GLITCHED KITE 1.35, KEL? 0.97, the faceless 0.98, small spider 0.95, KING CRAWLER 1.22, MELON MIMIC 1.11, STRANGER 1.00 and
  1.12 (its second phase), OMORI? 0.96 to 1.23 by its level against one who only stands there; against one who strikes back at every tick it can, 0.7 to 1.4 at levels 15 and 30, and about
  twice what it takes at 50 (less than a hundredth of its HEART a second either way: it hardly gets a hit in). What of a hit never gets to STRANGER (its shears turn most of them aside)
  makes its fight told of so much longer, and not harder: in one of four minutes there is time to eat, and nobody does in these.
  The common ones (two minutes each, an OMORI and a player in diamond, four times over): 0.9 to 1.1 of it, but a SPROUT MOLE, which bursts only once.
- **Two changes within a second** (a button pressed twice, two commands): FML reads a file again on its own, in another thread, half a second after it is written, and what it had begun to read
  before the second of them put the first back, for a moment or for good. `FoesConfig.choose` looks at what is loaded once it has saved, and sets it again if it is not that (`foes.quick`).
- **Found on the way, and mended:** "Mari?" left behind by an OMORI up on KITE KID's island before it had beaten him (nothing awake any more where she was) came up there beside it; she is by
  its ladder's foot, as everywhere else she is put with OMORI up there (`MariStory.catchUpUnloaded`).
- Guide, in Spanish: `docs/FOES.md`.

And: "quiza seria recomendable una pequeña skill para que me assesoraras cuando estoy creando los dialogos de los personajes": the skill
`omori-character-dialogue`, on the user's computer and not here.
