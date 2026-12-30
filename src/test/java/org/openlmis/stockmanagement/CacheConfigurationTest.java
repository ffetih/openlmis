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

package org.openlmis.stockmanagement;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.Map;
import org.junit.Test;
import org.openlmis.stockmanagement.service.AuthService;
import org.openlmis.stockmanagement.util.ServiceClient;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

public class CacheConfigurationTest {

  private final ServiceClient serviceClient = mock(ServiceClient.class);

  @Test
  public void shouldAskForTokenOnlyWhenThereIsNone() {
    when(serviceClient.exchange(
        any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(Object.class)))
        .thenReturn(ResponseEntity.ok(Map.of(AuthService.ACCESS_TOKEN, "first")))
        .thenReturn(ResponseEntity.ok(Map.of(AuthService.ACCESS_TOKEN, "second")));

    try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
      context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", Map.of(
          "auth.server.clientId", "client",
          "auth.server.clientSecret", "secret",
          "auth.server.authorizationUrl", "http://localhost/api/oauth/token")));
      context.register(CacheConfiguration.class, AuthService.class);
      context.refresh();

      // Spring puts a proxy with the cache around the service
      AuthService authService = context.getBean(AuthService.class);
      ReflectionTestUtils.setField(authService, "serviceClient", serviceClient);

      assertEquals("first", authService.obtainAccessToken());
      assertEquals("first", authService.obtainAccessToken());

      authService.clearTokenCache();
      assertEquals("second", authService.obtainAccessToken());
    }

    verify(serviceClient, times(2)).exchange(
        any(URI.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(Object.class));
  }
}
