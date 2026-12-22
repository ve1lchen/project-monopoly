package view.console.gameplay

import controller.Controller
import view.*
import view.console.gameplay.impl.{ConsoleInput, ConsoleRenderer}
import view.impl.{CompositeRenderer, GamePresenter, PresentedGameUI}

final class ConsoleUI(
    controller: Controller
)(using
    consoleInputReader: ConsoleInputReader,
    scheduler: ConsolePresenterScheduler
) extends PresentedGameUI(
      new GamePresenter(
        controller,
        new CompositeRenderer(Seq(ConsoleRenderer)),
        scheduler
      )
    ):

  private val input = new ConsoleInput(
    controller,
    CommandHandler(controller),
    () => inputFinished(),
    () => consoleInputReader.read()
  )

  override protected def frontendLifecycle: Lifecycle = input

  private def inputFinished(): Unit =
    if controller.getState.isGameOver then
      ConsoleRenderer.renderResults(controller.getViewState)

    stop()

  private[gameplay] def awaitInputTermination(): Unit =
    input.awaitTermination()
