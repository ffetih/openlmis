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

import java.util.Map;
import org.hibernate.Interceptor;
import org.hibernate.cfg.AvailableSettings;
import org.openlmis.stockmanagement.domain.BaseEntity;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

/**
 * An entity with an id is in the database. The code relies on that: a new stock card gets a
 * StockEvent that has nothing but its id. Because of {@link ConditionalUuidGenerator} Hibernate
 * would not be sure, and would not find the row, which is not written yet.
 */
@Component
public class ReferenceByIdInterceptor implements Interceptor, HibernatePropertiesCustomizer {

  @Override
  public Boolean isTransient(Object entity) {
    return entity instanceof BaseEntity && ((BaseEntity) entity).getId() != null
        ? Boolean.FALSE : null;
  }

  @Override
  public void customize(Map<String, Object> hibernateProperties) {
    hibernateProperties.put(AvailableSettings.INTERCEPTOR, this);
  }
}
