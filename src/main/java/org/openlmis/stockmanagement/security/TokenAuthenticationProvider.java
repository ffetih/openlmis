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
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenError;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Asks the auth server of OpenLMIS who is behind a token. The opaque token support of Spring
 * Security does not fit, because the answer of this server has no "active" field.
 */
public class TokenAuthenticationProvider implements AuthenticationProvider {

  private static final Logger LOGGER = LoggerFactory.getLogger(TokenAuthenticationProvider.class);

  private static final String ACTIVE = "active";
  private static final String AUDIENCE = "aud";
  private static final String AUTHORITIES = "authorities";
  private static final String CLIENT_ID = "client_id";
  private static final String USER_ID = "referenceDataUserId";

  private final RestClient restClient;
  private final String checkTokenUrl;
  private final HttpHeaders headers = new HttpHeaders();
  private final String resourceId;
  private final int invalidTokenRetryLimit;

  /**
   * Creates the provider.
   *
   * @param restClient             used to call the auth server
   * @param checkTokenUrl          url to check tokens against
   * @param clientId               id of this service at the auth server
   * @param clientSecret           secret of this service at the auth server
   * @param resourceId             a token made for other resources only is refused
   * @param invalidTokenRetryLimit how often to ask again when a token is invalid
   */
  public TokenAuthenticationProvider(RestClient restClient, String checkTokenUrl,
                                     String clientId, String clientSecret, String resourceId,
                                     int invalidTokenRetryLimit) {
    this.restClient = restClient;
    this.checkTokenUrl = checkTokenUrl;
    this.headers.setBasicAuth(clientId, clientSecret);
    this.headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
    this.resourceId = resourceId;
    this.invalidTokenRetryLimit = invalidTokenRetryLimit;
  }

  @Override
  public boolean supports(Class<?> authentication) {
    return BearerTokenAuthenticationToken.class.isAssignableFrom(authentication);
  }

  @Override
  public Authentication authenticate(Authentication authentication) {
    String token = ((BearerTokenAuthenticationToken) authentication).getToken();
    Map<?, ?> claims = getClaims(token);
    checkAudience(claims.get(AUDIENCE));

    Object userId = claims.get(USER_ID);
    return new TokenAuthentication(
        (String) claims.get(CLIENT_ID),
        userId == null ? null : UUID.fromString((String) userId),
        toAuthorities(claims.get(AUTHORITIES)));
  }

  private Map<?, ?> getClaims(String token) {
    for (int attempt = 0; attempt <= invalidTokenRetryLimit; attempt++) {
      Map<?, ?> claims = askAuthServer(token);
      if (isValid(claims)) {
        return claims;
      }
      LOGGER.debug("Token is invalid, attempt {}", attempt);
    }
    throw new InvalidBearerTokenException("Invalid access token");
  }

  private Map<?, ?> askAuthServer(String token) {
    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("token", token);

    try {
      return restClient.post()
          .uri(checkTokenUrl)
          .headers(requestHeaders -> requestHeaders.addAll(headers))
          .body(form)
          .retrieve()
          .body(Map.class);
    } catch (HttpClientErrorException.BadRequest invalidToken) {
      return Collections.emptyMap();
    } catch (RestClientException cause) {
      throw new AuthenticationServiceException("Could not check the access token", cause);
    }
  }

  private boolean isValid(Map<?, ?> claims) {
    return !MapUtils.isEmpty(claims)
        && !claims.containsKey("error")
        && (!claims.containsKey(ACTIVE) || "true".equals(String.valueOf(claims.get(ACTIVE))));
  }

  // a token without resources is accepted everywhere
  private void checkAudience(Object audience) {
    if (audience == null) {
      return;
    }
    Collection<?> resources = audience instanceof Collection
        ? (Collection<?>) audience
        : Collections.singleton(audience);

    if (!resources.isEmpty() && !resources.contains(resourceId)) {
      throw new OAuth2AuthenticationException(new BearerTokenError("access_denied",
          HttpStatus.FORBIDDEN, "The token is not for the resource " + resourceId, null));
    }
  }

  private List<GrantedAuthority> toAuthorities(Object authorities) {
    if (authorities == null) {
      return AuthorityUtils.NO_AUTHORITIES;
    }
    if (authorities instanceof String) {
      return AuthorityUtils.commaSeparatedStringToAuthorityList((String) authorities);
    }
    if (authorities instanceof Collection) {
      return AuthorityUtils.commaSeparatedStringToAuthorityList(
          StringUtils.join((Collection<?>) authorities, ','));
    }
    throw new IllegalArgumentException("Authorities must be either a String or a Collection");
  }
}
