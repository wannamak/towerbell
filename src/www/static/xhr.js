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
 function sendRequest(method, url, data, callback) {
  const xhr = new XMLHttpRequest();
  xhr.open(method, url, true);
  xhr.setRequestHeader('Content-Type', 'application/json');

  xhr.onreadystatechange = function() {
    if (xhr.readyState === 4) {
      if (xhr.status === 200) {
        callback(null, getResponse(xhr));
      } else {
        const response = xhr.responseText ? JSON.parse(xhr.responseText) : xhr.status;
        callback(response, null);
      }
    }
  };

  xhr.send(data ? JSON.stringify(data) : null);
}

function getResponse(xhr) {
  if (!xhr.responseText) {
    return null;
  }
  if (xhr.getResponseHeader("content-type") === "application/json") {
    return JSON.parse(xhr.responseText);
  } else {
    return xhr.responseText;
  }
}
