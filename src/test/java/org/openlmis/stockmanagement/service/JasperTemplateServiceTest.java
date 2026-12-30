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

package org.openlmis.stockmanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.openlmis.stockmanagement.domain.JasperTemplate;
import org.openlmis.stockmanagement.exception.ValidationMessageException;
import org.openlmis.stockmanagement.repository.TemplateRepository;
import org.springframework.mock.web.MockMultipartFile;

@RunWith(MockitoJUnitRunner.class)
public class JasperTemplateServiceTest {

  private static final String FILE = "file";
  private static final String REPORT = "report.jrxml";

  @Mock
  private TemplateRepository templateRepository;

  @InjectMocks
  private JasperTemplateService service;

  private final JasperTemplate template = new JasperTemplate("name", null, "type", "description");

  @Test
  public void shouldKeepTheSourceOfReport() throws IOException {
    shouldKeep("/empty-report.jrxml");
  }

  @Test
  public void shouldTakeReportForOldVersion() throws IOException {
    shouldKeep("/jrxml6/physicalInventory.jrxml");
  }

  private void shouldKeep(String report) throws IOException {
    byte[] source = getClass().getResourceAsStream(report).readAllBytes();

    service.validateFileAndSaveTemplate(template,
        new MockMultipartFile(FILE, REPORT, "application/xml", source));

    assertThat(template.getData()).isEqualTo(source);
    verify(templateRepository).save(template);
  }

  @Test
  public void shouldRefuseFileThatIsNoReport() {
    MockMultipartFile file = new MockMultipartFile(FILE, REPORT, "application/xml",
        "<html/>".getBytes());

    assertThatThrownBy(() -> service.validateFileAndSaveTemplate(template, file))
        .isInstanceOf(ValidationMessageException.class);
    verify(templateRepository, never()).save(any(JasperTemplate.class));
  }
}
