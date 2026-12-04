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
import towerbell.www.ScheduleFormatter

class AddScheduleReplacements(val configurationManager: ConfigurationManager) {
  val replacements: Map<String, String>
    get() = mapOf(
      "\$ADD_OR_EDIT" to "Add New",
      "\$ADD_OR_UPDATE" to "Add",
      "\$ADD_OR_UPDATE_FUNCTION_NAME" to "onAdd",
      "\$FINAL_SCRIPT" to getFinalScriptForAdd())

  private fun getFinalScriptForAdd(): String = buildString {
    val silence = ScheduleFormatter.formatMilliseconds(configurationManager.defaultSilenceDurationMillis)
    appendLine("document.getElementById('silence').value = '$silence';")
    appendLine("document.getElementById('isenabled').value = '1';")
  }
}