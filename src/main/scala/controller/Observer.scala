package controller

trait Observer:
  def update(): Unit

private[controller] trait Observable:
  private var observers: Vector[Observer] = Vector.empty

  def addObserver(observer: Observer): Unit =
    observers = observers :+ observer

  def removeObserver(observer: Observer): Unit =
    observers = observers.filterNot(_ == observer)

  protected def notifyObservers(): Unit =
    observers.foreach(_.update())
