# Monopoly

**A local multiplayer Monopoly game built in Scala 3 for a university Software Engineering project.**

[![Build](https://github.com/ve1lchen/project-monopoly/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/ve1lchen/project-monopoly/actions/workflows/build.yml)
[![Coverage Status](https://coveralls.io/repos/github/ve1lchen/project-monopoly/badge.svg?branch=main)](https://coveralls.io/github/ve1lchen/project-monopoly?branch=main)
[![Mutation Testing](https://github.com/ve1lchen/project-monopoly/actions/workflows/mutation-testing.yml/badge.svg)](https://github.com/ve1lchen/project-monopoly/actions/workflows/mutation-testing.yml)
![Scala 3](https://img.shields.io/badge/Scala-3.9.0-DC322F?logo=scala&logoColor=white)
![sbt](https://img.shields.io/badge/sbt-1.12.9-339933)
![Java](https://img.shields.io/badge/JDK-17%2B-ED8B00?logo=openjdk&logoColor=white)

[Quick start](#quick-start) · [Gameplay](#gameplay) · [Project status](#project-status) · [Architecture](ARCHITECTURE.md) · [Testing](#testing)

## Overview

Play with **2–4 players on one computer**, using either the terminal or the graphical Swing interface. Both interfaces are active at the same time and operate on the same game session: roll in one, buy a property in the other, and both display the updated state.

The project focuses on modular software design: replaceable component factories, immutable model snapshots, command-based actions, observer-driven presentation and independently testable game rules.

## Quick start

Requirements: a JDK (Java 17 is used in CI), [sbt](https://www.scala-sbt.org/) and a graphical desktop environment.

```sh
git clone https://github.com/ve1lchen/project-monopoly.git
cd project-monopoly
sbt run
```

1. Choose the number of players and enter their names in the Swing setup or terminal.
2. Start the game; both gameplay views share the same controller.
3. Roll, buy an available property and end the turn using either interface.

The application begins with a Swing main menu and console player selection. Each player starts with 1,500 in-game money.

## Gameplay

The Swing board shows the current player, balances, property prices, ownership and player markers. The available action buttons follow the current game state.

| Console key | Action |
|:---:|---|
| `1` | Roll two dice and move |
| `2` | Buy the current available property |
| `3` | End the turn; doubles allow another roll for the same non-bankrupt player |
| `4` | Undo the latest permitted action |
| `5` | Redo the latest undone action |
| `0` | Exit the console view |

The terminal shows available actions dynamically; end-of-file also stops console input.

> **Undo and redo:** property purchases and turn changes can be restored using state snapshots. A successful dice roll is a history barrier: it cannot be undone to reroll for a more favorable result.

## Project status

| Feature | Status |
|---|---|
| Player setup, standard 40-field board, movement and turn handling | Implemented |
| Synchronized console and Swing gameplay | Implemented |
| Property purchases and ownership | Implemented |
| Street, station and utility rent calculation | Implemented |
| Start rewards, taxes and Go To Jail movement | Implemented |
| Bankruptcy, property redistribution and game-over detection | Implemented in the model |
| Undo / redo with snapshot-based history | Implemented |
| Replaceable board, dice, event handler, controller and UI factories | Implemented |
| Game-over presentation | Partial — console results; Swing results flow still missing |
| Chance and Community Chest cards | Pending — field handlers are placeholders |
| Complete jail rules, three consecutive doubles and property development actions | Pending |

This is a working student implementation, not a complete reproduction of every official Monopoly rule. See [known limitations](ARCHITECTURE.md#known-limitations-and-next-steps) for the precise remaining scope.

## Architecture

The composition root configures gameplay dependencies and launches a shared controller. Both front ends dispatch commands through the same public controller contract and render its observable state.

```mermaid
flowchart LR
    Config["DefaultConfiguration"] --> App["Application / GameLauncher"]
    App --> Controller["Controller"]
    Console["Console UI"] --> Controller
    Swing["Swing UI"] --> Controller
    Controller --> Commands["Model commands / UndoHistory"]
    Commands --> State["State / Board / Turn rules"]
    State --> Events["Event handlers / Economy"]
    Controller -. "ViewState update" .-> Console
    Controller -. "ViewState update" .-> Swing
```

The [architecture document](ARCHITECTURE.md) describes the component boundaries, dependency injection, action flow, event processing, undo/redo and testing strategy in detail. Inline API documentation can also be generated with `sbt doc`.

## Testing

```sh
sbt test
sbt clean coverage test coverageReport
sbt doc
```

On headless Linux, use `xvfb-run -a sbt test` for the Swing tests.

- **Tests:** ScalaTest and ScalaMock; deterministic dice, controller and model tests, lifecycle and both UI adapters.
- **Coverage:** scoverage report at `target/scala-3.9.0/scoverage-report/index.html`.
- **Continuous integration:** GitHub Actions uses JDK 17, Xvfb, coverage, Coveralls and SonarQube scanning on pushes to `main` and pull requests.
- **Mutation testing:** run `sbt stryker`, or trigger the [Mutation Testing workflow](https://github.com/ve1lchen/project-monopoly/actions/workflows/mutation-testing.yml) manually.

The [latest verified main build](https://github.com/ve1lchen/project-monopoly/actions/runs/50553697412) at the time of this documentation update passed all **414 tests**. Coverage and mutation-testing badges link to their respective live reports; test coverage does not establish that every Monopoly rule has been implemented.
