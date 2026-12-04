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
package towerbell.www

import towerbell.schedule.RingType
import towerbell.schedule.Schedule
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.*

class ScheduleFormatter {
  fun format(schedule: Schedule): String = buildList {
    add("""<div class="row">""")

    val enableChecked = if (schedule.isEnabled) "checked" else ""
    add("""  <div class="cell checkbox"><input type="checkbox" $enableChecked """
        + """onChange="onEnableChanged(${schedule.scheduleId}, this);"></div>""")

    for (dayOfWeek in DAYS_OF_WEEK) {
      val enableDayOfWeek = if (schedule.daysOfWeek.contains(dayOfWeek)) "checked" else ""
      add("""  <div class="cell checkbox"><input type="checkbox" $enableDayOfWeek disabled></div>""")
    }

    add("""  <div class="cell" style="text-align: right;">${formatLocalTime(schedule.startTime)}</div>""")

    add("""  <div class="cell">""")
    when (schedule.ringType) {
      RingType.NUM_RINGS -> {
        val numRings = schedule.numRings ?: 0
        add("$numRings ring${if (numRings > 1) "s" else ""}")
      }
      RingType.HOUR_NUMBER -> {
        add("hour-number")
      }
      RingType.TUNE -> {
        add(schedule.tuneSelectorName)
      }
    }
    add("</div>")

    add("""  <div class="cell">${formatPeriodMinutes(schedule.periodMinutes)}</div>""")

    add("""  <div class="cell" style="text-align: right;">${formatLocalTime(schedule.endTime)}</div>""")

    add("""  <div class="cell">""")
    add("""<a onclick="onUpdate(${schedule.scheduleId});"><img alt="Update" src="/static/update.png"></a>""")
    add("""<a onclick="onDelete(${schedule.scheduleId});"><img alt="Delete" src="/static/delete.png"></a>""")
    add("</div>")

    add("</div>")
  }.joinToString(separator = "\n")

  fun formatLocalTime(localTime: LocalTime?): String {
    return localTime?.format(localTimeFormatter)?.lowercase(Locale.getDefault()) ?: ""
  }

  fun formatPeriodMinutes(periodMinutes: Int): String =
    when {
      periodMinutes == 0 -> ""
      periodMinutes == 1 -> "1 minute"
      periodMinutes < 60 -> "$periodMinutes minutes"
      else -> {
        val numHours = periodMinutes / 60
        val periodMinutes = periodMinutes % 60
        if (periodMinutes == 0) {
          "$numHours hour" + (if (numHours == 1) "" else "s")
        } else {
          "$numHours hour" + (if (numHours == 1) "" else "s") +
              ", $periodMinutes minute" + (if (periodMinutes == 1) "" else "s")
        }
      }
    }

  companion object {
    val DAYS_OF_WEEK = listOf(
      DayOfWeek.SUNDAY, DayOfWeek.MONDAY,
      DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
      DayOfWeek.SATURDAY
    )
    val localTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mma", Locale.ENGLISH)

    @JvmStatic
    fun formatMilliseconds(millis: Int): String {
      val raw = String.format("%f", millis / 1000.0)
      return raw.replace("0*$".toRegex(), "").replace("\\.$".toRegex(), "")
    }
  }
}
