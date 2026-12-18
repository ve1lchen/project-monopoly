package controller

import controller.Observer
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class ObserverSpec extends AnyWordSpec with Matchers with MockFactory:

  private class TestObservable extends Observable:
    def publish(): Unit = notifyObservers()

  "Observable" should:
    "notify all observers except the one that was removed" in:
      val observable = TestObservable()
      val first      = mock[Observer]
      val removed    = mock[Observer]
      val last       = mock[Observer]

      (() => first.update()).expects().once()
      (() => removed.update()).expects().never()
      (() => last.update()).expects().once()

      observable.addObserver(first)
      observable.addObserver(removed)
      observable.addObserver(last)
      observable.removeObserver(removed)
      observable.publish()
