package model.command

import model.{GameState, ResultStatus}
import model.ResultStatus.*

class BuyPropertyCommand extends SnapshotCommand:

  private var result: ResultStatus = Success

  override protected def perform(
                                  state: GameState
                                ): Option[GameState] =

    state.buyProperty() match
      case Right(updatedState) =>
        result = Success
        Some(updatedState)

      case Left(status) =>
        result = status
        None

  def getResult: ResultStatus = result
