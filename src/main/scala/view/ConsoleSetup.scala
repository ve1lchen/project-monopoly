package view

import model.{GameSetup, Player}

import scala.concurrent.{Future, ExecutionContext}
import scala.io.StdIn.readLine
import scala.util.{Try, Success}

object ConsoleSetup:

  def start()(using ExecutionContext): Unit =
    Future {
      run()
    }

  def run(
           isCompleted: () => Boolean = () => PlayerSelection.isCompleted,
           submit: Vector[Player] => Boolean = players =>
             PlayerSelection.submit(players)
         ): Unit =
    var submitted = false

    while !submitted && !isCompleted() do
      val count = Try(readLine("Enter players count: ").toInt)

      if !isCompleted() then
        count match
          case Success(number) if GameSetup.isValidPLayerCount(number) =>
            val names = Vector.tabulate(number) { index =>
              readLine(s"Enter Player ${index + 1} name: ")
            }

            if !isCompleted() then
              GameSetup.createPlayers(names) match
                case Right(players) =>
                  submitted = submit(players)

                case Left(error) =>
                  println(error)

          case _ =>
            println("Enter players count from 2 to 4.")