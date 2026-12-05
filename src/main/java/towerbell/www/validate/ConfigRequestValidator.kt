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
import towerbell.www.ApiServlet.Companion.UNEXPECTED_ERROR
import towerbell.www.ValidationResult
import towerbell.www.failure
import towerbell.www.toIntOr
import java.util.logging.Level
import java.util.logging.Logger

data class ConfigRequest(
  val webAuthenticationUsername: String,
  val webAuthenticationPassword: String,
  val ringDurationMillis: Int,
  val defaultSilenceDurationMillis: Int)

class ConfigRequestValidator {
  private val logger = Logger.getLogger(ConfigRequestValidator::class.java.name)

  fun validateConfigRequest(obj: JSONObject): ValidationResult<ConfigRequest> {
    try {
      val username = obj.getString("webauthenticationusername")
      if (username.isEmpty()) {
        return failure("Please specify a username.", "webauthenticationusername")
      }
      val password = obj.getString("webauthenticationpassword")
      if (password.isEmpty()) {
        return failure("Please specify a password.", "webauthenticationpassword")
      }

      val ringDurationMillis = obj.getString("ringdurationmillis").toIntOr(0)
      if (ringDurationMillis !in 1..30000) {
        return failure("Invalid ring duration", "ringdurationmillis")
      }

      val defaultSilenceDurationMillis =
        obj.getString("defaultsilencedurationmillis").toIntOr(0)
      if (defaultSilenceDurationMillis == 0) {
        return failure(
          "Please specify a default silence duration.", "defaultsilencedurationmillis")
      }
      return ValidationResult.Success(
        ConfigRequest(username, password, ringDurationMillis, defaultSilenceDurationMillis))
    } catch (e: JSONException) {
      logger.log(Level.WARNING, e.message, e)
      return failure(UNEXPECTED_ERROR)
    }
  }
}