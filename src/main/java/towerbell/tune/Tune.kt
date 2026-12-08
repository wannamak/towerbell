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

import java.security.MessageDigest
import java.sql.ResultSet

@OptIn(ExperimentalStdlibApi::class)
data class Tune(
  val tuneId: Int,
  val tuneName: String,
  val tempoNoteValue: Int,
  val beatsPerMinute: Int,
  val keySignatureNote: String,
  val keySignatureAccidental: String,
  val keySignatureMode: String,
  val lilyPondRelativeNote: String,
  val tuneNotes: String) {
  val scoreHash: String by lazy {
    val digest = MessageDigest.getInstance("SHA-256")
    for (field in listOf(tempoNoteValue.toString(), beatsPerMinute.toString(),
      keySignatureNote, keySignatureAccidental, keySignatureMode,
      lilyPondRelativeNote, tuneNotes)) {
      digest.update(field.toByteArray(Charsets.UTF_8))
      digest.update(0)
    }
    digest.digest().toHexString()
  }

  companion object {
    fun createFromResultSet(rs: ResultSet): Tune {
      val tuneId = rs.getInt("TuneId")
      val tuneName = rs.getString("TuneName")
      val tempoNoteValue = rs.getInt("TempoNoteValue")
      val beatsPerMinute = rs.getInt("BeatsPerMinute")
      val keySignatureNote = rs.getString("KeySignatureNote")
      val keySignatureAccidental = rs.getString("KeySignatureAccidental")
      val keySignatureMode = rs.getString("KeySignatureMode")
      val lilyPondRelativeNote = rs.getString("LilyPondRelativeNote")
      val tuneNotes = rs.getString("TuneNotes")

      return Tune(
        tuneId, tuneName, tempoNoteValue, beatsPerMinute, keySignatureNote,
        keySignatureAccidental, keySignatureMode, lilyPondRelativeNote, tuneNotes)
    }

    fun createFromFields(tuneName: String, tempoNoteValue: Int, beatsPerMinute: Int,
                         keySignatureNote: String, keySignatureAccidental: String,
                         keySignatureMode: String, lilyPondRelativeNote: String,
                         tuneNotes: String): Tune {
      return Tune(0, tuneName, tempoNoteValue, beatsPerMinute,
        keySignatureNote, keySignatureAccidental, keySignatureMode,
        lilyPondRelativeNote, tuneNotes)
    }
  }
}