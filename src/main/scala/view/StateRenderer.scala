package view

import controller.ViewState

private[view] trait StateRenderer:
  def render(viewState: ViewState): Unit
