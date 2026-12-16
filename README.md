# Monopoly

[![Build](https://github.com/ve1lchen/project-monopoly/actions/workflows/build.yml/badge.svg)](https://github.com/ve1lchen/project-monopoly/actions/workflows/build.yml)
[![Mutation Testing](https://github.com/ve1lchen/project-monopoly/actions/workflows/mutation-testing.yml/badge.svg)](https://github.com/ve1lchen/project-monopoly/actions/workflows/mutation-testing.yml)
[![Coverage Status](https://coveralls.io/repos/github/ve1lchen/project-monopoly/badge.svg?branch=main)](https://coveralls.io/github/ve1lchen/project-monopoly?branch=main)


A university Software Engineering project implementing Monopoly in Scala 3.
It includes console and Swing front ends, with shared command handling and game
state presentation. The Swing interface provides a main menu, player setup,
board, player status and game actions.

## Run

With a JDK and sbt installed:

```sh
sbt run
```

Running the application opens the Swing main menu and console player-selection
flow. Selecting players through either front end starts both game views.

| Command | Action |
|---|---|
| `1` | Roll dice and move the current player |
| `2` | Buy the current property if it is available and affordable |
| `3` | End the turn after rolling; a double keeps the same player |
| `4` | Undo the latest permitted command |
| `5` | Redo the latest undone command |
| `0` | Exit the console game view |

End-of-file also stops console input. The results screen is shown when the game
state is over; exiting only the console view does not stop the Swing view.

## Development Status

Player selection, menu/setup navigation, rolling, movement, property purchases,
turn changes, undo/redo, and board/player rendering are implemented across both
front ends. Rent, Start rewards, special-field actions, bankruptcy integration
and automatic game termination remain unfinished.

See [ARCHITECTURE.md](ARCHITECTURE.md) for component responsibilities, the turn
flow, integration contracts and known limitations.

## Tests

```sh
sbt test
sbt clean coverage test coverageReport
```

The HTML coverage report is written to
`target/scala-3.9.0/scoverage-report/index.html`.
