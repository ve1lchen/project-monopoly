package model.undo

import model.command.*
import model.state.*
import model.undo.*
import model.undo.impl.UndoManager
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class UndoManagerSpec extends AnyWordSpec with Matchers with MockFactory:

  private val initialState: State = State(Vector.empty)

  private def createCommand(
      executeResult: Option[State] = Some(State(Vector.empty)),
      undoResult: Option[State] = Some(State(Vector.empty)),
      redoResult: Option[State] = Some(State(Vector.empty)),
      changed: Boolean = true,
      undoable: Boolean = true,
      onExecute: () => Unit = () => (),
      onUndo: () => Unit = () => (),
      onRedo: () => Unit = () => ()
  ): GameCommand =
    val command = mock[GameCommand]
    command.execute
      .expects(*)
      .onCall { _ =>
        onExecute()
        executeResult
      }
      .anyNumberOfTimes()
    (() => command.undo())
      .expects()
      .onCall { () =>
        onUndo()
        undoResult
      }
      .anyNumberOfTimes()
    (() => command.redo())
      .expects()
      .onCall { () =>
        onRedo()
        redoResult
      }
      .anyNumberOfTimes()
    (() => command.hasChanged).expects().returning(changed).anyNumberOfTimes()
    (() => command.isUndoable).expects().returning(undoable).anyNumberOfTimes()

    command

  "An UndoManager" should:

    "execute a command when doStep is called" in:
      val manager  = new UndoManager
      var executed = false

      val command = createCommand(
        onExecute = () => executed = true
      )

      manager.doStep(command, initialState) shouldBe Some(initialState)
      executed shouldBe true

    "return the updated game state after successful execution" in:
      val manager      = new UndoManager
      val updatedState = State(Vector.empty)

      val command = createCommand(
        executeResult = Some(updatedState)
      )

      manager.doStep(command, initialState) shouldBe Some(updatedState)

    "record a successfully executed command" in:
      val manager = new UndoManager

      manager.doStep(createCommand(), initialState)

      manager.canUndo shouldBe true

    "return None when command execution fails" in:
      val manager = new UndoManager

      val command = createCommand(
        executeResult = None
      )

      manager.doStep(command, initialState) shouldBe None

      manager.canUndo shouldBe false
      manager.canRedo shouldBe false

    "not record commands that do not change the game state" in:
      val manager = new UndoManager

      val command = createCommand(changed = false)

      manager.doStep(command, initialState) shouldBe None

      manager.canUndo shouldBe false
      manager.canRedo shouldBe false

    "undo the last executed command" in:
      val manager = new UndoManager
      var undone  = false

      val command = createCommand(
        onUndo = () => undone = true
      )

      manager.doStep(command, initialState)
      manager.undoStep()

      undone shouldBe true

    "return the resulting state when undoing a command" in:
      val manager = new UndoManager

      manager.doStep(createCommand(), initialState)

      manager.undoStep() shouldBe Some(initialState)

    "remove the command from the undo stack after undoing it" in:
      val manager   = new UndoManager
      var undoCount = 0

      val command = createCommand(
        onUndo = () => undoCount += 1
      )

      manager.doStep(command, initialState)
      manager.undoStep()
      manager.undoStep()

      undoCount shouldBe 1
      manager.canUndo shouldBe false

    "undo commands in reverse order" in:
      val manager   = new UndoManager
      var undoOrder = List.empty[Int]

      val command1 = createCommand(
        onUndo = () => undoOrder = undoOrder :+ 1
      )

      val command2 = createCommand(
        onUndo = () => undoOrder = undoOrder :+ 2
      )

      manager.doStep(command1, initialState)
      manager.doStep(command2, initialState)

      manager.undoStep()
      manager.undoStep()

      undoOrder shouldBe List(2, 1)

    "do nothing when undoStep is called on an empty stack" in:
      val manager = new UndoManager

      manager.undoStep() shouldBe None

    "not allow undoing a non-undoable command" in:
      val manager = new UndoManager
      var undone  = false

      val command = createCommand(
        undoable = false,
        onUndo = () => undone = true
      )

      manager.doStep(command, initialState)

      manager.canUndo shouldBe false

      manager.undoStep() shouldBe None

      undone shouldBe false
      manager.canRedo shouldBe false

    "redo a previously undone command" in:
      val manager   = new UndoManager
      var redoCount = 0

      val command = createCommand(
        onRedo = () => redoCount += 1
      )

      manager.doStep(command, initialState)
      manager.undoStep()
      manager.redoStep()

      redoCount shouldBe 1

    "return the resulting state when redoing a command" in:
      val manager = new UndoManager

      manager.doStep(createCommand(), initialState)
      manager.undoStep()

      manager.redoStep() shouldBe Some(initialState)

    "move a redone command back to the undo stack" in:
      val manager   = new UndoManager
      var undoCount = 0

      val command = createCommand(
        onUndo = () => undoCount += 1
      )

      manager.doStep(command, initialState)
      manager.undoStep()
      manager.redoStep()
      manager.undoStep()

      undoCount shouldBe 2

    "remove the command from the redo stack after redoing it" in:
      val manager   = new UndoManager
      var redoCount = 0

      val command = createCommand(
        onRedo = () => redoCount += 1
      )

      manager.doStep(command, initialState)
      manager.undoStep()
      manager.redoStep()
      manager.redoStep()

      redoCount shouldBe 1
      manager.canRedo shouldBe false

    "do nothing when redoStep is called on an empty stack" in:
      val manager = new UndoManager

      manager.redoStep() shouldBe None

    "redo commands in the correct order" in:
      val manager   = new UndoManager
      var redoOrder = List.empty[Int]

      val command1 = createCommand(
        onRedo = () => redoOrder = redoOrder :+ 1
      )

      val command2 = createCommand(
        onRedo = () => redoOrder = redoOrder :+ 2
      )

      manager.doStep(command1, initialState)
      manager.doStep(command2, initialState)

      manager.undoStep()
      manager.undoStep()

      manager.redoStep()
      manager.redoStep()

      redoOrder shouldBe List(1, 2)

    "preserve redo history after an unsuccessful command" in:
      val manager = new UndoManager

      manager.doStep(createCommand(), initialState)
      manager.undoStep()

      manager.canRedo shouldBe true

      val unsuccessfulCommand = createCommand(
        executeResult = None,
        changed = false
      )

      manager.doStep(unsuccessfulCommand, initialState) shouldBe None

      manager.canRedo shouldBe true

    "clear redo history after a new successful command" in:
      val manager = new UndoManager

      manager.doStep(createCommand(), initialState)
      manager.undoStep()

      manager.canRedo shouldBe true

      manager.doStep(createCommand(), initialState)

      manager.canRedo shouldBe false

    "prevent undoing commands across a history barrier" in:
      val manager   = new UndoManager
      var undoCount = 0

      val command = createCommand(
        onUndo = () => undoCount += 1
      )

      val barrier = createCommand(
        undoable = false
      )

      manager.doStep(command, initialState)
      manager.doStep(barrier, initialState)

      manager.canUndo shouldBe false

      manager.undoStep() shouldBe None

      undoCount shouldBe 0
      manager.canUndo shouldBe false

    "allow undoing commands executed after a history barrier" in:
      val manager   = new UndoManager
      var undoCount = 0

      val command = createCommand(
        onUndo = () => undoCount += 1
      )

      val barrier = createCommand(
        undoable = false
      )

      manager.doStep(command, initialState)
      manager.doStep(barrier, initialState)
      manager.doStep(command, initialState)

      manager.canUndo shouldBe true

      manager.undoStep()

      undoCount shouldBe 1
      manager.canUndo shouldBe false

    "clear redo history after executing a non-undoable command" in:
      val manager = new UndoManager

      manager.doStep(createCommand(), initialState)
      manager.undoStep()

      manager.canRedo shouldBe true

      val barrier = createCommand(
        undoable = false
      )

      manager.doStep(barrier, initialState)

      manager.canRedo shouldBe false

    "preserve undo history when a command does not change the state" in:
      val manager   = new UndoManager
      var undoCount = 0

      val command = createCommand(
        onUndo = () => undoCount += 1
      )

      manager.doStep(command, initialState)

      val unsuccessfulCommand = createCommand(
        executeResult = None,
        changed = false
      )

      manager.doStep(unsuccessfulCommand, initialState) shouldBe None

      manager.canUndo shouldBe true

      manager.undoStep()

      undoCount shouldBe 1

    "preserve undo history when hasChanged is false" in:
      val manager   = new UndoManager
      var undoCount = 0

      manager.doStep(
        createCommand(onUndo = () => undoCount += 1),
        initialState
      )

      manager.doStep(
        createCommand(changed = false),
        initialState
      ) shouldBe None

      manager.undoStep()

      undoCount shouldBe 1

    "do nothing when a non-undoable command is the only command executed" in:
      val manager   = new UndoManager
      var undoCount = 0

      val barrier = createCommand(
        undoable = false,
        onUndo = () => undoCount += 1
      )

      manager.doStep(barrier, initialState)

      manager.canUndo shouldBe false

      manager.undoStep() shouldBe None

      undoCount shouldBe 0
      manager.canUndo shouldBe false
      manager.canRedo shouldBe false

    "not record a command when execution returns None even if hasChanged is true" in:
      val manager = new UndoManager

      val command = createCommand(executeResult = None)

      manager.doStep(command, initialState) shouldBe None

      manager.canUndo shouldBe false
      manager.canRedo shouldBe false

    "provide true as the default value for isUndoable" in:
      val command = EndTurnCommand()

      command.isUndoable shouldBe true

    "expose the hasChanged property" in:
      val command = createCommand()

      command.hasChanged shouldBe true

    "not create redo history when undo has never been performed" in:
      val manager = new UndoManager

      manager.doStep(createCommand(), initialState)

      manager.canRedo shouldBe false
