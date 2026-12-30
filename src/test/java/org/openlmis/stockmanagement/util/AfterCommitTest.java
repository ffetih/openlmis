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

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.After;
import org.junit.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;

public class AfterCommitTest {

  private final Runnable task = mock(Runnable.class);

  @After
  public void tearDown() {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.clearSynchronization();
    }
  }

  @Test
  public void shouldRunNowWithoutTransaction() {
    AfterCommit.run(task);

    verify(task).run();
  }

  @Test
  public void shouldWaitForCommit() {
    TransactionSynchronizationManager.initSynchronization();

    AfterCommit.run(task);
    verify(task, never()).run();

    TransactionSynchronizationUtils.triggerAfterCommit();
    verify(task).run();
  }

  @Test
  public void shouldNotFailAfterCommit() {
    doThrow(new IllegalStateException("the service stops")).when(task).run();
    TransactionSynchronizationManager.initSynchronization();

    AfterCommit.run(task);
    TransactionSynchronizationUtils.triggerAfterCommit();

    verify(task).run();
  }

  @Test
  public void shouldNotRunAfterRollback() {
    TransactionSynchronizationManager.initSynchronization();

    AfterCommit.run(task);
    TransactionSynchronizationManager.clearSynchronization();

    verify(task, never()).run();
  }
}
