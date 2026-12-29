package view.console.gameplay

import controller.Controller
import view.*
import view.console.gameplay.impl.{ConsoleInput, ConsoleRenderer}

final class ConsoleUI(
    controller: Controller
)(using
    consoleInputReader: ConsoleInputReader,
    scheduler: ConsolePresenterScheduler
) extends GameUI:

  private val input = new ConsoleInput(
    controller,
    CommandHandler(controller),
    () => inputFinished(),
    () => consoleInputReader.read()
  )

  private lazy val presentation =
    GamePresentation(controller, Seq(ConsoleRenderer), scheduler, input)

  override def start(): Unit = presentation.start()

  override def stop(): Unit = presentation.stop()

  private def inputFinished(): Unit =
    if controller.isGameOver then
      ConsoleRenderer.renderResults(controller.getViewState)

    stop()

  private[gameplay] def awaitInputTermination(): Unit =
    input.awaitTermination()
