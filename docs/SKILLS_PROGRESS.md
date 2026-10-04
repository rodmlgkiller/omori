# Skills progress (autonomous work log)

Instructions from the user (2026-10-04), while away:
- Add OMORI's own skills from the original game, in order (by unlock level; special ones such as OBSERVE via `/skill grant`). Only OMORI's skills, no follow-ups.
- Stat-down effects (ATTACK / DEFENSE / SPEED DOWN): tiers like OMORI (-10%, -20%, -30%, max -30%), each application one tier more. MOCKED applies -30% ATTACK directly.
- Any open question: decide, and write it in `docs/REVISION.md` (needs the user's review).
- Test each skill only in its own test section (`scratchpad/runtest.sh <tag> <section>`); opening the Minecraft test client is allowed.
- One commit per skill (local, no push). Build with JDK 21 (`~/.jdks/ms-21.0.12.1`).
- Downloading OMORI sprites/GIFs/sounds from the OMORI wiki and the spriters-resource sound pack is allowed.

## Done
- SAD POEM, STAB, BREAD SLICE, MOCK, HACK AWAY, OBSERVE, LUCKY SLICE
- Stat-down system (effect/StatDowns, ATTACK/DEFENSE/SPEED DOWN) + MOCKED -30%
- TRICK (test section "trick")
- PAINFUL TRUTH (test section "painful_truth")
- SHUN (test section "shun")
- STARE (test section "stare")
- EXPLOIT (test section "exploit")
- FINAL STRIKE (test section "final_strike")
- RED HANDS, VERTIGO, CRIPPLE, SUFFOCATE (test section "omori_route")

## Next / in progress (paused by the user on 2026-10-04 after FINAL STRIKE)
Order (wiki Template:OMORI_Skills): level ones done;
remaining: GUARD (basic). Done since: CHARM effects, CLAMS, ENERGY, TOYS, SNACKS, creative tab. Raw GIFs/sounds downloaded to
scratchpad/omori_assets/new and omori_assets/snd (mono_*.ogg).
