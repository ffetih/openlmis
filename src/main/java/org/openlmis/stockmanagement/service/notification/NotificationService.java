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

package org.openlmis.stockmanagement.service.notification;

import static org.openlmis.stockmanagement.service.notification.NotificationChannelDto.EMAIL;

import java.util.HashMap;
import java.util.Map;
import org.openlmis.stockmanagement.dto.referencedata.UserDto;
import org.openlmis.stockmanagement.service.AuthService;
import org.openlmis.stockmanagement.util.RequestHelper;
import org.openlmis.stockmanagement.util.ServiceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;

@Service
public class NotificationService {
  private final Logger logger = LoggerFactory.getLogger(getClass());

  @Autowired
  private AuthService authService;

  @Value("${notification.url}")
  private String notificationUrl;

  private ServiceClient serviceClient = new ServiceClient();

  /**
   * Send an email notification.
   *
   * @param user    receiver of the notification
   * @param subject subject of the email
   * @param content content of the email
   * @return true if success, false if failed.
   */
  public boolean notify(UserDto user, String subject, String content) {
    NotificationDto request = buildNotification(user, subject, content);

    try {
      sendWithTokenRetry(request);
    } catch (HttpStatusCodeException ex) {
      logger.error(
          "Unable to send notification. Error code: {}, response message: {}",
          ex.getStatusCode(), ex.getResponseBodyAsString()
      );
      return false;
    } catch (RestClientException ex) {
      // no answer at all, and the other receivers still have to get their emails
      logger.error("Unable to send notification", ex);
      return false;
    }
    return true;
  }

  private void sendWithTokenRetry(NotificationDto request) {
    try {
      send(request);
    } catch (HttpClientErrorException.Unauthorized ex) {
      // the token has (most likely) expired - clear the cache and retry once
      authService.clearTokenCache();
      send(request);
    }
  }

  private void send(NotificationDto request) {
    serviceClient.exchange(
        RequestHelper.createUri(notificationUrl + "/api/notifications"),
        HttpMethod.POST,
        RequestHelper.createEntity(request, authService.obtainAccessToken()),
        Object.class);
  }

  private NotificationDto buildNotification(UserDto user, String subject, String content) {
    Map<String, MessageDto> messages = new HashMap<>();
    messages.put(EMAIL.toString(), new MessageDto(subject, content));

    return new NotificationDto(user.getId(), messages);
  }
}
