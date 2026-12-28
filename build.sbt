import IdeSettings.packagePrefix
import com.alecdorrington.omnibrowser.plugin.OmnibrowserPlugin
import org.scalajs.jsenv.nodejs.NodeJSEnv
import org.scalajs.sbtplugin.ScalaJSPlugin
import sbtunidoc.ScalaUnidocPlugin

ThisBuild / description :=
  "Write browser extensions in Scala against a typed model of the browser."

ThisBuild / homepage := Some(uri("https://alecdorrington.com/omnibrowser"))

ThisBuild / organization         := "com.alecdorrington"
ThisBuild / organizationName     := "SgtSwagrid"
ThisBuild / organizationHomepage := Some(uri("https://github.com/SgtSwagrid"))

ThisBuild / versionScheme := Some("strict")

ThisBuild / licenses :=
  List("MIT" -> uri("https://opensource.org/licenses/MIT"))

ThisBuild / developers := List(Developer(
  id = "SgtSwagrid",
  name = "Alec Dorrington",
  email = "alecdorrington@gmail.com",
  url = uri("https://github.com/SgtSwagrid"),
))

ThisBuild / scalaVersion := "3.10.1"

ThisBuild / scalacOptions ++= Seq(
  "-explain",
  "-explain-types",
  "-explain-cyclic",
)

val projectRoot = "com.alecdorrington.omnibrowser"

// Whatever is compiled to JavaScript runs in the Node.js that sbt downloads
// itself (see `ManagedNode`), never in one on the `PATH`.
ThisBuild / jsEnv := Def.uncached {
  val node = ManagedNode.nodeExecutable.value.getAbsolutePath
  NodeJSEnv(NodeJSEnv.Config().withExecutable(node))
}

// The tests give the fake browser's pages a DOM through jsdom, from npm.
Npm.installation

// Scala.js links every project's bundles at once unless told otherwise, which
// adds to what CI's sbt must hold in its heap at once.
Global / concurrentRestrictions += Tags.limit(ScalaJSTags.Link, 2)

/** The library itself: the model of the browser, and its implementation. */
lazy val `omnibrowser-core` = project
  .in(file("core"))
  .enablePlugins(ScalaJSPlugin)
  .settings(
    Linking.batchOnCi,
    packagePrefix := projectRoot,
    // Its entry points start the bundles of an extension, not a program.
    Compile / mainClass := None,
    Dependencies.catsEffect,
    Dependencies.scalajsDom,
    Dependencies.circe,
    Dependencies.munit,
  )

/** An in-memory fake browser, for testing extensions written with the library. */
lazy val `omnibrowser-testkit` = project
  .in(file("testkit"))
  .dependsOn(`omnibrowser-core`)
  .enablePlugins(ScalaJSPlugin)
  .settings(
    Linking.batchOnCi,
    packagePrefix := s"$projectRoot.testkit",
    Dependencies.munitCatsEffect,
    Npm.beforeTests,
  )

/** Pages and content scripts whose content Laminar renders. */
lazy val `omnibrowser-laminar` = project
  .in(file("laminar"))
  .dependsOn(
    `omnibrowser-core`,
    `omnibrowser-testkit` % Test,
  )
  .enablePlugins(ScalaJSPlugin)
  .settings(
    Linking.batchOnCi,
    packagePrefix := s"$projectRoot.laminar",
    Dependencies.laminar,
    Dependencies.munitCatsEffect,
    Npm.beforeTests,
  )

/**
  * The languages that the browser finds text written in, and its voices, which
  * say text aloud, as Megalingual's languages.
  */
lazy val `omnibrowser-megalingual` = project
  .in(file("megalingual"))
  .dependsOn(
    `omnibrowser-core`,
    Dependencies.megalingual,
    `omnibrowser-testkit` % Test,
  )
  .enablePlugins(ScalaJSPlugin)
  .settings(
    Linking.batchOnCi,
    packagePrefix := s"$projectRoot.megalingual",
    Dependencies.munitCatsEffect,
    Npm.beforeTests,
  )

/** The sbt plugin that builds extensions written with the library. */
lazy val `sbt-omnibrowser` = project
  .in(file("sbt-omnibrowser"))
  .enablePlugins(SbtPlugin)
  .settings(
    packagePrefix := s"$projectRoot.plugin",

    // The Scala version that sbt itself runs on, which loads the plugin.
    scalaVersion := "3.9.0",
    Dependencies.scalajsPlugin,
  )

/** An extension built with the library and the plugin, as a test of both. */
lazy val `omnibrowser-example` = project
  .in(file("example"))
  .dependsOn(
    `omnibrowser-core`,
    `omnibrowser-laminar`,
    `omnibrowser-testkit` % Test,
  )
  .enablePlugins(OmnibrowserPlugin)
  .settings(
    Linking.batchOnCi,
    packagePrefix   := s"$projectRoot.example",
    publish / skip  := true,
    omnibrowserNode := Def.uncached(ManagedNode.nodeExecutable.value),
    Dependencies.munitCatsEffect,
    Npm.beforeTests,
  )

lazy val omnibrowser = project
  .in(file("."))
  .enablePlugins(ScalaUnidocPlugin)
  .aggregate(
    `omnibrowser-core`,
    `omnibrowser-testkit`,
    `omnibrowser-laminar`,
    `omnibrowser-megalingual`,
    `sbt-omnibrowser`,
    `omnibrowser-example`,
  )
  .settings(
    publish / skip                             := true,
    ScalaUnidoc / unidoc / unidocProjectFilter := inProjects(
      `omnibrowser-core`,
      `omnibrowser-testkit`,
      `omnibrowser-laminar`,
      `omnibrowser-megalingual`,
    ),
    // sbt already names the project to Scaladoc, after its artifact, so that
    // name is replaced: an option given twice is warned of.
    ScalaUnidoc / unidoc / scalacOptions ~= { options =>
      val (before, after) = options.span(_ != "-project")
      before ++ Seq("-project", "Omnibrowser") ++ after.drop(2)
    },
  )
