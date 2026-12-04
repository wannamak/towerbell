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

import towerbell.configuration.ConfigurationManager
import towerbell.schedule.RingType
import towerbell.schedule.Schedule
import towerbell.www.ScheduleFormatter
import java.time.LocalTime

class EditScheduleReplacements(val configurationManager: ConfigurationManager) {
  private val jsFactory = JavaScriptFactory()

  fun getReplacements(schedule: Schedule) = mapOf(
      "\$ADD_OR_EDIT" to "Edit",
      "\$ADD_OR_UPDATE" to "Update",
      "\$ADD_OR_UPDATE_FUNCTION_NAME" to "onUpdate",
      "\$FINAL_SCRIPT" to getFinalScriptForEdit(schedule))

  private fun getFinalScriptForEdit(schedule: Schedule): String {
    // These values aren't quoted in the JavaScript.
    val numRings = schedule.numRings ?: 0
    val checkedMap = buildMap {
      putAll(schedule.daysOfWeek.associate { it.name.lowercase() to true })
      if (schedule.ringType == RingType.HOUR_NUMBER) {
        put("ishourly", true)
      } else if (schedule.ringType == RingType.NUM_RINGS && numRings > 0) {
        put("isspecified", true)
      } else {
        put("istune", true)
      }
    }

    // These values are quoted in the JavaScript.
    val valueMap = buildMap {
      if (schedule.ringType == RingType.NUM_RINGS && numRings > 0) {
        put("numrings", numRings.toString())
      }

      if (schedule.periodMinutes > 0) {
        put("periodminutes", schedule.periodMinutes.toString())
      }

      schedule.startTime.let { putTime("start", it) }
      schedule.endTime?.let { putTime("end", it) }

      val silenceDurationMillis = schedule.silenceDurationMillis ?:
          configurationManager.defaultSilenceDurationMillis
      put("silence", ScheduleFormatter.formatMilliseconds(silenceDurationMillis))
      put("scheduleid", schedule.scheduleId.toString())
      put("isenabled", if (schedule.isEnabled) "1" else "0")
    }

    return jsFactory.setPropertyScript("checked", checkedMap) +
        jsFactory.setPropertyScript("value", valueMap)
  }

  private fun MutableMap<String, Any>.putTime(prefix: String, time: LocalTime) {
    val isAm = time.hour < 12
    val hour = (time.hour % 12).takeIf { it != 0 } ?: 12
    put("${prefix}hour", hour.toString())
    put("${prefix}minute", String.format("%02d", time.minute))
    put("${prefix}ampm", if (isAm) "am" else "pm")
  }
}