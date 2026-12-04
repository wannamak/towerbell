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

package towerbell.tune

import towerbell.Proto
import towerbell.schedule.Schedule
import java.sql.DriverManager
import java.sql.SQLException
import java.time.DayOfWeek
import java.util.logging.Level
import java.util.logging.Logger

class TuneSelectorManager(val fixedConfig: Proto.FixedConfig) {
  private val logger: Logger = Logger.getLogger(TuneManager::class.java.name)

  fun getAllTuneSelectors(): List<TuneSelector> {
    val url = "jdbc:sqlite:${fixedConfig.databasePath}"
    try {
      DriverManager.getConnection(url).use { conn ->
        conn.createStatement().use { stmt ->
          stmt.executeQuery(
            "SELECT * FROM TuneSelector ORDER BY TuneSelectorName").use { rs ->
            return buildList {
              while (rs.next()) {
                add(TuneSelector.createFromResultSet(rs))
              }
            }
          }
        }
      }
    } catch (e: SQLException) {
      logger.log(Level.WARNING, "Tune reload failed", e)
      return emptyList()
    }
  }
}