package view.console.selection

import model.{GameSetup, Player}
import view.{ManagedLifecycle, PlayerSelection}

import java.util.concurrent.atomic.AtomicBoolean
import scala.annotation.tailrec
import scala.io.StdIn.readLine
import scala.util.Try

final class ConsolePlayerSelection(
                                    onPlayersSelected: Vector[Player] => Unit,
                                    readInput: String => String = prompt => readLine(prompt),
                                    createPlayers: Vector[String] => Either[String, Vector[Player]] =
                                      names => GameSetup.createPlayers(names)
                                  ) extends ManagedLifecycle with PlayerSelection:

  private val running = new AtomicBoolean(false)
  private var selectionThread: Option[Thread] = None

  override protected def doStart(): Unit =
    running.set(true)

    val worker = new Thread(
      () => run(),
      "Monopoly-Player-Selection"
    )

    worker.setDaemon(true)
    selectionThread = Some(worker)
    worker.start()

  override protected def doStop(): Unit =
    running.set(false)

  private[selection] def awaitTermination(): Unit =
    selectionThread.foreach(_.join())

  private def run(): Unit =
    try
      selectPlayers() match
        case Some(players) =>
          if running.compareAndSet(true, false) then
            onPlayersSelected(players)

        case None => ()
    finally
      running.set(false)

  private def selectPlayers(): Option[Vector[Player]] =
    readPlayerCount() match
      case Some(count) =>
        readPlayerNames(count) match
          case Some(names) if running.get() =>
            createPlayers(names) match
              case Right(players) =>
                Some(players)

              case Left(error) =>
                if running.get() then
                  println(error)
                None

          case _ =>
            None

      case None =>
        None

  @tailrec
  private def readPlayerCount(): Option[Int] =
    if !running.get() then
      None
    else
      val input = readInput("Enter players count: ")

      if !running.get() || input == null then
        None
      else
        Try(input.toInt).toOption match
          case Some(number) if GameSetup.isValidPLayerCount(number) =>
            Some(number)

          case _ =>
            if running.get() then
              println("Enter players count from 2 to 4.")

            readPlayerCount()

  private def readPlayerNames(count: Int): Option[Vector[String]] =
    val names = Vector.newBuilder[String]

    var index = 0
    var cancelled = false

    while index < count && !cancelled && running.get() do
      val name = readInput(s"Enter Player ${index + 1} name: ")

      if !running.get() || name == null then
        cancelled = true
      else
        names += name
        index += 1

    if cancelled || !running.get() then None
    else Some(names.result())
