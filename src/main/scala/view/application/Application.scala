package view.application

import scala.annotation.targetName
import controller.Controller
import controller.setup.SelectedPlayersHandle
import view.{GameUI, PlayerSelection}
import view.application.impl.GameApplication

trait Application:

  def start(): Unit

object Application:
  type Factory            = () => Application
  type SelectionUIFactory =
    (SelectedPlayersHandle => Unit, () => Unit) => Vector[
      PlayerSelection
    ]
  type GameUIFactory = Controller => Vector[GameUI]
  type GameFactory   = SelectedPlayersHandle => Controller

  @targetName("applyConfigured")
  def apply()(using
      selectionUIFactories: SelectionUIFactory,
      gameUIs: GameUIFactory,
      gameFactory: GameFactory
  ): Application =
    apply(selectionUIFactories, gameUIs)

  def apply(
      selectionUIFactories: SelectionUIFactory,
      gameUIs: GameUIFactory
  )(using gameFactory: GameFactory): Application =
    GameApplication(selectionUIFactories, gameUIs)(using gameFactory)
