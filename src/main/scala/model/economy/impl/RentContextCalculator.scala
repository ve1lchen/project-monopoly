package model.economy.impl

import model.board.{StationField, UtilityField}
import model.economy.RentContext
import model.state.State

/** Derives player-specific rent contents from property ownership.
  *
  * Counts stations and utilities for each owner instead of maintaining separate
  * mutable ownership counters.
  */
private[model] object RentContextCalculator:

  /** Aggregates ownership information by player identifier.
    *
    * Traverses the property map and resolves each filed through the board.
    *
    * Fields other than stations and utilities are ignored. Players without
    * relevant properties have no map entry.
    *
    * @param state
    *   the game state containing board and ownership data
    * @return
    *   ownership contexts indexed by player identifier
    */
  def createMap(state: State): Map[Int, RentContext] =
    state.propertyMap.foldLeft(Map.empty[Int, RentContext]):
      case (acc, (fieldId, playerId)) =>
        val current = acc.getOrElse(playerId, RentContext())

        state.board.get(fieldId) match
          case _: StationField =>
            acc.updated(
              playerId,
              current.copy(
                ownedStationsCount = current.ownedStationsCount + 1
              )
            )

          case _: UtilityField =>
            acc.updated(
              playerId,
              current.copy(
                ownedUtilitiesCount = current.ownedUtilitiesCount + 1
              )
            )

          case _ => acc
