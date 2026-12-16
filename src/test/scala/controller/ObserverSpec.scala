package controller

import controller.Observer
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import scala.collection.mutable.ArrayBuffer

class ObserverSpec extends AnyWordSpec with Matchers:

  private class TestObservable extends Observable:
    def publish(): Unit = notifyObservers()

  "Observable" should:
    "notify all observers except the one that was removed" in:
      val observable = TestObservable()
      val notified   = ArrayBuffer.empty[String]
      val first      = new Observer:
        override def update(): Unit = notified += "first"
      val removed = new Observer:
        override def update(): Unit = notified += "removed"
      val last = new Observer:
        override def update(): Unit = notified += "last"

      observable.addObserver(first)
      observable.addObserver(removed)
      observable.addObserver(last)
      observable.removeObserver(removed)
      observable.publish()

      notified.toVector shouldBe Vector("first", "last")
