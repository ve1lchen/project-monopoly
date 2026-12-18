package controller

/** Receives notifications from an observable component.
  *
  * Observers retrieve the updated data themselves after receiving a
  * notification (pull model).
  */
trait Observer:

  /** Calles when the observed component reports a change. */
  def update(): Unit

/** Provides observer registration and notification.
  *
  * Notifications are dispatched synchronously in registration order. Observer
  * registration is not independently synchronized.
  */
private[controller] trait Observable:
  private var observers: Vector[Observer] = Vector.empty

  /** Registers an observer to retrieve future notifications.
    *
    * Repeated registration of the same observer is allowed.
    */
  def addObserver(observer: Observer): Unit =
    observers = observers :+ observer

  /** Removes all registrations matching the supplied observer. */
  def removeObserver(observer: Observer): Unit =
    observers = observers.filterNot(_ == observer)

  /** Notifies all registered observers dsynnchronously.
    *
    * Each observer is responcible for retrieving updated data and scheduling
    * its own UI updates if neccessary.
    */
  protected def notifyObservers(): Unit =
    observers.foreach(_.update())
