package controller.setup.impl

import controller.setup.{PlayerSetup, SelectedPlayersHandle}
import model.data.Player

private[setup] class DefaultPlayerSetup(using
    playerFactory: Player.Factory
) extends PlayerSetup:
  override def isValidPlayerCount(count: Int): Boolean =
    count >= 2 && count <= 4

  override def createPlayers(
      names: Vector[String]
  ): Either[String, SelectedPlayersHandle] =
    if !isValidPlayerCount(names.size) then
      Left("Players count must be from 2 to 4.")
    else if names.exists(_.trim.isEmpty) then
      Left("Player names must not be empty.")
    else
      Right(
        SelectedPlayersHandle.fromModelPlayers(
          names.zipWithIndex.map { case (name, id) =>
            playerFactory(name, 1500, 0, false, false, false, id)
          }
        )
      )
