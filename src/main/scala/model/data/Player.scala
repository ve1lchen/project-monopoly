package model.data

/** Represents an immutable player record.
  *
  * Player operations return updated records without modifying the original
  * player.
  *
  * Game-level validation, ownership, and bankruptcy handling are the
  * responsibilities of the game state.
  */
trait Player:
  def name: String
  def money: Int
  def position: Int
  def inJail: Boolean
  def onVacation: Boolean
  def isBankrupt: Boolean

  /** Player identifier, independent of the player's vector index. */
  def id: Int

  /** Subtracts a positive amount from the player's balance.
    *
    * Does not validate available funds or handle bankruptcy. Non-positive
    * amounts leave the player unchanged.
    */
  def pay(amount: Int): Player

  /** Adds a positive amount to the player's balance. Non-positive amounts leave
    * the Player unchanged.
    */
  def receive(amount: Int): Player

  /** Returns a player at the supplied position.
    *
    * Board boundaries and movement events are handled externally.
    */
  def changePosition(newPosition: Int): Player

/** Factory for creating immutable player records. */
object Player:

  /** Function type for injecting player creation into other components. */
  type Factory = (String, Int, Int, Boolean, Boolean, Boolean, Int) => Player

  /** Creates a player with the supplied initial attributes.
    *
    * By default, the player starts with 1500 money units, at position zero and
    * without an assigned identifier.
    */
  def apply(
      name: String,
      money: Int = 1500,
      position: Int = 0,
      inJail: Boolean = false,
      onVacation: Boolean = false,
      isBankrupt: Boolean = false,
      id: Int = -1
  ): Player =
    impl.GamePlayer(name, money, position, inJail, onVacation, isBankrupt, id)
