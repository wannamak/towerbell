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

package towerbell.www.template;

import towerbell.tune.Tune
import towerbell.tune.TuneManager

class TuneListReplacements(val tuneManager: TuneManager) {
  val replacements: Map<String, String>
    get() = mapOf("\$TUNES" to getFormattedTuneList())

  private fun getFormattedTuneList(): String =
    tuneManager.getAllTunes().joinToString(separator = "") { format(it) }

  private fun format(tune: Tune) = buildList {
    add("""<div class="row">""")

    add("""  <div class="cell">${tune.tuneName}</div>""")

    add("""  <div class="cell">Christmas</div>""")

    add("""  <div class="cell">""")
    add("""<a onclick="onUpdate(${tune.tuneId});"><img alt="Update" src="/static/update.png"></a>""")
    add("""<a onclick="onDelete(${tune.tuneId});"><img alt="Delete" src="/static/delete.png"></a>""")
    add("</div>")

    add("</div>")
  }.joinToString("\n")
}
