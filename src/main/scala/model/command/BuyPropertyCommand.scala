package model.command

import model.data.ResultStatus
import model.data.ResultStatus.*
import model.state.State

/** Attempts to purchase the active player's current field.
  *
  * Stores the purchase outcome separately from the resulting state so that the
  * controller can report specific failures.
  *
  * Successful state-changing purchases participate in snapshot-based undo and
  * redo
  */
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

  /** Returns the purchase outcome from the latest execution.
    *
    * Before execution, the result has its initial Success value
    */
  def getResult: ResultStatus = result
