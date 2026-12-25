package com.alecdorrington.omnibrowser.plugin

import sbt.{*, given}
import scala.sys.process.{Process, ProcessBuilder}
import scala.util.Properties

/**
  * The Node.js that builds and tests an extension: the one at `executable`, or
  * else whichever is on the `PATH`.
  */
private[plugin] final case class Node(executable: Option[File]):

  /** What runs Node.js: the path of its executable, or else its name. */
  val name: String = executable.fold("node")(_.getAbsolutePath)

  /** The process of this Node.js, given `arguments`. */
  def run(arguments: Seq[String]): ProcessBuilder =
    Process(name +: arguments, None, path*)

  /**
    * The process of npx, given `arguments`: the one that came with this
    * Node.js, which a distribution keeps beside it, or else whichever is on the
    * `PATH`.
    */
  def npx(arguments: Seq[String]): ProcessBuilder =
    val script  = if Properties.isWin then "npx.cmd" else "npx"
    val beside  = executable.map(_.getParentFile / script).filter(_.isFile)
    val command = beside.fold("npx")(_.getAbsolutePath)
    // Windows runs npx through its shell, as a script.
    val shell = if Properties.isWin then Seq("cmd", "/c") else Seq.empty
    Process(
      (shell :+ command) ++ arguments,
      None,
      path*,
    )

  /**
    * The `PATH` led by the directory of this Node.js, as npx is a script that
    * looks there for the Node.js to run it, and for nothing where it is the one
    * on the `PATH` already.
    */
  private def path: Seq[(String, String)] = executable
    .toSeq
    .map: executable =>
      val directory = executable.getParentFile.getAbsolutePath
      val rest      = sys.env.get("PATH").orElse(sys.env.get("Path"))
      "PATH" -> (directory +: rest.toSeq).mkString(java.io.File.pathSeparator)
