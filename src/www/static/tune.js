/*
 *  Licensed to the Apache Software Foundation (ASF) under one
 *  or more contributor license agreements.  See the NOTICE file
 *  distributed with this work for additional information
 *  regarding copyright ownership.  The ASF licenses this file
 *  to you under the Apache License, Version 2.0 (the
 *  "License"); you may not use this file except in compliance
 *  with the License.  You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing,
 *  software distributed under the License is distributed on an
 *   "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 *  KIND, either express or implied.  See the License for the
 *  specific language governing permissions and limitations
 *  under the License.
 */
function onGenerateScore() {
  const tunescoreElement = document.getElementById('tunescore')
  tunescoreElement.innerHTML = ''
  sendRequest('POST', '/api/tune/render', {
      tempoNoteValue: document.getElementById('temponotevalue').value,
      beatsPerMinute: document.getElementById('beatsperminute').value,
      keysignaturenote: document.getElementById('keysignaturenote').value,
      keysignatureaccidental: document.getElementById('keysignatureaccidental').value,
      keysignaturemode: document.getElementById('keysignaturemode').value,
      lilypondrelativenote: document.getElementById('lilypondrelativenote').value,
      tunenotes: document.getElementById('tunenotes').value,
    }, function(err, response) {
    if (err) {
      document.getElementById("errorMessage").innerText = (
          err.errorMessage || "An unexpected error occurred.");
    } else {
      tunescoreElement.innerHTML = response;
    }
  });
}

function onAdd() {
  onAddOrUpdate("/api/tune/add", "/tune");
}

function onUpdate() {
  onAddOrUpdate("/api/tune/update", "/tune");
}

function onCancel() {
  location.href = "/tune";
}