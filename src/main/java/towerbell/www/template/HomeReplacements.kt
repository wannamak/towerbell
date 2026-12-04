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

package towerbell.www.template;

import towerbell.TowerBell
import towerbell.configuration.SilenceManager
import towerbell.schedule.ScheduleManager
import towerbell.www.ScheduleFormatter

class HomeReplacements(
  val scheduleManager: ScheduleManager,
  val silenceManager: SilenceManager) : InfoBoxReplacements(scheduleManager, silenceManager) {

  val scheduleFormatter = ScheduleFormatter()

  override val replacements: Map<String, String>
    get() = super.replacements + mapOf(
      "\$SCHEDULE" to getFormattedSchedule(),
      "\$VERSION" to "Version ${TowerBell.VERSION}",
      "\$SILENCE_CHECKED" to if (silenceManager.lastSilenced != null) "checked" else "")

  private fun getFormattedSchedule(): String =
    scheduleManager.schedules.joinToString(separator = "") { scheduleFormatter.format(it) }
}
