package view.console

import controller.Controller
import view.*

import scala.io.StdIn.readLine

final class ConsoleUI(
                       controller: Controller
                     ) extends PresentedGameUI(
  GamePresenter(controller, ConsoleRenderer)
):

  private val renderer = ConsoleRenderer

  private val commandHandler = CommandHandler(controller)

  @volatile
  private var running = false

  private var consoleThread: Option[Thread] = None

  override protected def initialize(): Unit =
    running = true

    val thread = new Thread(
      () => run(),
      "Monopoly-Console"
    )

    consoleThread = Some(thread)
    thread.start()

  override protected def shutdown(): Unit =
    running = false

    consoleThread.foreach: thread =>
      if thread != Thread.currentThread() then
        thread.interrupt()

    consoleThread = None

  private def run(): Unit =
    try
      while running && !controller.getState.isGameOver do
        readLine(">> ") match
          case null =>
            running = false

          case "" =>
            ()

          case input =>
            input.trim match
              case "0" =>
                running = false

              case other =>
                ConsoleCommandParser.parse(other) match
                  case Some(command) =>
                    commandHandler.execute(command)

                  case None => ()

    finally
      if controller.getState.isGameOver then
        renderer.renderResults(controller.getViewState)

      stop()
