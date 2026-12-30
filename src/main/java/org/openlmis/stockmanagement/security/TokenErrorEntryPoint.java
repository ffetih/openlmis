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

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenError;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * Tells the client in the response body why a token was refused. Spring Security would do that
 * only in the header.
 */
public class TokenErrorEntryPoint implements AuthenticationEntryPoint {

  private final ObjectMapper objectMapper = new ObjectMapper();

  @Override
  public void commence(HttpServletRequest request, HttpServletResponse response,
                       AuthenticationException exception) throws IOException {
    BearerTokenError error = toError(exception);

    Map<String, String> body = new LinkedHashMap<>();
    body.put("error", error.getErrorCode());
    body.put("error_description", error.getDescription());

    response.setStatus(error.getHttpStatus().value());
    response.setHeader(HttpHeaders.WWW_AUTHENTICATE, String.format(
        "Bearer realm=\"oauth\", error=\"%s\", error_description=\"%s\"",
        error.getErrorCode(), error.getDescription()));
    response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    objectMapper.writeValue(response.getOutputStream(), body);
  }

  private BearerTokenError toError(AuthenticationException exception) {
    if (exception instanceof OAuth2AuthenticationException
        && ((OAuth2AuthenticationException) exception).getError() instanceof BearerTokenError) {
      return (BearerTokenError) ((OAuth2AuthenticationException) exception).getError();
    }
    return new BearerTokenError("unauthorized", HttpStatus.UNAUTHORIZED,
        "Full authentication is required to access this resource", null);
  }
}
