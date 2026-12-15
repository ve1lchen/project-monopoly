package model.events

import model.{Field, State, GoToJailField, JailField}

class GoToJailHandler extends EventHandler:
  override def handle(
      event: Field,
      state: State
  ): Option[State] =

    event match
      case GoToJailField =>
        Some(
          state.updatePlayer(
            state.getCurrentPlayer.copy(
              inJail = true,
              position = state.board.fields.indexOf(JailField)
            )
          )
        )

      case _ => None
