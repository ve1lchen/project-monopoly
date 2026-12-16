package model.command

import model.data.ResultStatus
import model.data.ResultStatus.*
import model.state.State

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
