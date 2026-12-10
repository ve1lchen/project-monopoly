package model

import controller.GameController
import controller.command.{GameCommand, RollDiceCommand}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class UndoManagerSpec extends AnyWordSpec with Matchers:

  "An UndoManager" should:
    "execute a command when doStep is called" in:
      val undoManager = new UndoManager
      var executed    = false

      val command = new GameCommand:
        override def execute(): Unit =
          executed = true
        override def undo(): Unit = {}

      undoManager.doStep(command)
      executed shouldBe true

    "allow undo when a normal command is executed" in:
      val undoManager = new UndoManager

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit = {}

      undoManager.doStep(command)

      undoManager.canUndo shouldBe true

    "undo the last executed command" in:
      val undoManager = new UndoManager
      var undone      = false

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit    =
          undone = true

      undoManager.doStep(command)
      undoManager.undoStep()

      undone shouldBe true

    "remove the command from the undo stack after undoing it" in:
      val undoManager = new UndoManager
      var undoCount   = 0

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit =
          undoCount += 1

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.undoStep()

      undoCount shouldBe 1
      undoManager.canUndo shouldBe false

    "undo commands in reverse order" in:
      val undoManager = new UndoManager
      var undoOrder   = List.empty[Int]

      val command1 = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit =
          undoOrder = undoOrder :+ 1

      val command2 = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit =
          undoOrder = undoOrder :+ 2

      undoManager.doStep(command1)
      undoManager.doStep(command2)

      undoManager.undoStep()
      undoManager.undoStep()

      undoOrder shouldBe List(2, 1)

    "do nothing when undoStep is called on an empty stack" in:
      val undoManager = new UndoManager

      noException should be thrownBy:
        undoManager.undoStep()

    "not undo a RollDiceCommand" in:
      val undoManager = new UndoManager
      var undoBool    = false

      val command = new RollDiceCommand(GameController(GameState(Vector()))):
        override def execute(): Unit = {}
        override def undo(): Unit    =
          undoBool = true

      undoManager.doStep(command)
      undoManager.undoStep()

      undoBool shouldBe false
      undoManager.canUndo shouldBe false

    "allow redo after undoing a command" in:
      val undoManager = new UndoManager

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit = {}

      undoManager.doStep(command)
      undoManager.undoStep()

      undoManager.canRedo shouldBe true

    "redo a previously undone command" in:
      val undoManager = new UndoManager
      var redoCount = 0

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit = {}
        override def redo(): Unit =
          redoCount += 1

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.redoStep()

      redoCount shouldBe 1

    "move a redone command back to the undo stack" in:
      val undoManager = new UndoManager
      var undoCount = 0

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit =
          undoCount += 1

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.redoStep()
      undoManager.undoStep()

      undoCount shouldBe 2

    "remove the command from the redo stack after redoing it" in:
      val undoManager = new UndoManager
      var redoCount = 0

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit = {}
        override def redo(): Unit =
          redoCount += 1

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.redoStep()
      undoManager.redoStep()

      redoCount shouldBe 1
      undoManager.canRedo shouldBe false

    "do nothing when redoStep is called on an empty stack" in:
      val undoManager = new UndoManager

      noException should be thrownBy:
        undoManager.redoStep()

    "redo commands in the correct order" in:
      val undoManager = new UndoManager
      var redoOrder = List.empty[Int]

      val command1 = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit = {}
        override def redo(): Unit =
          redoOrder = redoOrder :+ 1

      val command2 = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit = {}
        override def redo(): Unit =
          redoOrder = redoOrder :+ 2

      undoManager.doStep(command1)
      undoManager.doStep(command2)

      undoManager.undoStep()
      undoManager.undoStep()

      undoManager.redoStep()
      undoManager.redoStep()

      redoOrder shouldBe List(1, 2)

    "clear the redo stack when a new command is executed" in:
      val undoManager = new UndoManager

      val command1 = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit = {}

      val command2 = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit = {}

      undoManager.doStep(command1)
      undoManager.undoStep()

      undoManager.canRedo shouldBe true

      undoManager.doStep(command2)

      undoManager.canRedo shouldBe false

    "not undo a RollDiceCommand or move it to the redo stack" in:
      val undoManager = new UndoManager

      val command = new RollDiceCommand(GameController(GameState(Vector()))):
        override def execute(): Unit = {}
        override def undo(): Unit = {}

      undoManager.doStep(command)
      undoManager.undoStep()

      undoManager.canRedo shouldBe false

    "report no undo or redo when both stacks are empty" in:
      val undoManager = new UndoManager

      undoManager.canUndo shouldBe false
      undoManager.canRedo shouldBe false
