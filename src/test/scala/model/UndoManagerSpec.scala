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

    "not undo a non-undoable command" in:
      val undoManager = new UndoManager
      var undone      = false

      val command = new GameCommand:
        override def execute(): Unit = {}

        override def undo(): Unit =
          undone = true

        override def isUndoable: Boolean = false

      undoManager.doStep(command)

      undoManager.canUndo shouldBe false
      undoManager.undoStep()

      undone shouldBe false
      undoManager.canRedo shouldBe false

    "redo a previously undone command" in:
      val undoManager = new UndoManager
      var redoCount   = 0

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit    = {}
        override def redo(): Unit    =
          redoCount += 1

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.redoStep()

      redoCount shouldBe 1

    "move a redone command back to the undo stack" in:
      val undoManager = new UndoManager
      var undoCount   = 0

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit    =
          undoCount += 1

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.redoStep()
      undoManager.undoStep()

      undoCount shouldBe 2

    "remove the command from the redo stack after redoing it" in:
      val undoManager = new UndoManager
      var redoCount   = 0

      val command = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit    = {}
        override def redo(): Unit    =
          redoCount += 1

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.redoStep()
      undoManager.redoStep()

      redoCount shouldBe 1

    "do nothing when redoStep is called on an empty stack" in:
      val undoManager = new UndoManager

      noException should be thrownBy:
        undoManager.redoStep()

    "redo commands in the correct order" in:
      val undoManager = new UndoManager
      var redoOrder   = List.empty[Int]

      val command1 = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit    = {}
        override def redo(): Unit    =
          redoOrder = redoOrder :+ 1

      val command2 = new GameCommand:
        override def execute(): Unit = {}
        override def undo(): Unit    = {}
        override def redo(): Unit    =
          redoOrder = redoOrder :+ 2

      undoManager.doStep(command1)
      undoManager.doStep(command2)

      undoManager.undoStep()
      undoManager.undoStep()

      undoManager.redoStep()
      undoManager.redoStep()

      redoOrder shouldBe List(1, 2)

    "not record commands that do not change the game state" in:
      val undoManager = new UndoManager

      val command = new GameCommand:
        override def execute(): Unit = {}

        override def undo(): Unit = {}

        override def hasChanged: Boolean = false

      undoManager.doStep(command)

      undoManager.canUndo shouldBe false
      undoManager.canRedo shouldBe false

    "not allow undoing a dice roll" in:
      val controller = GameController(GameState(Vector.empty))
      val command    = new RollDiceCommand(controller)

      command.isUndoable shouldBe false

    "preserve redo history after an unsuccessful command" in:
      val manager = new UndoManager

      val command = new GameCommand:
        override def execute(): Unit = {}

        override def undo(): Unit = {}

      val unsuccessfulCommand = new GameCommand:
        override def execute(): Unit = {}

        override def undo(): Unit = {}

        override def hasChanged: Boolean = false

      manager.doStep(command)
      manager.undoStep()

      manager.doStep(unsuccessfulCommand)

      manager.canRedo shouldBe true

    "clear redo history after a new successful command" in:
      val manager = new UndoManager

      def command = new GameCommand:
        override def execute(): Unit = {}

        override def undo(): Unit = {}

      manager.doStep(command)
      manager.undoStep()

      manager.canRedo shouldBe true

      manager.doStep(command)

      manager.canRedo shouldBe false

    "prevent undoing commands across a history barrier" in:
      val manager = new UndoManager

      def command = new GameCommand:
        override def execute(): Unit = {}

        override def undo(): Unit = {}

      val barrier = new GameCommand:
        override def execute(): Unit = {}

        override def undo(): Unit = {}

        override def isUndoable: Boolean = false

      manager.doStep(command)
      manager.doStep(barrier)
      manager.doStep(command)

      manager.canUndo shouldBe true
      manager.undoStep()
      manager.canUndo shouldBe false
