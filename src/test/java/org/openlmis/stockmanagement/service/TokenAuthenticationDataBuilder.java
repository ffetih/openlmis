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

package org.openlmis.stockmanagement.service;

import java.util.UUID;
import org.openlmis.stockmanagement.security.TokenAuthentication;
import org.springframework.security.core.authority.AuthorityUtils;

public class TokenAuthenticationDataBuilder {
  public static final String API_KEY_PREFIX = "api-key-client-";

  private static final String CLIENT_CLIENT_ID = "user-client";
  public static final String SERVICE_CLIENT_ID = "trusted-client";
  private static final String API_KEY_CLIENT_ID = API_KEY_PREFIX + "20171214111354128";

  public TokenAuthentication buildUserAuthentication() {
    return build(CLIENT_CLIENT_ID, UUID.randomUUID());
  }

  public TokenAuthentication buildServiceAuthentication() {
    return build(SERVICE_CLIENT_ID, null);
  }

  public TokenAuthentication buildApiKeyAuthentication() {
    return build(API_KEY_CLIENT_ID, null);
  }

  private TokenAuthentication build(String clientId, UUID userId) {
    return new TokenAuthentication(clientId, userId, AuthorityUtils.NO_AUTHORITIES);
  }
}
