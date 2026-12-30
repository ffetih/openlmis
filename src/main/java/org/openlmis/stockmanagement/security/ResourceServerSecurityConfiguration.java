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

import jakarta.servlet.DispatcherType;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestClient;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@Import({MethodSecurityConfiguration.class})
public class ResourceServerSecurityConfiguration {

  @Value("${cors.allowedOrigins}")
  private String[] allowedOrigins;

  @Value("${cors.allowedMethods}")
  private String[] allowedMethods;

  /**
   * SecurityFilterChain bean initializer.
   *
   * @param http                        builder of the chain
   * @param tokenAuthenticationProvider checks the tokens
   * @return the only filter chain, it covers all requests
   */
  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http, TokenAuthenticationProvider tokenAuthenticationProvider)
      throws Exception {
    AuthenticationManager authenticationManager =
        new ProviderManager(tokenAuthenticationProvider);
    AuthenticationEntryPoint entryPoint = new TokenErrorEntryPoint();

    http
        .oauth2ResourceServer(server -> server
            .authenticationManagerResolver(request -> authenticationManager)
            .bearerTokenResolver(new AccessTokenResolver())
            .authenticationEntryPoint(entryPoint))
        .exceptionHandling(errors -> errors.authenticationEntryPoint(entryPoint))
        .sessionManagement(session -> session
            .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(csrf -> csrf.disable())
        .authorizeHttpRequests(requests -> requests
            // or the client gets 401 in place of the error, because the token is not checked again
            .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
            .requestMatchers(
                // with /liveness and /readiness, Kubernetes has no token
                "/actuator/health/**",
                "/actuator/prometheus",
                "/stockmanagement",
                "/webjars/**",
                "/stockmanagement/webjars/**",
                "/stockmanagement/docs/**"
            ).permitAll()
            .anyRequest().fullyAuthenticated());

    return http.build();
  }

  /**
   * TokenAuthenticationProvider bean initializer.
   *
   * @param restClient             calls the auth service
   * @param checkTokenUrl          url to check tokens against
   * @param clientId               client's id
   * @param clientSecret           client's secret
   * @param resourceId             id of this service in the tokens
   * @param invalidTokenRetryLimit how often to ask again when a token is invalid
   * @return token authentication provider
   */
  @Bean
  public TokenAuthenticationProvider tokenAuthenticationProvider(
      RestClient restClient,
      @Value("${auth.server.url}") String checkTokenUrl,
      @Value("${auth.server.clientId}") String clientId,
      @Value("${auth.server.clientSecret}") String clientSecret,
      @Value("${auth.resourceId}") String resourceId,
      @Value("${auth.server.invalidToken.retryLimit}") int invalidTokenRetryLimit) {
    return new TokenAuthenticationProvider(restClient, checkTokenUrl, clientId,
        clientSecret, resourceId, invalidTokenRetryLimit);
  }

  /**
   * CorsConfigurationSource bean initializer.
   * @return cors configuration
   */
  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    if (allowedOrigins.length > 0) {
      CorsConfiguration configuration = new CorsConfiguration();
      configuration.setAllowedOrigins(Arrays.asList(allowedOrigins));
      configuration.setAllowedMethods(Arrays.asList(allowedMethods));
      source.registerCorsConfiguration("/**", configuration);
    }
    return source;
  }
}
