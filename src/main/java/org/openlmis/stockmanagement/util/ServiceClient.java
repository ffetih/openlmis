/*
 * This program is part of the OpenLMIS logistics management information system platform software.
 * Copyright © 2017 VillageReach
 *
 * This program is free software: you can redistribute it and/or modify it under the terms
 * of the GNU Affero General Public License as published by the Free Software Foundation, either
 * version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU Affero General Public License for more details. You should have received a copy of
 * the GNU Affero General Public License along with this program. If not, see
 * http://www.gnu.org/licenses.  For additional information contact info@OpenLMIS.org.
 */

package org.openlmis.stockmanagement.util;

import java.net.URI;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

/**
 * Calls the other services of OpenLMIS. The only class that knows how: a request goes in, an answer
 * comes out, and an error is a {@link org.springframework.web.client.RestClientException}.
 */
public class ServiceClient {

  private final RestClient restClient;

  public ServiceClient() {
    this(RestClients.create());
  }

  ServiceClient(RestClient restClient) {
    this.restClient = restClient;
  }

  public <T> ResponseEntity<T> exchange(URI uri, HttpMethod method, HttpEntity<?> request,
      Class<T> type) {
    return send(uri, method, request).toEntity(type);
  }

  public <T> ResponseEntity<T> exchange(URI uri, HttpMethod method, HttpEntity<?> request,
      ParameterizedTypeReference<T> type) {
    return send(uri, method, request).toEntity(type);
  }

  private RestClient.ResponseSpec send(URI uri, HttpMethod method, HttpEntity<?> request) {
    RestClient.RequestBodySpec spec = restClient.method(method)
        .uri(uri)
        .headers(headers -> headers.addAll(request.getHeaders()));

    Object body = request.getBody();
    return (body == null ? spec.contentLength(0) : spec.body(body)).retrieve();
  }
}
