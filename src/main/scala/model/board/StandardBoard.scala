package model.board

object StandardBoard extends Board:
  private lazy val implementation = impl.StandardBoard

  override def fields: Vector[Field] = implementation.fields
