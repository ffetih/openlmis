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

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestClient;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Creates the clients for the other services of OpenLMIS.
 */
public final class RestClients {

  // Jackson 3 refuses null for a boolean or an int. The other services were never checked for that.
  private static final JsonMapper MAPPER = JsonMapper.builderWithJackson2Defaults()
      .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
      .disable(MapperFeature.DEFAULT_VIEW_INCLUSION)
      .build();

  private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

  private RestClients() {
    throw new UnsupportedOperationException();
  }

  /**
   * Changes the data as if it had been sent to another service: objects become maps, and dates
   * become texts or lists.
   *
   * @param data the data to send
   * @return what the other service would get
   */
  public static Map<String, Object> toJsonAndBack(Map<String, Object> data) {
    return MAPPER.readValue(MAPPER.writeValueAsBytes(data), MAP);
  }

  /**
   * Creates a client that reads and writes JSON in the way of Jackson 2, and does not wait forever.
   * A call without an end keeps a thread, and often a connection to the database too.
   *
   * @param connectTimeout how long to wait for a connection
   * @param readTimeout    how long to wait for an answer
   * @return a new client
   */
  public static RestClient create(Duration connectTimeout, Duration readTimeout) {
    return builder(connectTimeout, readTimeout).build();
  }

  static RestClient.Builder builder(Duration connectTimeout, Duration readTimeout) {
    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(connectTimeout);
    requestFactory.setReadTimeout(readTimeout);

    return RestClient.builder()
        .requestFactory(requestFactory)
        .defaultHeaders(headers -> headers.setAccept(List.of(MediaType.APPLICATION_JSON)))
        .configureMessageConverters(converters -> converters
            .withJsonConverter(new JacksonJsonHttpMessageConverter(MAPPER))
            // JasperReports brings Jackson for XML, and the other services talk JSON
            .configureMessageConvertersList(list -> list.removeIf(converter ->
                converter.getSupportedMediaTypes().contains(MediaType.APPLICATION_XML))));
  }
}
