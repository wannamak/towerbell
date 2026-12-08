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
import towerbell.tune.Tune
import towerbell.www.ApiServlet.Companion.UNEXPECTED_ERROR
import towerbell.www.ValidationResult
import towerbell.www.failure
import towerbell.www.toIntOr
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.logging.Level
import java.util.logging.Logger

class TuneRequestValidator {
  private val logger = Logger.getLogger(TuneRequestValidator::class.java.name)

  fun validateTuneRequest(obj: JSONObject): ValidationResult<Tune> {
    try {
      val tuneName = obj.requireString("tunename", "Please provide a tune name.") {
        failure -> return failure
      }
      val tempoNoteValue = obj.getInt("temponotevalue")
      val beatsPerMinute = obj.getInt("beatsperminute")
      val keySignatureNote = obj.getString("keysignaturenote")
      val keySignatureAccidental = obj.getString("keysignatureaccidental")
      val keySignatureMode = obj.getString("keysignaturemode")
      val notationRelativeNote = obj.requireString("lilypondrelativenote", "Please provide a relative note, such as g'.") {
        failure -> return failure
      }
      val tunenotes = obj.requireString("tunenotes", "Please provide tune note(s).") {
        failure -> return failure
      }
      return ValidationResult.Success(
        Tune.createFromFields(tuneName, tempoNoteValue, beatsPerMinute,
          keySignatureNote, keySignatureAccidental, keySignatureMode, notationRelativeNote, tunenotes))
    } catch (e: JSONException) {
      logger.log(Level.WARNING, "Validation exception", e)
      return failure(UNEXPECTED_ERROR)
    }
  }

  private inline fun JSONObject.requireString(key: String, message: String, onMissing: (ValidationResult<Nothing>) -> Nothing): String =
    optString(key).takeIf { it.isNotBlank() } ?: onMissing(failure(message, key))
}