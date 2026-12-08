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

import towerbell.ColumnUpdater
import towerbell.Proto
import towerbell.schedule.Schedule
import java.sql.DriverManager
import java.sql.SQLException
import java.time.DayOfWeek
import java.util.logging.Level
import java.util.logging.Logger

class TuneManager(val fixedConfig: Proto.FixedConfig) {
  private val logger: Logger = Logger.getLogger(TuneManager::class.java.name)

  fun getAllTunes(): List<Tune> {
    val url = "jdbc:sqlite:${fixedConfig.databasePath}"
    try {
      DriverManager.getConnection(url).use { conn ->
        conn.createStatement().use { stmt ->
          stmt.executeQuery(
            "SELECT * FROM Tune ORDER BY TuneName").use { rs ->
            return buildList {
              while (rs.next()) {
                add(Tune.createFromResultSet(rs))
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

  fun getTune(tuneId: Int): Tune? {
    val url = "jdbc:sqlite:${fixedConfig.databasePath}"
    try {
      DriverManager.getConnection(url).use { conn ->
        conn.prepareStatement("SELECT * FROM Tune WHERE TuneId = ?").use { stmt ->
          stmt.setInt(1, tuneId)
          stmt.executeQuery().use { rs ->
            if (rs.next()) {
             return Tune.createFromResultSet(rs)
            }
          }
        }
      }
    } catch (e: SQLException) {
      logger.log(Level.WARNING, "Tune reload failed", e)
    }
    return null
  }

  fun addNewTune(tune: Tune) {
    val url = "jdbc:sqlite:${fixedConfig.databasePath}"
    val sql = "INSERT INTO Tune (TuneName, TempoNoteValue, " +
        "BeatsPerMinute, KeySignatureNote, KeySignatureAccidental, " +
        "KeySignatureMode, LilyPondRelativeNote, TuneNotes) VALUES " +
        "(?, ?, ?, ?, ?, ?, ?, ?)"
    try {
      DriverManager.getConnection(url).use { conn ->
        conn.prepareStatement(sql).use { stmt ->
          var index = 1
          stmt.setString(index++, tune.tuneName)
          stmt.setInt(index++, tune.tempoNoteValue)
          stmt.setInt(index++, tune.beatsPerMinute)
          stmt.setString(index++, tune.keySignatureNote)
          stmt.setString(index++, tune.keySignatureAccidental)
          stmt.setString(index++, tune.keySignatureMode)
          stmt.setString(index++, tune.lilyPondRelativeNote)
          stmt.setString(index++, tune.tuneNotes)
          stmt.executeUpdate()
        }
      }
    } catch (e: SQLException) {
      logger.log(Level.WARNING, "Failed to save tune $tune", e)
    }
  }

  fun updateTune(newTune: Tune): Boolean {
    val url = String.format("jdbc:sqlite:%s", fixedConfig.getDatabasePath())
    try {
      DriverManager.getConnection(url).use { conn ->
        val updater = ColumnUpdater(conn, "Tune", "TuneId", newTune.tuneId)
        return true
      }
    } catch (e: SQLException) {
      logger.log(Level.WARNING, "Error updating tune", e)
      return false
    }
  }

  fun deleteTune(tuneId: Int) {
    val url = String.format("jdbc:sqlite:%s", fixedConfig.getDatabasePath())
    val sql = "DELETE FROM Tune WHERE TuneId = ?"
    try {
      DriverManager.getConnection(url).use { conn ->
        conn.prepareStatement(sql).use { stmt ->
          stmt.setInt(1, tuneId)
          stmt.executeUpdate()
        }
      }
    } catch (e: SQLException) {
      logger.log(Level.WARNING, "Error deleting tune", e)
    }
  }
}