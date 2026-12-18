package view

private[view] trait UiScheduler:
  def execute(task: () => Unit): Unit
