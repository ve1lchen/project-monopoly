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

  override def start(): Unit =
    if running.compareAndSet(false, true) then
      val worker = new Thread(
        () => run(),
        "Monopoly-Player-Selection"
      )

      worker.setDaemon(true)
      worker.start()

  override def stop(): Unit =
    running.set(false)

  private def run(): Unit =
    try
      selectPlayers().foreach { players =>
        if running.compareAndSet(true, false) then
          onPlayersSelected(players)
      }
    finally
      running.set(false)

  private def selectPlayers(): Option[Vector[Player]] =
    readPlayerCount().flatMap { count =>
      val names = Vector.tabulate(count) { index =>
        readLine(s"Enter Player ${index + 1} name: ")
      }

      if running.get() then
        GameSetup.createPlayers(names) match
          case Right(players) => Some(players)
          case Left(error) =>
            println(error)
            None
      else
        None
    }

  private def readPlayerCount(): Option[Int] =
    while running.get() do
      val count = Try(
        readLine("Enter players count: ").toInt
      ).toOption

      count match
        case Some(number) if GameSetup.isValidPLayerCount(number) =>
          return Some(number)

        case _ =>
          println("Enter players count from 2 to 4.")

    None
