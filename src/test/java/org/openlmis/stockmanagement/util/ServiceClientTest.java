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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

public class ServiceClientTest {

  // the address is encoded already, and has to stay as it is
  private static final URI LOTS = URI.create("http://localhost/api/lots?code=A%2B1");

  private final RestClient.Builder builder =
      RestClients.builder(Duration.ofSeconds(1), Duration.ofSeconds(1));
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
  private final ServiceClient client = new ServiceClient(builder.build());

  @Test
  public void shouldSendBodyAndHeaders() {
    server.expect(requestTo(LOTS))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token"))
        .andExpect(content().json("{'code': 'A1'}"))
        .andRespond(withSuccess("{\"id\": 1}", MediaType.APPLICATION_JSON));

    ResponseEntity<Map> response = client.exchange(
        LOTS, HttpMethod.POST, new HttpEntity<>(Map.of("code", "A1"), headers()), Map.class);

    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(1, response.getBody().get("id"));
  }

  @Test
  public void shouldReadGenericType() {
    server.expect(requestTo(LOTS))
        .andRespond(withSuccess("[\"one\", \"two\"]", MediaType.APPLICATION_JSON));

    ResponseEntity<List<String>> response = client.exchange(LOTS, HttpMethod.GET,
        new HttpEntity<>(headers()), new ParameterizedTypeReference<List<String>>() {});

    assertEquals(List.of("one", "two"), response.getBody());
  }

  @Test
  public void shouldNotTakeNotModifiedForError() {
    server.expect(requestTo(LOTS)).andRespond(withStatus(HttpStatus.NOT_MODIFIED));

    ResponseEntity<String[]> response = client.exchange(
        LOTS, HttpMethod.GET, new HttpEntity<>(headers()), String[].class);

    assertEquals(HttpStatus.NOT_MODIFIED, response.getStatusCode());
    assertNull(response.getBody());
  }

  @Test
  public void shouldThrowSameExceptionsAsRestTemplate() {
    server.expect(requestTo(LOTS))
        .andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("expired"));

    HttpEntity<Void> request = new HttpEntity<>(headers());
    HttpClientErrorException.Unauthorized exception = assertThrows(
        HttpClientErrorException.Unauthorized.class,
        () -> client.exchange(LOTS, HttpMethod.GET, request, String.class));

    assertEquals("expired", exception.getResponseBodyAsString());
  }

  private HttpHeaders headers() {
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth("token");
    return headers;
  }
}
