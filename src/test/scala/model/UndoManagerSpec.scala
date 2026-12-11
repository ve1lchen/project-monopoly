package model

import controller.GameController
import controller.command.{GameCommand, RollDiceCommand}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class UndoManagerSpec extends AnyWordSpec with Matchers:

  "An UndoManager" should:
    "execute a command when doStep is called" in:
      val undoManager = new UndoManager
      var executed = false

      val command = new GameCommand:
        override def execute(): Boolean =
          executed = true
          true
        override def undo(): Unit = {}
        override def hasChanged: Boolean = true

      undoManager.doStep(command) shouldBe true
      executed shouldBe true

    "record a successfully executed command" in:
      val undoManager = new UndoManager

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def hasChanged: Boolean = true

      undoManager.doStep(command)

      undoManager.canUndo shouldBe true

    "undo the last executed command" in:
      val undoManager = new UndoManager
      var undone = false

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undone = true
        override def hasChanged: Boolean = true

      undoManager.doStep(command)
      undoManager.undoStep()

      undone shouldBe true

    "remove the command from the undo stack after undoing it" in:
      val undoManager = new UndoManager
      var undoCount = 0

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undoCount += 1
        override def hasChanged: Boolean = true

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.undoStep()

      undoCount shouldBe 1
      undoManager.canUndo shouldBe false

    "undo commands in reverse order" in:
      val undoManager = new UndoManager
      var undoOrder = List.empty[Int]

      val command1 = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undoOrder = undoOrder :+ 1
        override def hasChanged: Boolean = true

      val command2 = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undoOrder = undoOrder :+ 2
        override def hasChanged: Boolean = true

      undoManager.doStep(command1)
      undoManager.doStep(command2)

      undoManager.undoStep()
      undoManager.undoStep()

      undoOrder shouldBe List(2, 1)

    "do nothing when undoStep is called on an empty stack" in:
      val undoManager = new UndoManager

      noException should be thrownBy:
        undoManager.undoStep()

    "not record a non-undoable command" in:
      val undoManager = new UndoManager
      var undone = false

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undone = true
        override def isUndoable: Boolean = false
        override def hasChanged: Boolean = true

      undoManager.doStep(command)

      undoManager.canUndo shouldBe false

      undoManager.undoStep()

      undone shouldBe false
      undoManager.canRedo shouldBe false

    "redo a previously undone command" in:
      val undoManager = new UndoManager
      var redoCount = 0

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def redo(): Unit =
          redoCount += 1
        override def hasChanged: Boolean = true

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.redoStep()

      redoCount shouldBe 1

    "move a redone command back to the undo stack" in:
      val undoManager = new UndoManager
      var undoCount = 0

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undoCount += 1
        override def hasChanged: Boolean = true

      undoManager.doStep(command)
      undoManager.undoStep()
      undoManager.redoStep()
      undoManager.undoStep()

      undoCount shouldBe 2

    "remove the command from the redo stack after redoing it" in:
      val undoManager = new UndoManager
      var redoCount = 0

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def redo(): Unit =
          redoCount += 1
        override def hasChanged: Boolean = true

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
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def redo(): Unit =
          redoOrder = redoOrder :+ 1
        override def hasChanged: Boolean = true

      val command2 = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def redo(): Unit =
          redoOrder = redoOrder :+ 2
        override def hasChanged: Boolean = true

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
        override def execute(): Boolean = false
        override def undo(): Unit = {}
        override def hasChanged: Boolean = false

      undoManager.doStep(command) shouldBe false

      undoManager.canUndo shouldBe false
      undoManager.canRedo shouldBe false

    "not allow undoing a dice roll" in:
      val controller = GameController(GameState(Vector.empty))
      val command = new RollDiceCommand(controller)

      command.isUndoable shouldBe false

    "preserve redo history after an unsuccessful command" in:
      val manager = new UndoManager

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def hasChanged: Boolean = true

      val unsuccessfulCommand = new GameCommand:
        override def execute(): Boolean = false
        override def undo(): Unit = {}
        override def hasChanged: Boolean = false

      manager.doStep(command)
      manager.undoStep()

      manager.canRedo shouldBe true

      manager.doStep(unsuccessfulCommand) shouldBe false

      manager.canRedo shouldBe true

    "clear redo history after a new successful command" in:
      val manager = new UndoManager

      def command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def hasChanged: Boolean = true

      manager.doStep(command)
      manager.undoStep()

      manager.canRedo shouldBe true

      manager.doStep(command)

      manager.canRedo shouldBe false

    "prevent undoing commands across a history barrier" in:
      val manager = new UndoManager
      var undoCount = 0

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undoCount += 1
        override def hasChanged: Boolean = true

      val barrier = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def isUndoable: Boolean = false
        override def hasChanged: Boolean = true

      manager.doStep(command)
      manager.doStep(barrier)

      manager.canUndo shouldBe false

      manager.undoStep()

      undoCount shouldBe 0
      manager.canUndo shouldBe false

    "allow undoing commands executed after a history barrier" in:
      val manager = new UndoManager
      var undoCount = 0

      def command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undoCount += 1
        override def hasChanged: Boolean = true

      val barrier = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def isUndoable: Boolean = false
        override def hasChanged: Boolean = true

      manager.doStep(command)
      manager.doStep(barrier)
      manager.doStep(command)

      manager.canUndo shouldBe true

      manager.undoStep()

      undoCount shouldBe 1
      manager.canUndo shouldBe false

    "clear redo history after executing a non-undoable command" in:
      val manager = new UndoManager

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def hasChanged: Boolean = true

      val barrier = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def isUndoable: Boolean = false
        override def hasChanged: Boolean = true

      manager.doStep(command)
      manager.undoStep()

      manager.canRedo shouldBe true

      manager.doStep(barrier)

      manager.canRedo shouldBe false

    "preserve undo history when a command does not change the state" in:
      val manager = new UndoManager
      var undoCount = 0

      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undoCount += 1
        override def hasChanged: Boolean = true

      val unsuccessfulCommand = new GameCommand:
        override def execute(): Boolean = false
        override def undo(): Unit = {}
        override def hasChanged: Boolean = false

      manager.doStep(command)

      manager.doStep(unsuccessfulCommand) shouldBe false

      manager.canUndo shouldBe true

      manager.undoStep()

      undoCount shouldBe 1

    "provide true as the default value for isUndoable" in:
      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def hasChanged: Boolean = true

      command.isUndoable shouldBe true

    "execute the command again when redo uses its default implementation" in:
      var executeCount = 0

      val command = new GameCommand:
        override def execute(): Boolean =
          executeCount += 1
          true
        override def undo(): Unit = {}
        override def hasChanged: Boolean = true

      command.redo()

      executeCount shouldBe 1

    "return the hasChanged value" in:
      val command = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit = {}
        override def hasChanged: Boolean = true

      command.hasChanged shouldBe true

    "do nothing when a non-undoable command is the only command executed" in:
      val manager = new UndoManager
      var undoCount = 0

      val barrier = new GameCommand:
        override def execute(): Boolean = true
        override def undo(): Unit =
          undoCount += 1
        override def isUndoable: Boolean = false
        override def hasChanged: Boolean = true

      manager.doStep(barrier)

      manager.canUndo shouldBe false

      manager.undoStep()

      undoCount shouldBe 0
      manager.canUndo shouldBe false
      manager.canRedo shouldBe false
