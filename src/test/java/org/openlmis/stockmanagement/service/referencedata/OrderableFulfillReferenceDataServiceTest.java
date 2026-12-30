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

package org.openlmis.stockmanagement.service.referencedata;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.openlmis.stockmanagement.dto.referencedata.OrderableFulfillDto;
import org.openlmis.stockmanagement.service.AuthService;
import org.openlmis.stockmanagement.testutils.OrderableFulfillDtoDataBuilder;
import org.openlmis.stockmanagement.util.ServiceClient;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.type.TypeFactory;

@RunWith(MockitoJUnitRunner.class)
public class OrderableFulfillReferenceDataServiceTest {

  @Mock
  private ObjectMapper objectMapper;

  @Mock
  private AuthService authService;

  @Mock
  private ServiceClient serviceClient;

  @InjectMocks
  private OrderableFulfillReferenceDataService service;

  private UUID id = UUID.randomUUID();

  @Before
  public void setUp() {
    TypeFactory factory = new JsonMapper().getTypeFactory();

    when(objectMapper.getTypeFactory()).thenReturn(factory);
    when(authService.obtainAccessToken()).thenReturn("token");
    ReflectionTestUtils.setField(service, "serviceClient", serviceClient);
  }

  @Test
  public void shouldReturnMapOfOrderableFulfills() {
    Map<UUID, OrderableFulfillDto> map = new HashMap<>();
    map.put(UUID.randomUUID(), new OrderableFulfillDtoDataBuilder().build());

    doReturn(new ResponseEntity<>(map, HttpStatus.OK))
        .when(serviceClient)
        .exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class));

    when(objectMapper.convertValue(any(Object.class), any(JavaType.class)))
        .thenReturn(map);

    Map<UUID, OrderableFulfillDto> result = service.findByIds(Collections.singletonList(id));

    assertEquals(result, map);
  }

  @Test
  public void shouldRetryWithNewToken() {
    doThrow(HttpClientErrorException.create(
        HttpStatus.UNAUTHORIZED, "", new HttpHeaders(), new byte[0], null))
        .doReturn(new ResponseEntity<>(new HashMap<>(), HttpStatus.OK))
        .when(serviceClient)
        .exchange(any(URI.class), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class));

    when(objectMapper.convertValue(any(Object.class), any(JavaType.class)))
        .thenReturn(new HashMap<>());

    service.findByIds(Collections.singletonList(id));

    verify(authService).clearTokenCache();
    verify(authService, times(2)).obtainAccessToken();
  }
}
