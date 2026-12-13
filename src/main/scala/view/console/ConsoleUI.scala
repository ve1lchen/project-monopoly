package view.console

import controller.Controller
import view.{CommandHandler, GamePresenter, GameUI}

import scala.io.StdIn.readLine

final class ConsoleUI(controller: Controller) extends GameUI:

  private val renderer = ConsoleRenderer

  private val presenter =
    GamePresenter(controller, Seq(renderer), task => task())

  private val commandHandler =
    CommandHandler(controller)

  @volatile
  private var running = false

  private var consoleThread: Option[Thread] = None

  override def start(): Unit =
    if !running then
      running = true
      presenter.start()

      val thread = new Thread(
        () => run(),
        "Monopoly-Console"
      )

      consoleThread = Some(thread)
      thread.start()

  override def stop(): Unit =
    running = false
    consoleThread.foreach(_.interrupt())
    presenter.stop()

  private def run(): Unit =
    try
      while running && !controller.getState.isGameOver do
        readLine(">> ") match
          case null =>
            running = false

          case input =>
            input.trim match
              case "0" =>
                running = false

              case other =>
                ConsoleCommandParser.parse(other) match
                  case Some(command) =>
                    commandHandler.execute(command)

                  case None =>
                    renderer.render(controller.getViewState)

    finally
      if controller.getState.isGameOver then
        renderer.renderResults(controller.getViewState)

      presenter.stop()
      running = false
