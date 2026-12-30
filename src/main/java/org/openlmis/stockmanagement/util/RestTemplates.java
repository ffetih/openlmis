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
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Creates the clients for the other services of OpenLMIS.
 */
public final class RestTemplates {

  // Jackson 3 refuses null for a boolean or an int. The other services were never checked for that.
  private static final JsonMapper MAPPER = JsonMapper.builderWithJackson2Defaults()
      .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
      .disable(MapperFeature.DEFAULT_VIEW_INCLUSION)
      .build();

  // a call without an end keeps a thread, and often a connection to the database too
  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
  private static final Duration READ_TIMEOUT = Duration.ofSeconds(60);

  private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

  private RestTemplates() {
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
   *
   * @return a new client
   */
  public static RestTemplate create() {
    return create(CONNECT_TIMEOUT, READ_TIMEOUT);
  }

  static RestTemplate create(Duration connectTimeout, Duration readTimeout) {
    SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
    requestFactory.setConnectTimeout(connectTimeout);
    requestFactory.setReadTimeout(readTimeout);

    RestTemplate restTemplate = new RestTemplate(requestFactory);
    restTemplate.getMessageConverters().replaceAll(converter ->
        converter instanceof JacksonJsonHttpMessageConverter
            ? new JacksonJsonHttpMessageConverter(MAPPER) : converter);
    // JasperReports brings Jackson for XML, and Spring would offer XML to the other services
    restTemplate.getMessageConverters().removeIf(converter ->
        converter.getSupportedMediaTypes().contains(MediaType.APPLICATION_XML));
    return restTemplate;
  }
}
