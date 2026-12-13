package view

trait StateRenderer:
  def render(viewState: ViewState): Unit

final class CompositeRenderer(
                               renderers: Seq[StateRenderer]
                             ) extends StateRenderer:

  override def render(state: ViewState): Unit =
    renderers.foreach(_.render(state))
