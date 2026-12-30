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

import java.util.Collection;
import java.util.UUID;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;

/**
 * The caller behind an access token: a user, or another service that calls for itself.
 */
public class TokenAuthentication extends AbstractAuthenticationToken {

  private final String clientId;
  private final UUID userId;

  /**
   * Creates an authentication that is already checked.
   *
   * @param clientId    the client that got the token
   * @param userId      id of the user in reference data, null for the token of a service
   * @param authorities what the auth server granted
   */
  public TokenAuthentication(String clientId, UUID userId,
                             Collection<? extends GrantedAuthority> authorities) {
    super(authorities);
    this.clientId = clientId;
    this.userId = userId;
    setAuthenticated(true);
  }

  public String getClientId() {
    return clientId;
  }

  public boolean isClientOnly() {
    return userId == null;
  }

  @Override
  public Object getPrincipal() {
    return isClientOnly() ? clientId : userId;
  }

  @Override
  public Object getCredentials() {
    return "N/A";
  }
}
