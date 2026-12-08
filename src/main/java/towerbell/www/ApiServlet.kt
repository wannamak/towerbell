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
import towerbell.schedule.ScheduleManager
import towerbell.tune.RenderCache
import towerbell.tune.Tune
import towerbell.tune.TuneManager
import towerbell.tune.TuneRenderer
import towerbell.www.WebServerThread.AUTH_ROLE
import towerbell.www.validate.ConfigRequestValidator
import towerbell.www.validate.ScheduleRequestValidator
import towerbell.www.validate.TuneRequestValidator
import java.io.File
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

  private val configRequestValidator = ConfigRequestValidator()
  private val scheduleRequestValidator = ScheduleRequestValidator(configurationManager)
  private val tuneRequestValidator = TuneRequestValidator()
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
        "/tune/delete" -> handleTuneDelete(req, res)
        "/tune/add" -> handleTuneAddOrUpdate(req, res, isAdd = true)
        "/tune/update" -> handleTuneAddOrUpdate(req, res, isAdd = false)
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
        val renderResult = renderCache.render(tune)
        returnSvgOrError(renderResult, res)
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
    when (val result = scheduleRequestValidator.validateScheduleRequest(readJson(req))) {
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

  private fun handleTuneDelete(req: HttpServletRequest, res: HttpServletResponse) {
    val obj = readJson(req)
    tuneManager.deleteTune(obj.getInt("tuneId"))
    res.status = HttpServletResponse.SC_OK
  }

  private fun handleTuneAddOrUpdate(
    req: HttpServletRequest, res: HttpServletResponse, isAdd: Boolean) {
    when (val result = tuneRequestValidator.validateTuneRequest(readJson(req))) {
      is ValidationResult.Failure ->
        sendBadRequest(res, result.errorMessage, result.errorFields)
      is ValidationResult.Success -> {
        if (isAdd) {
          tuneManager.addNewTune(result.value)
        } else if (!tuneManager.updateTune(result.value)) {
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
    val renderResult = tuneRenderer.render(tune, tempRenderDirectory)
    returnSvgOrError(renderResult, res)
  }

  private fun returnSvgOrError(renderResult: TuneRenderer.RenderResult, res: HttpServletResponse) {
    when (renderResult) {
      is TuneRenderer.RenderResult.Success -> {
        res.contentType = "image/svg+xml;charset=UTF-8"
        res.writer.write(renderResult.svg)
      }
      is TuneRenderer.RenderResult.Failure -> {
        sendBadRequest(res, renderResult.errorMessage, emptyList())
      }
    }
  }

  private fun handleConfigUpdate(req: HttpServletRequest, res: HttpServletResponse) {
    when (val result = configRequestValidator.validateConfigRequest(readJson(req))) {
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

  companion object {
    const val UNEXPECTED_ERROR = "An unexpected error occurred."
  }
}