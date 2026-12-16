package model.data

trait Player:
  def name: String
  def money: Int
  def position: Int
  def inJail: Boolean
  def onVacation: Boolean
  def isBankrupt: Boolean
  def id: Int

  def pay(amount: Int): Player
  def receive(amount: Int): Player
  def changePosition(newPosition: Int): Player

object Player:
  def apply(
      name: String,
      money: Int = 1500,
      position: Int = 0,
      inJail: Boolean = false,
      onVacation: Boolean = false,
      isBankrupt: Boolean = false,
      id: Int = -1
  ): Player =
    GamePlayer(name, money, position, inJail, onVacation, isBankrupt, id)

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
