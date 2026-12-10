package view
import controller.{GameController, Observer}
import controller.command.*
import model.PropertyField

import scala.io.StdIn.readLine

class ConsoleUI(controller: GameController) extends Observer:

  controller.addObserver(this)

  def start(): Unit =
    val consoleThread = new Thread(
      () => run(),
      "Monopoly-Console"
    )

    consoleThread.setDaemon(false)
    consoleThread.start()
  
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

  private def getCommand(input: String): Option[GameCommand] =
    input match
      case "1" => Some(RollDiceCommand(controller))
      case "2" => Some(BuyPropertyCommand(controller))
      case "3" => Some(EndTurnCommand(controller))
      case _   => None

  def run(): Unit =
    var running = true
    render()

    while running && !controller.getState.isGameOver do
      val input = readLine(">> ")

      input match
        case "0" =>
          running = false

        case "4" =>
          controller.undoManager.undoStep()

        case "5" =>
          controller.undoManager.redoStep()

        case _ =>
          getCommand(input) match
            case Some(command) =>
              controller.undoManager.doStep(command)
            case None =>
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
            s"Owner: ${owner.name}"
          case None =>
            s"Cost: ${property.price}\nField has no owner"
      case _ => ""

    val field =
      s"""
         |======================== MONOPOLY ========================
         |
         |Current turn: ${state.getCurrentPlayer.name}
         |Money: ${state.getCurrentPlayer.money}
         |Last roll: $rollText
         |
         |Current field: ${currentField.name}
         |$propertyInfo
         |
         |[1] Roll
         |[2] Buy
         |[3] End turn
         |[4] Undo
         |[5] Redo
         |
         |[0] Exit
         |""".stripMargin

    clearScreen()
    print(field)

  private def clearScreen(): Unit =
    print("\u001b[H\u001b[2J\u001b[3J")
    Console.flush()
