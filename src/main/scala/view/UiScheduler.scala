package view

trait UiScheduler:
  def execute(task: () => Unit): Unit

trait ConsolePresenterScheduler extends UiScheduler

object ConsolePresenterScheduler:
  def default: ConsolePresenterScheduler = view.impl.ImmediateScheduler

trait SwingPresenterScheduler extends UiScheduler

object SwingPresenterScheduler:
  def default: SwingPresenterScheduler = view.impl.SwingScheduler
