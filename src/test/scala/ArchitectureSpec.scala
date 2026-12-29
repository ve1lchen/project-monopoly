import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.core.importer.Location
import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.lang.{
  ArchCondition,
  ConditionEvents,
  SimpleConditionEvent
}
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.library.Architectures.layeredArchitecture
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices
import org.scalatest.wordspec.AnyWordSpec
import scala.jdk.CollectionConverters.*

class ArchitectureSpec extends AnyWordSpec:
  private val applicationClasses =
    new ClassFileImporter()
      .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
      .withImportOption((location: Location) =>
        !location.contains("/test-classes/")
      )
      .importPackages("configuration", "model", "controller", "view")

  private val mvcArchitecture =
    layeredArchitecture()
      .consideringOnlyDependenciesInLayers()
      .layer("Model")
      .definedBy("model..")
      .layer("Controller")
      .definedBy("controller..")
      .layer("View")
      .definedBy("view..")
      .whereLayer("View")
      .mayNotBeAccessedByAnyLayer()
      .whereLayer("Controller")
      .mayOnlyBeAccessedByLayers("View")
      .whereLayer("Model")
      .mayOnlyBeAccessedByLayers("Controller")

  private val componentCycles =
    slices()
      .matching("(*)..")
      .should()
      .beFreeOfCycles()

  private val componentArchitecture =
    classes()
      .that()
      .resideInAPackage("..impl..")
      .should(
        new ArchCondition[JavaClass]("only be used within their component"):
          override def check(
              implementation: JavaClass,
              events: ConditionEvents
          ): Unit =
            val implementationPackage = implementation.getPackageName
            val componentPackage      = implementationPackage
              .take(implementationPackage.lastIndexOf(".impl"))
            implementation.getDirectDependenciesToSelf.asScala.foreach:
              dependency =>
                val origin        = dependency.getOriginClass
                val originPackage = origin.getPackageName
                if originPackage != componentPackage && originPackage != implementationPackage
                then
                  events.add(
                    SimpleConditionEvent.violated(
                      implementation,
                      s"${origin.getName} depends on ${implementation.getName}"
                    )
                  )
      )

  "The application architecture" should:
    "follow the MVC dependency direction" in:
      mvcArchitecture.check(applicationClasses)

    "have no cyclic dependencies between components" in:
      componentCycles.check(applicationClasses)

    "keep implementation dependencies inside component boundaries" in:
      componentArchitecture.check(applicationClasses)
