package view

import model.Player
import scala.concurrent.{Future, Promise}

object PlayerSelection:

  private val promise = Promise[Vector[Player]]()

  def result: Future[Vector[Player]] =
    promise.future

  def isCompleted: Boolean =
    promise.isCompleted

  def submit(players: Vector[Player]): Boolean =
    promise.trySuccess(players)
