package view.console.gameplay

import controller.Controller
import view.*
import view.console.gameplay.impl.{ConsoleInput, ConsoleRenderer}
import view.impl.{GamePresenter, PresentedGameUI}

final class ConsoleUI(
    controller: Controller
) extends PresentedGameUI(
      GamePresenter(controller, ConsoleRenderer)
    ):

  private val renderer = ConsoleRenderer
  private val input    = ConsoleInput(
    controller,
    CommandHandler(controller),
    () => inputFinished()
  )

  override protected def frontendLifecycle: Lifecycle = input

  private def inputFinished(): Unit =
    if controller.getState.isGameOver then
      renderer.renderResults(controller.getViewState)

    stop()

  private[gameplay] def awaitInputTermination(): Unit =
    input.awaitTermination()
