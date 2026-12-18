package view.application

import controller.Controller
import model.data.Player
import model.dice.Dice
import model.undo.UndoHistory
import view.{GameUI, PlayerSelection}
import view.application.impl.GameApplication

trait Application:

  def start(): Unit

object Application:
  def apply(
      selectionUIFactories: (Vector[Player] => Unit, () => Unit) => Vector[
        PlayerSelection
      ],
      gameUIs: Controller => Vector[GameUI]
  )(using
      dice: Dice,
      undoHistoryFactory: () => UndoHistory
  ): Application =
    GameApplication(selectionUIFactories, gameUIs)(using
      dice,
      undoHistoryFactory
    )
