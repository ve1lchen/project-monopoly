package model.data.impl

import model.data.Player

/** Internal immutable implementation of the player contract. */
private[data] case class GamePlayer(
    name: String,
    money: Int = 1500,
    position: Int = 0,
    inJail: Boolean = false,
    onVacation: Boolean = false,
    isBankrupt: Boolean = false,
    id: Int = -1
) extends Player:
  def pay(amount: Int): Player =
    if amount > 0 then copy(money = money - amount)
    else this

  def receive(amount: Int): Player =
    if amount > 0 then copy(money = money + amount)
    else this

  def changePosition(newPosition: Int): Player =
    copy(position = newPosition)
