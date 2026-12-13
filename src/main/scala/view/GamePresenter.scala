package view

import controller.{Controller, Observer}

final class GamePresenter(
                           controller: Controller,
                           renderers: Seq[StateRenderer],
                           schedule: (() => Unit) => Unit
                         ) extends Observer:

  @volatile
  private var running = false

  private def refresh(): Unit =
    if running then
      val viewState = controller.getViewState
      renderers.foreach(_.render(viewState))

  override def update(): Unit =
    schedule(() => refresh())

  def start(): Unit =
    if !running then
      running = true
      controller.addObserver(this)
      update()

  def stop(): Unit =
    if running then
      running = false
      controller.removeObserver(this)
      