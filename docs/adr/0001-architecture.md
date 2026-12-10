# ADR 0001: Kotlin Multiplatform with a pure game engine

Date: 2026-12-10 · Status: accepted

## Context
The same game must run offline on one phone, on a server for many devices and in a browser.

## Decision
- Game rules are pure state machines in common Kotlin (`GameDefinition`). No I/O; randomness is seeded,
  so seed + action log replays a game.
- UI talks only to `GameSession`, never to the raw state, so local and remote play look the same.
- Games report abstract `Consequence`s; the party profile turns them into sips or points.
- House rules are declared in a `RuleSchema`; the editor UI is generated from it.
- Texts are chosen by an explicit per-player language, not by the system locale.

## Consequences
- `core` and `games` modules target JVM and Wasm and must stay free of platform APIs.
- Rule values are integers for now (toggles and choices). Free-text house rules (e.g. for card games)
  need a richer value type later.
