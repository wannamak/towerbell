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
package towerbell.www.validate

import org.json.JSONException
import org.json.JSONObject
import towerbell.configuration.ConfigurationManager
import towerbell.schedule.RingType
import towerbell.schedule.Schedule
import towerbell.schedule.ScheduleFactory
import towerbell.www.ApiServlet.Companion.UNEXPECTED_ERROR
import towerbell.www.ValidationResult
import towerbell.www.failure
import towerbell.www.toIntOr
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.logging.Level
import java.util.logging.Logger

class ScheduleRequestValidator(
  private val configurationManager: ConfigurationManager,
) {
  private val scheduleFactory = ScheduleFactory()
  private val logger = Logger.getLogger(ScheduleRequestValidator::class.java.name)

  fun validateScheduleRequest(obj: JSONObject): ValidationResult<Schedule> {
    try {
      val daysOfWeek = DayOfWeek.entries
        .filter { day ->
          val key = day.toString().lowercase()
          obj.has(key) && obj.getString(key) == "on"
        }
        .toSet()

      if (daysOfWeek.isEmpty()) {
        return failure("Please select at least one day of the week.",
          "sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday")
      }

      val startTime =
        when (val result = buildLocalTime(obj, "starthour", "startminute", "startampm")) {
          is ValidationResult.Failure -> return result
          is ValidationResult.Success ->
            result.value ?: return failure(
              "Please specify a start time.", "starthour", "startminute", "startampm")
        }

      if (!obj.has("ringtype")) {
        return failure("Please specify a ring type.", "ring-radio-div")
      }
      val ringType = RingType.valueOf(obj.getString("ringtype"))

      val endTime =
        when (val result = buildLocalTime(obj, "endhour", "endminute", "endampm")) {
          is ValidationResult.Success -> result.value
          is ValidationResult.Failure -> null
        }
      if (endTime != null && !endTime.isAfter(startTime)) {
        return failure("End time must be after start time.", "endhour", "endminute", "endampm")
      }

      val periodMinutes = obj.getString("periodminutes").toIntOr(0)

      val numRings =
        if (ringType == RingType.NUM_RINGS) {
          obj.getString("numrings").toIntOr(0)
        } else {
          null
        }

      var ringDurationMillis: Int? = null
      var silenceDurationMillis: Int? = null
      if (ringType == RingType.HOUR_NUMBER || ringType == RingType.NUM_RINGS) {
        ringDurationMillis = configurationManager.ringDurationMillis

        val silenceMillis = toMillis(obj.getString("silence"))
        if (silenceMillis == 0) {
          return failure("Please specify a silence duration.", "silence")
        }
        silenceDurationMillis = silenceMillis
      }

      var tuneSelectorId: Int? = null
      if (ringType == RingType.TUNE) {
        val id = obj.getString("tuneselectorid").toIntOr(-1)
        if (id == -1) {
          return failure("Please specify a tune.", "tuneselectorid")
        }
        tuneSelectorId = id
      }

      val scheduleId =
        if (obj.has("scheduleid")) obj.getString("scheduleid").toIntOr(0) else 0

      val isEnabled = obj.has("isenabled") && obj.getString("isenabled") == "1"

      return ValidationResult.Success(
        scheduleFactory.createFromFields(
          scheduleId,
          daysOfWeek, startTime, endTime, periodMinutes,
          isEnabled, ringType,
          numRings, ringDurationMillis, silenceDurationMillis,
          tuneSelectorId))
    } catch (e: JSONException) {
      logger.log(Level.WARNING, "Validation exception", e)
      return failure(UNEXPECTED_ERROR)
    }
  }

  /* Success(null) means no time was supplied at all. */
  private fun buildLocalTime(
    obj: JSONObject, hourKey: String, minuteKey: String, ampmKey: String
  ): ValidationResult<LocalTime?> {
    if (!obj.has(hourKey) && !obj.has(minuteKey) && !obj.has(ampmKey)) {
      return ValidationResult.Success(null)
    }
    if (obj.getString(hourKey).isEmpty() &&
      obj.getString(minuteKey).isEmpty() &&
      obj.getString(ampmKey).isEmpty()) {
      return ValidationResult.Success(null)
    }
    var hour = obj.getString(hourKey).toIntOr(-1)
    if (hour == -1) {
      return failure("Invalid hour value", hourKey)
    }
    val minute = obj.getString(minuteKey).toIntOr(-1)
    if (minute == -1) {
      return failure("Invalid minute value", minuteKey)
    }
    val ampm = obj.getString(ampmKey)
    if (ampm != "am" && ampm != "pm") {
      return failure("Invalid am/pm value", ampmKey)
    }
    if (ampm == "pm" && hour < 12) {
      hour += 12
    }
    if (ampm == "am" && hour == 12) {
      hour = 0
    }
    return ValidationResult.Success(LocalTime.of(hour, minute))
  }

  /** Returns 0 on error. */
  private fun toMillis(s: String?): Int {
    val seconds = s?.toFloatOrNull() ?: return 0
    return if (seconds <= 0) 0 else (seconds * 1000).toInt()
  }
}