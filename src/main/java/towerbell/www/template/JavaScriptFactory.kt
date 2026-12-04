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

class JavaScriptFactory {
  private fun Any?.toJsLiteral(): String = when (this) {
    null -> "null"
    is Boolean, is Number -> toString()
    else -> "'${toString().escapeJs()}'"
  }

  fun setPropertyScript(property: String, fields: Map<String, Any?>): String =
    fields.entries.joinToString(separator = "") { (id, value) ->
      "document.getElementById('$id').$property = ${value.toJsLiteral()};\n"
    }

  private fun String.escapeJs(): String = buildString {
    for (c in this@escapeJs) {
      when (c) {
        '\\' -> append("\\\\")
        '\'' -> append("\\'")
        '"' -> append("\\\"")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '<' -> append("\\u003C")   // prevents "</script>" from closing the script block
        else -> append(c)
      }
    }
  }
}