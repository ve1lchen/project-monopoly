package model.setup.impl

import model.data.Player
import model.setup.GameSetup

private[setup] class DefaultGameSetup(using playerFactory: Player.Factory)
    extends GameSetup:
  def isValidPLayerCount(count: Int): Boolean =
    count >= 2 && count <= 4

  def createPlayers(names: Vector[String]): Either[String, Vector[Player]] =
    if !isValidPLayerCount(names.size) then
      Left("Players count must be from 2 to 4.")
    else if names.exists(_.trim.isEmpty) then
      Left("Player names must not be empty.")
    else
      Right(
        names.zipWithIndex.map { case (name, id) =>
          playerFactory(name, 1500, 0, false, false, false, id)
        }
      )
