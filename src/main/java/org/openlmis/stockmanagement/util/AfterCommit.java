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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * For things that nobody can take back, such as an email.
 */
public final class AfterCommit {

  private static final Logger LOGGER = LoggerFactory.getLogger(AfterCommit.class);

  private AfterCommit() {
    throw new UnsupportedOperationException();
  }

  /**
   * Runs the task when the transaction is saved, and never when it is rolled back. Without a
   * transaction it runs now. An error after the commit goes to the log only: the data is saved, and
   * the caller must not think that it is not.
   *
   * @param task what to do
   */
  public static void run(Runnable task) {
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      task.run();
      return;
    }
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
      @Override
      public void afterCommit() {
        try {
          task.run();
        } catch (RuntimeException ex) {
          LOGGER.error("The data is saved, but the task after the commit failed", ex);
        }
      }
    });
  }
}
