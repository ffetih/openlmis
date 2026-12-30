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

package org.openlmis.stockmanagement.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Set;
import org.junit.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * The details of the answer. What a client gets is in TokenCheckIntegrationTest.
 */
public class TokenAuthenticationProviderTest {

  private static final String URL = "http://localhost/check_token";

  private final RestClient.Builder builder = RestClient.builder();
  private final MockRestServiceServer authServer = MockRestServiceServer.bindTo(builder).build();
  private final TokenAuthenticationProvider provider = new TokenAuthenticationProvider(
      builder.build(), URL, "client", "secret", "stockmanagement", 0);

  @Test
  public void shouldAcceptActiveToken() {
    Authentication authentication = authenticate("{'client_id': 'service', 'active': true}");

    assertEquals("service", authentication.getPrincipal());
    assertTrue(authentication.isAuthenticated());
    assertTrue(authentication.getAuthorities().isEmpty());
  }

  @Test
  public void shouldAcceptSingleResourceId() {
    assertTrue(authenticate("{'client_id': 'service', 'aud': 'stockmanagement'}")
        .isAuthenticated());
  }

  @Test
  public void shouldReadAuthoritiesFromList() {
    assertEquals(2, authorities("{'client_id': 'service', 'authorities': ['one', 'two']}").size());
  }

  @Test
  public void shouldReadAuthoritiesFromCommaSeparatedText() {
    Set<String> authorities = authorities("{'client_id': 'service', 'authorities': 'one,two'}");

    assertEquals(2, authorities.size());
    assertFalse(authorities.contains("one,two"));
  }

  @Test(expected = IllegalArgumentException.class)
  public void shouldRefuseAuthoritiesOfAnotherType() {
    authenticate("{'client_id': 'service', 'authorities': 10}");
  }

  private Set<String> authorities(String response) {
    return AuthorityUtils.authorityListToSet(authenticate(response).getAuthorities());
  }

  private Authentication authenticate(String response) {
    authServer.expect(requestTo(URL))
        .andRespond(withSuccess(response.replace('\'', '"'), MediaType.APPLICATION_JSON));

    return provider.authenticate(new BearerTokenAuthenticationToken("some-token"));
  }
}
