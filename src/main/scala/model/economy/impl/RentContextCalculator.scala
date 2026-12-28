package model.economy.impl

import model.board.{StationField, UtilityField}
import model.economy.RentContext
import model.state.State

private[economy] object RentContextCalculator:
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
