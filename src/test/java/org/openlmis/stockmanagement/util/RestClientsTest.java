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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.time.Duration;
import org.junit.Test;
import org.openlmis.stockmanagement.dto.referencedata.LotDto;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

public class RestClientsTest {

  private static final Duration TIMEOUT = Duration.ofMillis(200);

  private final RestClient.Builder builder = RestClients.builder(TIMEOUT, TIMEOUT);

  @Test
  public void shouldReadNullAsFalseAndIgnoreUnknownFields() {
    MockRestServiceServer.bindTo(builder).build()
        .expect(requestTo("/lots/1"))
        .andRespond(withSuccess(
            "{\"lotCode\": \"A1\", \"active\": null, \"unknown\": 1}", MediaType.APPLICATION_JSON));

    LotDto lot = builder.build().get().uri("/lots/1").retrieve().body(LotDto.class);

    assertThat(lot.getLotCode()).isEqualTo("A1");
    assertThat(lot.isActive()).isFalse();
  }

  @Test
  public void shouldNotTalkXml() {
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    server.expect(header(HttpHeaders.ACCEPT, "application/json"))
        .andExpect(header(HttpHeaders.CONTENT_TYPE, "application/json"))
        .andRespond(withSuccess());

    builder.build().post().uri("/lots").body(new LotDto()).retrieve().toBodilessEntity();

    server.verify();
  }

  @Test(timeout = 10_000)
  public void shouldNotWaitForever() throws Exception {
    RestClient restClient = builder.build();

    // it takes the connection, and never answers
    try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
      String url = "http://127.0.0.1:" + server.getLocalPort();

      assertThatThrownBy(() -> restClient.get().uri(url).retrieve().body(String.class))
          .isInstanceOf(ResourceAccessException.class)
          .hasCauseInstanceOf(SocketTimeoutException.class);
    }
  }
}
