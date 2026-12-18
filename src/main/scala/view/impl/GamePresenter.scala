package view.impl

import controller.{Controller, Observer}
import scala.swing.Swing
import view.{
  ConsolePresenterScheduler,
  ManagedLifecycle,
  StateRenderer,
  SwingPresenterScheduler,
  UiScheduler
}

private[view] object ImmediateScheduler extends ConsolePresenterScheduler:
  override def execute(task: () => Unit): Unit =
    task()

private[view] object SwingScheduler extends SwingPresenterScheduler:
  override def execute(task: () => Unit): Unit =
    Swing.onEDT(task())

final private[view] class GamePresenter(
    controller: Controller,
    renderer: StateRenderer,
    scheduler: UiScheduler
) extends ManagedLifecycle
    with Observer:

  @volatile
  private var running = false

  private def refresh(): Unit =
    if running then renderer.render(controller.getViewState)

  override def update(): Unit =
    scheduler.execute(() => refresh())

  override protected def doStart(): Unit =
    running = true

    try
      controller.addObserver(this)
      update()
    catch
      case error: Throwable =>
        running = false

        try controller.removeObserver(this)
        catch
          case cleanupError: Throwable =>
            error.addSuppressed(cleanupError)

        throw error

  override protected def doStop(): Unit =
    running = false
    controller.removeObserver(this)
