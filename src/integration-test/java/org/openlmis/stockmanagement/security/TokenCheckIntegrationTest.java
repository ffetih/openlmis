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

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.github.tomakehurst.wiremock.stubbing.Scenario;
import io.restassured.RestAssured;
import io.restassured.specification.RequestSpecification;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Before;
import org.junit.Test;
import org.openlmis.stockmanagement.web.BaseWebIntegrationTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * What a client gets for a good, a bad and a missing token. It uses no class of the OAuth2 library,
 * so it stays the same when the library changes.
 */
@SuppressWarnings("PMD.TooManyMethods")
public class TokenCheckIntegrationTest extends BaseWebIntegrationTest {

  private static final String CHECK_TOKEN_URL = "/api/oauth/check_token";
  private static final String PROTECTED_URL = "/api/reasonTypes";
  private static final String PUBLIC_URL = "/stockmanagement";
  private static final String TOKEN = "some-token";
  private static final String USER_ID = "35316636-6264-6331-2d34-3933322d3462";
  private static final String ERROR = "error";
  private static final String INVALID_TOKEN = "invalid_token";
  private static final String INVALID_TOKEN_RESPONSE = "{\"error\": \"invalid_token\"}";

  private final AtomicReference<Object> principal = new AtomicReference<>();

  @Before
  public void setUp() {
    doAnswer(invocation -> {
      principal.set(SecurityContextHolder.getContext().getAuthentication().getPrincipal());
      return null;
    }).when(permissionService).canManageReasons();
  }

  @Test
  public void shouldUseReferenceDataUserIdAsPrincipalOfUserToken() {
    checkTokenReturns(200, "{\"aud\": [\"stockmanagement\"], \"client_id\": \"user-client\","
        + " \"user_name\": \"admin\", \"referenceDataUserId\": \"" + USER_ID + "\"}");

    withToken().get(PROTECTED_URL).then().statusCode(200);

    assertEquals(UUID.fromString(USER_ID), principal.get());
  }

  @Test
  public void shouldUseClientIdAsPrincipalOfServiceToken() {
    checkTokenReturns(200, "{\"aud\": [\"stockmanagement\"], \"client_id\": \"trusted-client\"}");

    withToken().get(PROTECTED_URL).then().statusCode(200);

    assertEquals("trusted-client", principal.get());
  }

  @Test
  public void shouldSendTokenAndClientCredentialsToAuthServer() {
    withToken().get(PROTECTED_URL).then().statusCode(200);

    wireMockRule.verify(1, postRequestedFor(urlEqualTo(CHECK_TOKEN_URL))
        // trusted-client:secret
        .withHeader(HttpHeaders.AUTHORIZATION, equalTo("Basic dHJ1c3RlZC1jbGllbnQ6c2VjcmV0"))
        .withRequestBody(containing("token=" + TOKEN)));
  }

  @Test
  public void shouldAcceptTokenAsQueryParameter() {
    acceptJson().queryParam("access_token", TOKEN).get(PROTECTED_URL).then().statusCode(200);

    wireMockRule.verify(1, postRequestedFor(urlEqualTo(CHECK_TOKEN_URL))
        .withRequestBody(containing("token=" + TOKEN)));
  }

  @Test
  public void shouldAcceptTokenWithoutResourceIds() {
    checkTokenReturns(200, "{\"client_id\": \"trusted-client\"}");

    withToken().get(PROTECTED_URL).then().statusCode(200);
  }

  @Test
  public void shouldAnswerProbesWithoutToken() {
    acceptJson().get("/actuator/health/liveness").then().statusCode(200);
    acceptJson().get("/actuator/health/readiness").then().statusCode(200);
  }

  @Test
  public void shouldReturn401WithoutToken() {
    acceptJson().get(PROTECTED_URL).then()
        .statusCode(401)
        .header(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer"))
        .body(ERROR, is("unauthorized"));

    verify(permissionService, never()).canManageReasons();
  }

  @Test
  public void shouldReturn401ForInvalidTokenAfterThreeRetries() {
    checkTokenReturns(400, INVALID_TOKEN_RESPONSE);

    withToken().get(PROTECTED_URL).then()
        .statusCode(401)
        .header(HttpHeaders.WWW_AUTHENTICATE, containsString("Bearer"))
        .body(ERROR, is(INVALID_TOKEN));

    wireMockRule.verify(4, postRequestedFor(urlEqualTo(CHECK_TOKEN_URL)));
    verify(permissionService, never()).canManageReasons();
  }

  @Test
  public void shouldAcceptTokenThatIsValidOnRetry() {
    wireMockRule.stubFor(post(urlEqualTo(CHECK_TOKEN_URL))
        .inScenario(TOKEN)
        .whenScenarioStateIs(Scenario.STARTED)
        .willReturn(aResponse()
            .withStatus(400)
            .withHeader(CONTENT_TYPE, APPLICATION_JSON)
            .withBody(INVALID_TOKEN_RESPONSE))
        .willSetStateTo("second try"));

    withToken().get(PROTECTED_URL).then().statusCode(200);

    wireMockRule.verify(2, postRequestedFor(urlEqualTo(CHECK_TOKEN_URL)));
  }

  @Test
  public void shouldReturn401ForInactiveToken() {
    checkTokenReturns(200, "{\"active\": false}");

    withToken().get(PROTECTED_URL).then()
        .statusCode(401)
        .body(ERROR, is(INVALID_TOKEN));

    verify(permissionService, never()).canManageReasons();
  }

  @Test
  public void shouldReturn403ForTokenOfAnotherResource() {
    checkTokenReturns(200, "{\"aud\": [\"requisition\"], \"client_id\": \"trusted-client\"}");

    withToken().get(PROTECTED_URL).then()
        .statusCode(403)
        .body(ERROR, is("access_denied"));

    verify(permissionService, never()).canManageReasons();
  }

  @Test
  public void shouldReturn500WhenAuthServerFails() {
    checkTokenReturns(500, "{}");

    withToken().get(PROTECTED_URL).then().statusCode(500);

    verify(permissionService, never()).canManageReasons();
  }

  @Test
  public void shouldNotAskForTokenOnPublicPath() {
    acceptJson().get(PUBLIC_URL).then().statusCode(200);

    wireMockRule.verify(0, postRequestedFor(urlEqualTo(CHECK_TOKEN_URL)));
  }

  @Test
  public void shouldReturn401ForInvalidTokenOnPublicPath() {
    checkTokenReturns(400, INVALID_TOKEN_RESPONSE);

    withToken().get(PUBLIC_URL).then().statusCode(401);
  }

  private RequestSpecification acceptJson() {
    return RestAssured.given().header(HttpHeaders.ACCEPT, APPLICATION_JSON);
  }

  private RequestSpecification withToken() {
    return acceptJson().header(HttpHeaders.AUTHORIZATION, "Bearer " + TOKEN);
  }

  // a later stub wins over the one of the base class
  private void checkTokenReturns(int status, String body) {
    wireMockRule.stubFor(post(urlEqualTo(CHECK_TOKEN_URL))
        .willReturn(aResponse()
            .withStatus(status)
            .withHeader(CONTENT_TYPE, APPLICATION_JSON)
            .withBody(body)));
  }
}
