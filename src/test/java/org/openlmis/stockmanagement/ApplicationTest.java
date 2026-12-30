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

package org.openlmis.stockmanagement;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Profiles;
import org.springframework.mock.env.MockEnvironment;

public class ApplicationTest {

  @Test
  public void shouldDeleteDataOnlyWithProfile() throws Exception {
    assertTrue(deletesData("clean-db"));
    assertTrue(deletesData("demo-data", "clean-db"));
  }

  @Test
  public void shouldKeepDataWithoutProfile() throws Exception {
    assertFalse(deletesData());
    assertFalse(deletesData("demo-data"));
    assertFalse(deletesData("demo-data", "refresh-db"));
  }

  @Test
  public void shouldAlwaysKeepDataInProduction() throws Exception {
    assertFalse(deletesData("production"));
    assertFalse(deletesData("production", "clean-db"));
  }

  private boolean deletesData(String... active) throws Exception {
    MockEnvironment environment = new MockEnvironment();
    environment.setActiveProfiles(active);
    String[] needed = Application.class.getMethod("cleanMigrationStrategy")
        .getAnnotation(Profile.class).value();
    return environment.acceptsProfiles(Profiles.of(needed));
  }
}
