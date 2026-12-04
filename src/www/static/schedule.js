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

function onRingRadioChanged() {
  const hourlyRadioElement = document.getElementById("ishourly");
  const specifiedRadioElement = document.getElementById("isspecified");
  const tuneRadioElement = document.getElementById("istune");

  const silenceMillisElement = document.getElementById("silence");
  silenceMillisElement.disabled = !(hourlyRadioElement.checked || specifiedRadioElement.checked);

  const numRingsElement = document.getElementById("numrings");
  numRingsElement.disabled = (hourlyRadioElement.checked || tuneRadioElement.checked);
}

function onNumRingsChanged(numRings) {
  if (numRings.value > 999) {
    numRings.value = Math.floor(numRings.value / 10)
  }
  if (numRings.value != "") {
    const isSpecifiedElement = document.getElementById("isspecified");
    isSpecifiedElement.checked = true;
    const isHourlyElement = document.getElementById("ishourly");
    isHourlyElement.checked = false;
  }
  savedNumRings = numRings.value;
}

function onPeriodChanged(period) {
  if (period.value > 9999) {
    period.value = Math.floor(period.value / 10);
  } else if (period.value > 1440) {
    period.value = 1440
  }
}

function onMinuteChanged(input) {
  if (input.value > 99) {
    input.value = Math.floor(input.value / 10);
  } else if (input.value > 59) {
    input.value = 59
  }
}

function onHourChanged(input) {
  if (input.value > 99) {
    input.value = Math.floor(input.value / 10);
  } else if (input.value > 12) {
    input.value = 12
  }
}

function onSilenceChanged(silence) {
  if (silence.value > 999) {
    silence.value = Math.floor(silence.value / 10);
  }
}

function onAdd() {
  onAddOrUpdate('/api/schedule/add');
}

function onUpdate() {
  onAddOrUpdate('/api/schedule/update');
}

function onAddOrUpdate(url) {
  const form = document.querySelector('form');
  const data = Object.fromEntries(new FormData(form));
  sendRequest('POST', url, data, function(err, response) {
    if (err) {
      restoreBorders();
      document.getElementById("errorMessage").innerText = "";

      if (Array.isArray(err.errorFields) && err.errorFields.length > 0) {
        console.log("test [" + err.errorFields + "]");
        highlightElements(err.errorFields);
      }
      document.getElementById("errorMessage").innerText = (
          err.errorMessage || "An unexpected error occurred.");
    } else {
      location.href = "/";
    }
  });
}

savedBorders = {}

function getElement(id) {
  const el = document.getElementById(id);
  if (el == null) {
    console.log("A validation failure was returned with a nonexistent element named [" + id + "]");
  }
  if (el.type === 'checkbox') return el.closest('div');
  return el;
}

function highlightElements(ids) {
  ids.forEach(id => {
    const el = getElement(id);
    savedBorders[id] = el.style.border;
    el.style.border = "3px solid red";
  });
}

function restoreBorders() {
  Object.entries(savedBorders).forEach(([id, border]) => {
    const el = getElement(id);
    el.style.border = border;
  });
}

function onCancel() {
  location.href = "/";
}
