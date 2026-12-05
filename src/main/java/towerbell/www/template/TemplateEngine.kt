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

package towerbell.www.template

import towerbell.Proto
import towerbell.configuration.ConfigurationManager
import towerbell.configuration.SilenceManager
import towerbell.schedule.Schedule
import towerbell.schedule.ScheduleManager
import towerbell.tune.Tune
import towerbell.tune.TuneManager
import towerbell.tune.TuneSelectorManager
import java.io.File
import java.util.logging.Logger
import kotlin.collections.plus

class TemplateEngine(
  private val fixedConfig: Proto.FixedConfig,
  scheduleManager: ScheduleManager,
  silenceManager: SilenceManager,
  configurationManager: ConfigurationManager,
  tuneManager: TuneManager,
  tuneSelectorManager: TuneSelectorManager) {
  private val templateDirectory = File(fixedConfig.templateDirectory)
  private val placeholderRegex = Regex("""\$[A-Z_0-9]+""")

  private var ringTemplate = ""
  private val ringReplacements = RingReplacements(
    fixedConfig.pitchConfigList,
    scheduleManager,
    silenceManager)

  private var configTemplate = ""
  private val configReplacements = ConfigReplacements(configurationManager)

  private var homeTemplate = ""
  private val homeReplacements = HomeReplacements(scheduleManager, silenceManager)

  private var scheduleTemplate = ""
  private val addScheduleReplacements = AddScheduleReplacements(configurationManager)
  private val editScheduleReplacements = EditScheduleReplacements(configurationManager)

  private var tuneTemplate = ""
  private val addTuneReplacements = AddTuneReplacements()
  private val editTuneReplacements = EditTuneReplacements()

  private var tuneSelectorListTemplate = ""
  private val tuneSelectorListReplacements = TuneSelectorListReplacements(tuneSelectorManager)

  private var tuneListTemplate = ""
  private var tuneListReplacements = TuneListReplacements(tuneManager)

  private var commonReplacements = mapOf<String, String>()

  init {
    readTemplates()
  }

  fun getRingHtml() = expand(ringTemplate, ringReplacements.replacements + commonReplacements)
  fun getConfigHtml() = expand(configTemplate, configReplacements.replacements + commonReplacements)
  fun getHomeHtml() = expand(homeTemplate, homeReplacements.replacements + commonReplacements)
  fun getAddScheduleHtml() = expand(scheduleTemplate, addScheduleReplacements.replacements + commonReplacements)
  fun getEditScheduleHtml(schedule: Schedule) = expand(scheduleTemplate,
    editScheduleReplacements.getReplacements(schedule) + commonReplacements)
  fun getAddTuneHtml() = expand(tuneTemplate, addTuneReplacements.replacements + commonReplacements)
  fun getEditTuneHtml(tune: Tune) = expand(tuneTemplate,
    editTuneReplacements.getReplacements(tune) + commonReplacements)
  fun getTuneListHtml() = expand(tuneListTemplate, tuneListReplacements.replacements + commonReplacements)
  fun getTuneSelectorListHtml() = expand(tuneSelectorListTemplate,
    tuneSelectorListReplacements.replacements + commonReplacements)

  fun readTemplates() {
    ringTemplate = readFile("ring-template.html")
    configTemplate = readFile("config-template.html")
    homeTemplate = readFile("home-template.html")
    scheduleTemplate = readFile("schedule-template.html")
    tuneTemplate = readFile("tune-template.html")
    tuneListTemplate = readFile("tune-list-template.html")
    tuneSelectorListTemplate = readFile("tune-selector-list-template.html")
    val headerContents = expand(readFile("header.inc"),
      mapOf(
        "\$HEADER_TITLE" to fixedConfig.headerTitle,
        "\$HEADER_IMAGE_URL" to fixedConfig.headerImageUrl))
    commonReplacements = mapOf("\$HEADER" to headerContents,
      "\$TITLE" to fixedConfig.headerTitle)
  }

  private fun expand(template: String, replacements: Map<String, String>): String {
    return template.replace(placeholderRegex) { match ->
      replacements[match.value] ?: run {
        logger.warning("No replacement for placeholder ${match.value}")
        ""
      }
    }
  }

  private fun readFile(fileName: String): String {
    val templateFile = File(templateDirectory, fileName)
    if (!templateFile.exists()) {
      logger.warning("Could not find file ${templateFile.absolutePath}")
    }
    return templateFile.readText()
  }

  private companion object {
    val logger: Logger = Logger.getLogger(TemplateEngine::class.java.name)
  }
}