import configuration.DefaultConfiguration.given
import configuration.DefaultConfiguration.applicationFactory

object monopoly:

  def main(args: Array[String]): Unit =
    val application = applicationFactory()

    application.start()
