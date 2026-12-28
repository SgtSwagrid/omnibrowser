<div align="center">

  <h1>🧩 Omnibrowser</h1>
  <p>Write browser extensions in Scala against a typed model of the browser.</p>
  
  <span>
    <a href="https://github.com/SgtSwagrid/omnibrowser/actions/workflows/build-integrity.yml"><img src="https://github.com/SgtSwagrid/omnibrowser/actions/workflows/build-integrity.yml/badge.svg" alt="Build status" /></a>
    <a href="https://central.sonatype.com/artifact/com.alecdorrington/omnibrowser-core_sjs1_3"><img src="https://img.shields.io/maven-central/v/com.alecdorrington/omnibrowser-core_sjs1_3.svg" alt="Maven Central" /></a>
    <a href="https://alecdorrington.com/omnibrowser"><img src="https://img.shields.io/badge/docs-latest-blue.svg" alt="Documentation" /></a>
  </span>
  
</div>

> [!WARNING]
> Omnibrowser is still a prototype. Anything could be broken or change between minor versions.

## ⬇️ Installation

The following applies for [Scala 3](https://www.scala-lang.org/) projects built with [sbt 2](https://www.scala-sbt.org/).
Add the plugin to your `project/plugins.sbt` file, with the desired version number (e.g. [latest](../../releases/latest)), and enable it in your `build.sbt` file, naming the [Node.js](https://nodejs.org/) that builds and tests the extension, as none is looked for on the `PATH`:

```scala
// project/plugins.sbt
addSbtPlugin("com.alecdorrington" % "sbt-omnibrowser" % "{version}")

// build.sbt
lazy val extension = project
  .enablePlugins(OmnibrowserPlugin)
  .settings(omnibrowserNode := Def.uncached(file("/opt/node/bin/node")))
```

## 🚀 Usage

```scala
object WordCount extends BrowserExtension[Permission.Storage]:

  override val name = "Word Count"

  val count = Message[String, Int]("count")
  val total = StorageKey.local[Int]("total", 0)

  override def background() = Background(
    serve(count): (text, browser) =>
      val words = text.split("\\s+").count(_.nonEmpty)
      browser.storage.update(total)(_ + words).as(words),
  )

  override def contentScripts() = Seq(
    ContentScript("https://*/*")(browser =>
      browser.runtime.call(count)(document.body.innerText).void,
    ),
  )
```

`sbt omnibrowserBuild` builds it for Chromium (Chrome, Edge and the rest), Firefox and Safari, ready to load unpacked.

## 📦 Modules

| Module | For |
| --- | --- |
| [`omnibrowser-core`](core) | Writing the extension: its parts, the messages and values passed between them, storage and permissions |
| [`sbt-omnibrowser`](sbt-omnibrowser) | Building it for Chromium, Firefox and Safari |
| [`omnibrowser-testkit`](testkit) | Testing it in a fake browser |
| [`omnibrowser-laminar`](laminar) | Writing its pages with [Laminar](https://laminar.dev) |
| [`omnibrowser-megalingual`](megalingual) | The languages that text is written in, as [Megalingual](https://github.com/SgtSwagrid/megalingual)'s languages |
| [`example`](example) | An example extension, with a Laminar popup and tests (not published) |

## 👁️ See also

- This library was made using [Scala Library Template](https://github.com/SgtSwagrid/scala-library-template).
