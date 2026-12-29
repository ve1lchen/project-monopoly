package view.console.gameplay.impl

import controller.viewstate.{ViewFieldKind, ViewGameState, ViewState}
import view.StateRenderer

private[gameplay] object ConsoleRenderer extends StateRenderer:

  override def render(viewState: ViewState): Unit =
    clearScreen()
    println(buildGameScreen(viewState))

  def renderResults(viewState: ViewState): Unit =
    clearScreen()
    println(buildResultsScreen(viewState.gameState))

  private def buildGameScreen(viewState: ViewState): String =
    val state        = viewState.gameState
    val currentField = state.getCurrentField()

    val rollText = state.lastRoll match
      case Some(id, (a, b)) => s"${state.players(id).name}: $a & $b"
      case None             => "-"

    val propertyInfo = currentField.kind match
      case ViewFieldKind.Property =>
        state.getCurrentFieldOwner match
          case Some(owner) =>
            s"\nOwner: ${owner.name}"
          case None =>
            s"\nCost: ${currentField.price.getOrElse(0)}\nField has no owner"
      case _ => ""

    val menu =
      List(
        if state.canRoll then Some("[1] Roll") else None,
        if state.canBuy then Some("[2] Buy") else None,
        if state.canEnd then Some("[3] End turn") else None,
        if viewState.canUndo then Some("[4] Undo") else None,
        if viewState.canRedo then Some("[5] Redo") else None
      ).flatten.mkString("\n")

    val header =
      "======================== MONOPOLY ========================\n\n"
    val playerStats =
      s"""Current turn: ${state.getCurrentPlayer.name}
         |Money: ${state.getCurrentPlayer.money}
         |Last roll: $rollText
         |
         |""".stripMargin
    val fieldSection = s"Current field: ${currentField.name}$propertyInfo\n\n"
    val footer       = s"$menu\n\n[0] Exit\n"

    List(header, playerStats, fieldSection, footer).mkString

  private def buildResultsScreen(state: ViewGameState): String =
    val header    = "============= RESULTS ============\n"
    val separator = "\n-------------------------------------\n"

    val playerEntries = state.players.map { player =>
      val properties = state.propertyMap.collect:
        case (fieldId, ownerId) if ownerId == player.id => fieldId

      val statsLine = s"${player.name} || ${player.money} ||"
      val propLine  = s"Properties: ${properties.mkString(", ")}"

      s"$statsLine\n$propLine"
    }

    val fullScreen =
      List(header, playerEntries.mkString(separator), separator).mkString
    fullScreen

  private def clearScreen(): Unit =
    print("\u001b[H\u001b[2J\u001b[3J")
    Console.flush()
