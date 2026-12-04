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
import towerbell.schedule.Schedule
import towerbell.tune.Tune
import towerbell.www.ScheduleFormatter
import java.time.LocalTime

class EditTuneReplacements() {
  private val jsFactory = JavaScriptFactory()

  fun getReplacements(tune: Tune) = mapOf(
      "\$ADD_OR_EDIT" to "Edit",
      "\$ADD_OR_UPDATE" to "Update",
      "\$ADD_OR_UPDATE_FUNCTION_NAME" to "onUpdate",
      "\$RENDERED_IMAGE_TAG" to "<img id='renderedscore' src='/api/tune/render/${tune.tuneId}'>",
      "\$FINAL_SCRIPT" to getFinalScriptForEdit(tune))

  private fun getFinalScriptForEdit(tune: Tune): String {
    val valueMap = buildMap {
      put("tuneid", tune.tuneId.toString())
      put("tunename", tune.tuneName)
      put("temponotevalue", tune.tempoNoteValue.toString())
      put("beatsperminute", tune.beatsPerMinute.toString())
      put("keysignaturenote", tune.keySignatureNote)
      put("keysignatureaccidental", tune.keySignatureAccidental)
      put("keysignaturemode", tune.keySignatureMode)
      put("lilypondrelativenote", tune.lilyPondRelativeNote)
      put("tunenotes", tune.tuneNotes)
    }

    return jsFactory.setPropertyScript("value", valueMap)
  }
}