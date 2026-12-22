package model.setup

import model.data.Player

trait GameSetup:
  def isValidPLayerCount(count: Int): Boolean

  def createPlayers(names: Vector[String]): Either[String, Vector[Player]]

object GameSetup:
  def apply()(using gameSetup: GameSetup): GameSetup =
    gameSetup

  def default(using playerFactory: Player.Factory): GameSetup =
    impl.DefaultGameSetup()
