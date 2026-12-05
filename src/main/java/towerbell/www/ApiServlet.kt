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

import jakarta.servlet.http.HttpServlet
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.eclipse.jetty.security.HashLoginService
import org.eclipse.jetty.security.UserStore
import org.eclipse.jetty.util.security.Credential
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import towerbell.configuration.ConfigurationManager
import towerbell.configuration.SilenceManager
import towerbell.music.Pitch
import towerbell.ringer.BellRinger
import towerbell.schedule.RingType
import towerbell.schedule.Schedule
import towerbell.schedule.ScheduleFactory
import towerbell.schedule.ScheduleManager
import towerbell.tune.RenderCache
import towerbell.tune.Tune
import towerbell.tune.TuneManager
import towerbell.tune.TuneRenderer
import towerbell.www.WebServerThread.AUTH_ROLE
import java.io.File
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.logging.Level
import java.util.logging.Logger

class ApiServlet(
  private val scheduleManager: ScheduleManager,
  private val configurationManager: ConfigurationManager,
  private val silenceManager: SilenceManager,
  private val loginService: HashLoginService,
  private val bellRinger: BellRinger,
  private val tuneManager: TuneManager,
  private val tuneRenderer: TuneRenderer,
  private val renderCache: RenderCache,
) : HttpServlet() {
  private val logger = Logger.getLogger(ApiServlet::class.java.name)

  private val scheduleFactory = ScheduleFactory()
  private val pathUtil = PathUtil()
  private val tempRenderDirectory = File(System.getProperty("java.io.tmpdir"), "render")

  override fun init() {
    tempRenderDirectory.mkdirs()
    tempRenderDirectory.deleteOnExit()
  }

  override fun doPost(req: HttpServletRequest, res: HttpServletResponse) {
    try {
      when (val path = req.pathInfo) {
        "/schedule/delete" -> handleScheduleDelete(req, res)
        "/schedule/add" -> handleScheduleAddOrUpdate(req, res, isAdd = true)
        "/schedule/update" -> handleScheduleAddOrUpdate(req, res, isAdd = false)
        "/tune/render" -> handleGenerateTune(req, res)
        "/ring" -> handleRing(req, res)
        "/config" -> handleConfigUpdate(req, res)
        "/silence" -> handleSilence(req, res)
        "/enable" -> handleEnabled(req, res)
        else -> {
          logger.warning("Unhandled path: $path")
          sendBadRequest(res, UNEXPECTED_ERROR, emptyList())
        }
      }
    } catch (e: Exception) {
      logger.log(Level.WARNING, e.message, e)
      sendBadRequest(res, UNEXPECTED_ERROR, emptyList())
    }
  }

  override fun doGet(req: HttpServletRequest, res: HttpServletResponse) {
    if (req.pathInfo == null) {
      res.sendError(HttpServletResponse.SC_NOT_FOUND)
      return
    }
    if (req.pathInfo.startsWith("/tune/render/")) {
      val tune = pathUtil.parseIdFromPathSuffix(req.pathInfo)?.let { tuneManager.getTune(it) }
      if (tune != null) {
        res.contentType = "image/svg+xml;charset=UTF-8"
        res.writer.write(renderCache.render(tune))
        return
      }
    }
    res.sendError(HttpServletResponse.SC_NOT_FOUND)
  }

  private fun handleScheduleDelete(req: HttpServletRequest, res: HttpServletResponse) {
    val obj = readJson(req)
    scheduleManager.deleteSchedule(obj.getInt("id"))
    res.status = HttpServletResponse.SC_OK
  }

  private fun handleRing(req: HttpServletRequest, res: HttpServletResponse) {
    val obj = readJson(req)
    val result = bellRinger.singleRing(
      Pitch.fromString(obj.getString("pitchName")),
      obj.getInt("strikeDurationMs"),
      obj.getInt("pauseDurationMs"),
      obj.getInt("retractDurationMs"))
    if (result.success) {
      res.status = HttpServletResponse.SC_OK
    } else {
      sendBadRequest(res, result.errorMessage ?: UNEXPECTED_ERROR, emptyList())
    }
  }

  private fun handleScheduleAddOrUpdate(
    req: HttpServletRequest, res: HttpServletResponse, isAdd: Boolean) {
    when (val result = validateSchedule(readJson(req))) {
      is ValidationResult.Failure ->
        sendBadRequest(res, result.errorMessage, result.errorFields)
      is ValidationResult.Success -> {
        if (isAdd) {
          scheduleManager.addNewSchedule(result.value)
        } else if (!scheduleManager.updateSchedule(result.value)) {
          sendBadRequest(res, UNEXPECTED_ERROR, emptyList())
          return
        }
        res.status = HttpServletResponse.SC_OK
      }
    }
  }

  private fun handleGenerateTune(req: HttpServletRequest, res: HttpServletResponse) {
    val obj = readJson(req)
    val tune = Tune(
      -1,
      "unnamed",
      obj.getNumber("tempoNoteValue").toInt(),
      obj.getNumber("beatsPerMinute").toInt(),
      obj.getString("keysignaturenote"),
      obj.getString("keysignatureaccidental"),
      obj.getString("keysignaturemode"),
      obj.getString("lilypondrelativenote"),
      obj.getString("tunenotes"))
    res.contentType = "image/svg+xml;charset=UTF-8"
    res.writer.write(tuneRenderer.render(tune, tempRenderDirectory))
  }

  private data class BellConfig(
    val webAuthenticationUsername: String,
    val webAuthenticationPassword: String,
    val ringDurationMillis: Int,
    val defaultSilenceDurationMillis: Int)

  private fun handleConfigUpdate(req: HttpServletRequest, res: HttpServletResponse) {
    when (val result = validateConfig(readJson(req))) {
      is ValidationResult.Failure ->
        sendBadRequest(res, result.errorMessage, result.errorFields)
      is ValidationResult.Success -> {
        val config = result.value
        val isAuthChange =
          config.webAuthenticationUsername != configurationManager.webAuthenticationUsername ||
              config.webAuthenticationPassword != configurationManager.webAuthenticationPassword
        if (!configurationManager.update(
            config.webAuthenticationUsername,
            config.webAuthenticationPassword,
            config.ringDurationMillis,
            config.defaultSilenceDurationMillis)) {
          sendBadRequest(res, UNEXPECTED_ERROR, emptyList())
          return
        }

        if (isAuthChange) {
          val userStore = UserStore()
          userStore.addUser(
            configurationManager.webAuthenticationUsername,
            Credential.getCredential(configurationManager.webAuthenticationPassword),
            AUTH_ROLE)
          loginService.setUserStore(userStore)
        }

        res.status = HttpServletResponse.SC_OK
      }
    }
  }

  private fun handleSilence(req: HttpServletRequest, res: HttpServletResponse) {
    val obj = readJson(req)
    try {
      silenceManager.update(obj.getBoolean("silence"))
      res.status = HttpServletResponse.SC_OK
    } catch (e: JSONException) {
      logger.log(Level.WARNING, e.message, e)
      sendBadRequest(res, UNEXPECTED_ERROR, emptyList())
    }
  }

  private fun handleEnabled(req: HttpServletRequest, res: HttpServletResponse) {
    val obj = readJson(req)
    val scheduleId = obj.getInt("scheduleId")
    val isEnabled = obj.getBoolean("isEnabled")
    if (scheduleManager.updateEnabled(scheduleId, isEnabled)) {
      res.status = HttpServletResponse.SC_OK
    } else {
      sendBadRequest(res, UNEXPECTED_ERROR, emptyList())
    }
  }

  private fun readJson(req: HttpServletRequest) = JSONObject(JSONTokener(req.inputStream))

  private fun sendBadRequest(
    res: HttpServletResponse, errorMessage: String, errorFields: List<String>) {
    res.status = HttpServletResponse.SC_BAD_REQUEST
    val response = JSONObject()
    response.put("errorFields", JSONArray(errorFields))
    response.put("errorMessage", errorMessage)

    res.contentType = "application/json"
    res.writer.write(response.toString())
  }

  private sealed interface ValidationResult<out T> {
    class Success<out T>(val value: T) : ValidationResult<T>

    class Failure(
      val errorMessage: String,
      val errorFields: List<String>) : ValidationResult<Nothing>
  }

  private fun failure(errorMessage: String, vararg errorFields: String) =
    ValidationResult.Failure(errorMessage, errorFields.toList())

  private fun validateSchedule(obj: JSONObject): ValidationResult<Schedule> {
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

      val periodMinutes = parseIntOrDefault(obj.getString("periodminutes"), 0)

      val numRings =
        if (ringType == RingType.NUM_RINGS) {
          parseIntOrDefault(obj.getString("numrings"), 0)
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
        val id = parseIntOrDefault(obj.getString("tuneselectorid"), -1)
        if (id == -1) {
          return failure("Please specify a tune.", "tuneselectorid")
        }
        tuneSelectorId = id
      }

      val scheduleId =
        if (obj.has("scheduleid")) parseIntOrDefault(obj.getString("scheduleid"), 0) else 0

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
    var hour = parseIntOrDefault(obj.getString(hourKey), -1)
    if (hour == -1) {
      return failure("Invalid hour value", hourKey)
    }
    val minute = parseIntOrDefault(obj.getString(minuteKey), -1)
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

  private fun validateConfig(obj: JSONObject): ValidationResult<BellConfig> {
    try {
      val username = obj.getString("webauthenticationusername")
      if (username.isEmpty()) {
        return failure("Please specify a username.", "webauthenticationusername")
      }
      val password = obj.getString("webauthenticationpassword")
      if (password.isEmpty()) {
        return failure("Please specify a password.", "webauthenticationpassword")
      }

      val ringDurationMillis = parseIntOrDefault(obj.getString("ringdurationmillis"), 0)
      if (ringDurationMillis <= 0 || ringDurationMillis > 30000) {
        return failure("Invalid ring duration", "ringdurationmillis")
      }

      val defaultSilenceDurationMillis =
        parseIntOrDefault(obj.getString("defaultsilencedurationmillis"), 0)
      if (defaultSilenceDurationMillis == 0) {
        return failure(
          "Please specify a default silence duration.", "defaultsilencedurationmillis")
      }
      return ValidationResult.Success(
        BellConfig(username, password, ringDurationMillis, defaultSilenceDurationMillis))
    } catch (e: JSONException) {
      logger.log(Level.WARNING, e.message, e)
      return failure(UNEXPECTED_ERROR)
    }
  }

  private fun parseIntOrDefault(s: String, defaultValue: Int): Int =
    s.toIntOrNull() ?: defaultValue

  /** Returns 0 on error. */
  private fun toMillis(s: String?): Int {
    val seconds = s?.toFloatOrNull() ?: return 0
    return if (seconds <= 0) 0 else (seconds * 1000).toInt()
  }

  private companion object {
    const val UNEXPECTED_ERROR = "An unexpected error occurred."
  }
}