package com.alecdorrington.omnibrowser.plugin

import sbt.{*, given}
import sbt.internal.util.MessageOnlyException
import scala.sys.process.{Process, ProcessBuilder}
import scala.util.Properties

/** The Node.js that builds and tests an extension: the one at `executable`. */
private[plugin] final case class Node(executable: File):

  /** The process of this Node.js, given `arguments`. */
  def run(arguments: Seq[String]): ProcessBuilder = Process(
    executable.getAbsolutePath +: arguments,
    None,
    path,
  )

  /**
    * The process of npx, given `arguments`: the one that came with this
    * Node.js, which a distribution keeps beside it, and no other.
    */
  def npx(arguments: Seq[String]): ProcessBuilder =
    val script = if Properties.isWin then "npx.cmd" else "npx"
    val beside = executable.getParentFile / script
    if !beside.isFile then
      throw MessageOnlyException(
        s"There is no npx beside $executable, where Node.js keeps its own.",
      )
    // Windows runs npx through its shell, as a script.
    val shell = if Properties.isWin then Seq("cmd", "/c") else Seq.empty
    Process(
      (shell :+ beside.getAbsolutePath) ++ arguments,
      None,
      path,
    )

  /**
    * The `PATH` led by the directory of this Node.js, as npx is a script that
    * looks there for the Node.js to run it.
    */
  private def path: (String, String) =
    val directory = executable.getParentFile.getAbsolutePath
    val rest      = sys.env.get("PATH").orElse(sys.env.get("Path"))
    "PATH" -> (directory +: rest.toSeq).mkString(java.io.File.pathSeparator)
