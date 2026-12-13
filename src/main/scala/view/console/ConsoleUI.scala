package view.console

import controller.Controller
import view.*

final class ConsoleUI(
                       controller: Controller
                     ) extends PresentedGameUI(
  GamePresenter(controller, ConsoleRenderer)
):

  private val renderer = ConsoleRenderer
  private val input = ConsoleInput(controller, () => inputFinished())

  override protected def initialize(): Unit =
    input.start()

  override protected def shutdown(): Unit =
    input.stop()

  private def inputFinished(): Unit =
    if controller.getState.isGameOver then
      renderer.renderResults(controller.getViewState)

    stop()

  private[console] def awaitInputTermination(): Unit =
    input.awaitTermination()
