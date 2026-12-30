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

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Collections;
import org.junit.Test;
import org.openlmis.stockmanagement.dto.referencedata.LotDto;

/**
 * The parts of the JSON that a new version of Jackson may change without an error.
 */
public class JsonFormatIntegrationTest extends BaseWebTest {

  @Test
  public void shouldReadNullAsFalse() {
    assertThat(objectMapper.readValue("{\"active\": null}", LotDto.class).isActive()).isFalse();
  }

  @Test
  public void shouldIgnoreUnknownFields() {
    assertThat(objectMapper.readValue("{\"unknown\": 1}", LotDto.class)).isNotNull();
  }

  @Test
  public void shouldWriteDatesAsText() {
    assertThat(objectMapper.writeValueAsString(
        Collections.singletonMap("date", LocalDate.of(2026, 12, 30)))).contains("\"2026-12-30\"");
  }
}
