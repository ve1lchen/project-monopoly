package view

import controller.ViewState

final class RecordingStateRenderer extends StateRenderer:
  private var rendered = Vector.empty[ViewState]

  def states: Vector[ViewState] = rendered

  override def render(viewState: ViewState): Unit =
    rendered :+= viewState
