/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package towerbell.tune

import towerbell.Proto
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import java.util.logging.Logger
import kotlin.io.path.absolutePathString
import kotlin.io.path.exists
import kotlin.io.path.moveTo
import kotlin.io.path.readText

class TuneRenderer(val fixedConfig: Proto.FixedConfig) {
  private val logger: Logger = Logger.getLogger(TuneRenderer::class.java.name)

  sealed interface RenderResult {
    data class Success(val svg: String) : RenderResult
    data class Failure(val errorMessage: String) : RenderResult
  }

  fun render(tune: Tune, directory: File): RenderResult {
    val source = generateLilyPondSource(tune)
    logger.fine("Rendering tune $tune with source:\n$source")
    val outputSvgWithoutSuffix = directory.toPath().resolve(tune.scoreHash)
    renderLilyPondSvg(source, outputSvgWithoutSuffix)?.let {
      return RenderResult.Failure(it)
    }
    return RenderResult.Success(
      outputSvgWithoutSuffix.resolveSibling("${tune.scoreHash}.svg").readText())
  }

  private fun generateLilyPondSource(tune: Tune): String {
    val keyModifier = when (tune.keySignatureAccidental) {
      "sharp" -> "s"
      "flat" -> "f"
      else -> ""
    }
    return """
      \version "2.24.0"
      \language "english"
      \paper {
        indent = 0\mm
        oddFooterMarkup = ##f
        oddHeaderMarkup = ##f
        bookTitleMarkup = ##f
        scoreTitleMarkup = ##f
      }

      global = {
        \key ${tune.keySignatureNote.lowercase()}${keyModifier} \${tune.keySignatureMode}
        \time 4/${tune.tempoNoteValue}
      }

      \new Staff {
        \global
        \relative ${tune.lilyPondRelativeNote} {
        ${tune.tuneNotes}
        }
      }
    """.trimIndent()
  }

  fun renderLilyPondSvg(lilypondSource: String, outputPathWithoutSuffix: Path): String? {
    val process = ProcessBuilder(
      fixedConfig.lilypond,
      "-dbackend=svg",
      "-dno-point-and-click",
      "-dcrop",
      "-o", outputPathWithoutSuffix.absolutePathString(),
      "-",
    )
      .redirectErrorStream(true)
      .start()

    process.outputStream.bufferedWriter().use { it.write(lilypondSource) }
    val log = process.inputStream.bufferedReader().readText()

    Files.writeString(File("/tmp/source.ly").toPath(), lilypondSource)

    return if (!process.waitFor(30, TimeUnit.SECONDS)) {
      process.destroyForcibly()
      "Render timed out"
    } else if (process.exitValue() != 0) {
      log.lineSequence()
        .filter { "error:" in it && "failed files" !in it }
        .map { it.substring(it.indexOf("error:")) }
        .joinToString("\n")
    } else {
      val svg = outputPathWithoutSuffix.resolveSibling("${outputPathWithoutSuffix.fileName}.svg")
      val croppedSvg = outputPathWithoutSuffix.resolveSibling("${outputPathWithoutSuffix.fileName}.cropped.svg")

      if (croppedSvg.exists()) {
        croppedSvg.moveTo(svg, overwrite = true)
      }
      null
    }
  }
}