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

import towerbell.configuration.SilenceManager
import towerbell.schedule.RingType
import towerbell.schedule.ScheduleManager
import towerbell.schedule.ScheduledRing
import towerbell.www.TimeFormatter
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

open class InfoBoxReplacements(
  private val scheduleManager: ScheduleManager,
  private val silenceManager: SilenceManager) {

  private val timeFormatter = TimeFormatter()

  open val replacements: Map<String, String>
    get() = getInfoBoxReplacements()

  private fun getInfoBoxReplacements(): Map<String, String> {
    val nextScheduledRing = scheduleManager.nextRing
    val nextRingTime = nextScheduledRing?.ringTime

    return mapOf(
      "\$ISO_NOW" to ZonedDateTime.now().toIsoString(),
      "\$ISO_NEXT_RING_MAYBE_EMPTY" to nextRingTime?.toIsoString().orEmpty(),
      "\$NEXT_RING_OVERRIDE_STRING_MAYBE_EMPTY" to
          getNextRingOverrideString(nextScheduledRing).orEmpty(),
      "\$NEXT_RING_NUM_RINGS" to
          getNextRingNumRingsString(nextScheduledRing).orEmpty()
    )
  }

  private fun getNextRingOverrideString(nextRing: ScheduledRing?): String? {
    val lastSilenced = silenceManager.lastSilenced
    return when {
      lastSilenced != null -> "Silenced since ${timeFormatter.formatZonedDateTime(lastSilenced)}"
      nextRing?.ringTime == null -> "No rings scheduled"
      else -> null
    }
  }

  private fun getNextRingNumRingsString(nextRing: ScheduledRing?): String? {
    val schedule = nextRing?.schedule ?: return null
    val ringTime = nextRing.ringTime

    val numRings = when {
      schedule.ringType == RingType.HOUR_NUMBER && ringTime != null -> if (ringTime.hour % 12 == 0) 12 else ringTime.hour % 12
      schedule.ringType == RingType.NUM_RINGS && (schedule.numRings ?: 0) > 0 -> schedule.numRings
      else -> return null
    }

    return "$numRings ring${if (numRings == 1) "" else "s"} in "
  }

  private fun ZonedDateTime.toIsoString(): String =
    truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
}