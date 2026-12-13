package view

abstract class PresentedGameUI(
                                protected val presenter: GamePresenter
                              ) extends ManagedLifecycle, GameUI:

  protected def initialize(): Unit
  protected def shutdown(): Unit

  override protected final def doStart(): Unit =
    presenter.start()

    try
      initialize()
    catch
      case error: Throwable =>
        try shutdown()
        catch
          case cleanupError: Throwable =>
            error.addSuppressed(cleanupError)

        try presenter.stop()
        catch
          case cleanupError: Throwable =>
            error.addSuppressed(cleanupError)

        throw error

  override protected final def doStop(): Unit =
    try shutdown()
    finally presenter.stop()
