package model.board.impl

import model.board.{Board, Field}

private[board] case class GameBoard(fields: Vector[Field]) extends Board
