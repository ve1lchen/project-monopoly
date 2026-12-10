package view

import model.GameSetup

import scala.concurrent.{ExecutionContext, Future}
import scala.io.StdIn.readLine

object ConsoleSetup:

  def start()(using ExecutionContext): Unit =
    Future {
      run()
    }

  def run(): Unit =
    var submitted = false

    while !submitted && !PlayerSelection.isCompleted do

      val count = Option(readLine("Enter players count: ")).flatMap(_.toIntOption)

      if !PlayerSelection.isCompleted then
        count match
          case Some(number) if GameSetup.isValidPLayerCount(number) =>

            val names = Vector.tabulate(number) { index =>
              readLine(s"Enter Player ${index + 1} name: ")
            }

            if !PlayerSelection.isCompleted then
              GameSetup.createPlayers(names) match
                case Right(players) =>
                  submitted = PlayerSelection.submit(players)

                case Left(error) =>
                  println(error)

          case _ =>
            println("Enter players count from 2 to 4.")
            