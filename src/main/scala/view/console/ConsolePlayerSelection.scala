package view.console

import model.{GameSetup, Player}
import view.PlayerSelection

import java.util.concurrent.atomic.AtomicBoolean
import scala.io.StdIn.readLine
import scala.util.Try

final class ConsolePlayerSelection(
                                    onPlayersSelected: Vector[Player] => Unit
                                  ) extends PlayerSelection:

  private val running = new AtomicBoolean(false)

  private var thread: Option[Thread] = None

  override def start(): Unit =
    if running.compareAndSet(false, true) then
      val worker = new Thread(
        () => run(),
        "Monopoly-Player-Selection"
      )

      worker.setDaemon(true)
      thread = Some(worker)
      worker.start()

  override def stop(): Unit =
    running.set(false)
    thread.foreach(_.interrupt())
    thread = None

  private def run(): Unit =
    while running.get() do

      val count = Try(
        readLine("Enter players count: ").toInt
      )

      count match

        case scala.util.Success(number)
          if GameSetup.isValidPLayerCount(number) =>

          val names = Vector.tabulate(number) { index =>
            readLine(s"Enter Player ${index + 1} name: ")
          }

          if running.get() then
            GameSetup.createPlayers(names) match
              case Right(players) =>
                running.set(false)
                onPlayersSelected(players)

              case Left(error) =>
                println(error)

        case _ =>
          println("Enter players count from 2 to 4.")
