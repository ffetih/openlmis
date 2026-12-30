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

package org.openlmis.stockmanagement.web;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;
import lombok.Getter;

/**
 * What was built, from which commit and when. Gradle writes it into version.properties.
 */
@Getter
public class Version {

  private static final String FILE = "/version.properties";

  private final String service;
  private final String build;
  private final String branch;
  private final String timeStamp;
  private final String version;

  /**
   * Reads the file that Gradle wrote.
   */
  public Version() {
    Properties properties = new Properties();
    try (InputStream file = Version.class.getResourceAsStream(FILE)) {
      properties.load(file);
    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
    service = properties.getProperty("Service");
    build = properties.getProperty("Build");
    branch = properties.getProperty("Branch");
    timeStamp = properties.getProperty("Timestamp");
    version = properties.getProperty("Version");
  }
}
