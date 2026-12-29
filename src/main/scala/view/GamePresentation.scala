package view

import controller.Controller

private[view] object GamePresentation:
  def apply(
      controller: Controller,
      renderers: Seq[StateRenderer],
      scheduler: UiScheduler,
      frontend: Lifecycle
  ): GameUI =
    new impl.PresentedGameUI(
      new impl.GamePresenter(
        controller,
        new impl.CompositeRenderer(renderers),
        scheduler
      )
    ):
      override protected def frontendLifecycle: Lifecycle = frontend
