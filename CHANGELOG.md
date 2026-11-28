# Changelog

## 1.0.1

- Fixed a crash on startup while creating the config file (NullPointerException in the choice options). The game now starts with a fresh config.

## 1.0.0

First release.

- HBM bridge with two modes. `MIRROR` keeps both simulations and links them around players, `NR_ONLY` lets Nuclear Radiation do all the radiation work and switches HBM's own simulation off.
- HBM elements Nuclear Radiation does not know (Tc-99, Xe-135, Au-198, Pb-209, At-209, Ra-226, Ac-227, Schrabidium, Ghiorsium, Balefire) are added to it. They are added again after every datapack reload.
- HBM items get a Nuclear Radiation binding in `NR_ONLY` mode, using HBM's own hazard value.
- NTM Space Continuum support: radiation scale for its dimensions and the extra elements Cm-242, Cm-244, Es-253, Es-255.
- Mekanism: the radiation Nuclear Radiation measures on an entity now shows in Mekanism's Geiger counter, Dosimeter and HUD. Mekanism's own damage can be skipped so a player is not hurt twice (issue #24 of Nuclear Radiation).
- Nuclear Radiation optimisations: cap on the entity scan radius, throttled mutation checks, entity filter by mod id or by entity tag.
- Every module checks its target before it starts: mod installed, version policy, native compat of the original mod, mixin target methods, reflection lookups, runtime handshake. A module that fails any of it turns itself off, and so does one that keeps throwing errors.
- `/nrc status`, `/nrc reenable <module>`, `/nrc radstatus`.
- YACL config screen, NeoForge's own screen when YACL is missing.
