package model.events.impl

import model.board.{Field, GoToJailField, JailField}
import model.data.Player
import model.events.EventHandler
import model.state.State

private[events] class GoToJailHandler extends EventHandler:
  override def handle(
      event: Field,
      state: State
  ): Option[State] =

    event match
      case GoToJailField =>
        val player = state.getCurrentPlayer
        Some(
          state.updatePlayer(
            Player(
              name = player.name,
              money = player.money,
              inJail = true,
              onVacation = player.onVacation,
              isBankrupt = player.isBankrupt,
              position = state.board.fields.indexOf(JailField),
              id = player.id
            )
          )
        )

      case _ => None
