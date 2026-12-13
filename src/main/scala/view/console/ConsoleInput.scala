package view.console

import controller.Controller
import view.*

import scala.io.StdIn.readLine

final class ConsoleInput(
                          controller: Controller,
                          onFinished: () => Unit,
                          readInput: () => String = () => readLine(">> ")
                        ) extends ManagedLifecycle:

  private val commandHandler = CommandHandler(controller)

  @volatile
  private var running = false

  private var consoleThread: Option[Thread] = None

  override protected def doStart(): Unit =
    running = true

    val thread = new Thread(
      () => run(),
      "Monopoly-Console"
    )

    consoleThread = Some(thread)
    thread.start()

  override protected def doStop(): Unit =
    running = false

    consoleThread.foreach: thread =>
      if thread != Thread.currentThread() then
        thread.interrupt()

  private def run(): Unit =
    try
      while running && !controller.getState.isGameOver do
        readInput() match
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

    catch
      case _: InterruptedException => ()

    finally
      running = false
      onFinished()

  private[console] def awaitTermination(): Unit =
    consoleThread.foreach(_.join())
    
