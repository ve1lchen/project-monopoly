package view

import controller.viewstate.ViewState

private[view] trait StateRenderer:
  def render(viewState: ViewState): Unit
