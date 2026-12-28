package controller.setup

import model.data.Player

trait PlayerSetup:
  def isValidPlayerCount(count: Int): Boolean

  def createPlayers(
      names: Vector[String]
  ): Either[String, SelectedPlayersHandle]

final class SelectedPlayersHandle private[setup] (
    private[setup] val players: Vector[Player]
)

object SelectedPlayersHandle:
  def fromModelPlayers(players: Vector[Player]): SelectedPlayersHandle =
    new SelectedPlayersHandle(players)

  def toModelPlayers(selectedPlayers: SelectedPlayersHandle): Vector[Player] =
    selectedPlayers.players

object PlayerSetup:
  def apply()(using playerFactory: Player.Factory): PlayerSetup =
    impl.DefaultPlayerSetup()
