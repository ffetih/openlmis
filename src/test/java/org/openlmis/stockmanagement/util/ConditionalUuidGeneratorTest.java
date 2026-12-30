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

package org.openlmis.stockmanagement.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.generator.EventType;
import org.junit.Test;
import org.openlmis.stockmanagement.domain.BaseEntity;

public class ConditionalUuidGeneratorTest {

  private final SharedSessionContractImplementor session =
      mock(SharedSessionContractImplementor.class);
  private final BaseEntity entity = mock(BaseEntity.class);
  private final ConditionalUuidGenerator generator = new ConditionalUuidGenerator();

  @Test
  public void shouldReturnExistingId() {
    UUID expected = UUID.randomUUID();
    when(entity.getId()).thenReturn(expected);

    assertThat(generate()).isEqualTo(expected);
  }

  @Test
  public void shouldGenerateNewId() {
    when(entity.getId()).thenReturn(null);

    assertThat(generate()).isInstanceOf(UUID.class).isNotEqualTo(generate());
  }

  private Object generate() {
    return generator.generate(session, entity, null, EventType.INSERT);
  }
}
