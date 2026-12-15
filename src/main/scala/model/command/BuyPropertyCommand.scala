package model.command

import model.{State, ResultStatus}
import model.ResultStatus.*

class BuyPropertyCommand extends SnapshotCommand:

  private var result: ResultStatus = Success

  override protected def perform(
      state: State
  ): Option[State] =

    state.buyProperty() match
      case Right(updatedState) =>
        result = Success
        Some(updatedState)

      case Left(status) =>
        result = status
        None

  def getResult: ResultStatus = result
