package view

import model.Player

trait PlayerSelection:
  def start(): Unit
  def stop(): Unit

type PlayersSelected = Vector[Player] => Unit
