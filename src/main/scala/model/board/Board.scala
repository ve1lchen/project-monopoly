package model.board

/** Represents an ordered non-empty circular game board.
  *
  * Provides position normalization, field lookup, and movement event collection
  * independently of the concrete board layout.
  */
trait Board:
  def size: Int = fields.length
  def fields: Vector[Field]

  /** Returns a field using circular position indexing */
  def get(position: Int): Field = fields(relativePosition(position))

  /** Returns a field by its absolute index without wrapping.
    *
    * Returns None if the index is outside the board.
    */
  def getAbsolute(position: Int): Option[Field] = fields.lift(position)

  /** Normalizes a position into the valid board index range, including negative
    * positions.
    */
  def relativePosition(position: Int): Int = Math.floorMod(position, size)

  /** Collects events encountered during the forward movement.
    *
    * Intermediate positions contribute OnPassField events. The destination
    * contributes an OnEnterField event if applicable.
    */
  def getEvents(oldPosition: Int, distance: Int): Vector[EventField] =
    val passedEvents =
      (1 until distance)
        .map(position => get(oldPosition + position))
        .collect { case event: OnPassField => event }
        .toVector

    get(oldPosition + distance) match
      case event: OnEnterField => passedEvents :+ event
      case _                   => passedEvents

  require(fields.nonEmpty, "A board cannot be empty.")

object Board:
  type Layout  = Vector[Field]
  type Factory = Layout => Board

  def apply(fields: Layout): Board =
    impl.GameBoard(fields)
