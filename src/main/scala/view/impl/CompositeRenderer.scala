package view.impl

import controller.ViewState
import view.StateRenderer

final private[view] class CompositeRenderer(
    renderers: Seq[StateRenderer]
) extends StateRenderer:

  override def render(state: ViewState): Unit =
    renderers.foreach(_.render(state))
