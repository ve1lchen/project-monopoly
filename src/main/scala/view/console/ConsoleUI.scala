package view.console

import controller.{Controller, Observer}
import model.PropertyField
import view.GameUI

import scala.io.StdIn.readLine

class ConsoleUI(controller: Controller) extends GameUI with Observer:

  controller.addObserver(this)

  override def start(): Unit =
    val consoleThread = new Thread(
      () => run(),
      "Monopoly-Console"
    )

    consoleThread.setDaemon(false)
    consoleThread.start()

  override def stop(): Unit = exitResults()

  override def update(): Unit =
    render()

  private def exitResults(): Unit =
    val state = controller.getState

    clearScreen()
    println("============= RESULTS ============")
    for player <- state.players do
      println(s" ${player.name} || ${player.money} ||")
      val property = state.propertyMap.collect:
        case (fieldId, ownerId) if ownerId == player.id => fieldId
      println(s"   Properties: ${property.mkString(", ")}")
      println("-------------------------------------")

  def run(): Unit =
    var running = true
    render()

    while running && !controller.getState.isGameOver do
      val input = readLine(">> ")

      input match
        case "0" =>
          running = false

        case "1" =>
          controller.rollDice()

        case "2" =>
          controller.buyProperty()

        case "3" =>
          controller.endTurn()

        case "4" =>
          controller.undo()

        case "5" =>
          controller.redo()

        case _ =>
          render()

    exitResults()

  private def render(): Unit =
    val state        = controller.getState
    val currentField = state.getCurrentField()

    val rollText = state.lastRoll match
      case Some(id, (a, b)) => s"${state.players(id).name}: $a & $b"
      case None             => "-"

    val propertyInfo = currentField match
      case property: PropertyField =>
        state.getCurrentFieldOwner match
          case Some(owner) =>
            s"\nOwner: ${owner.name}"
          case None =>
            s"\nCost: ${property.price}\nField has no owner"
      case _ => ""

    val menu =
      List(
        if state.canRoll then Some("[1] Roll") else None,
        if state.canBuy then Some("[2] Buy") else None,
        if state.canEnd then Some("[3] End turn") else None,
        if controller.canUndo then Some("[4] Undo") else None,
        if controller.canRedo then Some("[5] Redo") else None,
      ).flatten.mkString("\n")

    val field =
      s"""
         |======================== MONOPOLY ========================
         |
         |Current turn: ${state.getCurrentPlayer.name}
         |Money: ${state.getCurrentPlayer.money}
         |Last roll: $rollText
         |
         |Current field: ${currentField.name}$propertyInfo
         |
         |$menu
         |
         |[0] Exit
         |""".stripMargin

    clearScreen()
    print(field)

  private def clearScreen(): Unit =
    print("\u001b[H\u001b[2J\u001b[3J")
    Console.flush()
