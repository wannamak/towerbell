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

class AddTuneReplacements {
  val replacements: Map<String, String>
    get() = mapOf(
      "\$ADD_OR_EDIT" to "Add New",
      "\$ADD_OR_UPDATE" to "Add",
      "\$ADD_OR_UPDATE_FUNCTION_NAME" to "onAdd",
      "\$RENDERED_IMAGE_TAG" to "",
      "\$FINAL_SCRIPT" to getFinalScriptForAdd())

  private fun getFinalScriptForAdd(): String = buildString {
    appendLine("document.getElementById('temponotevalue').value = 4;")
    appendLine("document.getElementById('beatsperminute').value = 80;")
  }
}