package view

import model.Player
import scala.concurrent.{Future, Promise}

object PlayerSelection:

  private var promise = Promise[Vector[Player]]()

  def result: Future[Vector[Player]] =
    promise.future

  def isCompleted: Boolean =
    promise.isCompleted

  def submit(players: Vector[Player]): Boolean =
    promise.trySuccess(players)

  def reset(): Unit =
    promise = Promise[Vector[Player]]()
