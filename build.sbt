scalaVersion := "3.9.0"

lazy val root = (project in file("."))
  .settings(
    name := "project-monopoly",
    libraryDependencies ++= Seq(
      "org.scalatest" %% "scalatest" % "3.2.20" % Test,
      "com.tngtech.archunit" %  "archunit"  % "1.5.1"  % Test,
      "org.scala-lang.modules" %% "scala-swing" % "3.0.0",
      "org.scalamock" %% "scalamock-scalatest" % "7.6.3" % Test
    )
  )