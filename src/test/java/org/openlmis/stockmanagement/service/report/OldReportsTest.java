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

package org.openlmis.stockmanagement.service.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import net.sf.jasperreports.engine.JRException;
import org.junit.Test;

public class OldReportsTest {

  @Test
  public void shouldNotTouchNewReport() throws IOException, JRException {
    byte[] source = getClass().getResourceAsStream("/jasperTemplates/stockCard.jrxml")
        .readAllBytes();

    assertThat(OldReports.convert(source)).isSameAs(source);
  }

  @Test
  public void shouldNotOpenOtherFiles() throws JRException {
    byte[] source = ("<!DOCTYPE jasperReport [<!ENTITY file SYSTEM \"file:///etc/passwd\">]>"
        + "<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\" name=\"a\">"
        + "<queryString>&file;</queryString></jasperReport>").getBytes(StandardCharsets.UTF_8);

    assertThat(new String(OldReports.convert(source), StandardCharsets.UTF_8))
        .contains("<query").doesNotContain("root");
  }

  @Test
  public void shouldRefuseWhatItCannotConvert() {
    byte[] source = ("<jasperReport xmlns=\"http://jasperreports.sourceforge.net/jasperreports\">"
        + "<crosstab/></jasperReport>").getBytes(StandardCharsets.UTF_8);

    assertThatThrownBy(() -> OldReports.convert(source)).isInstanceOf(JRException.class);
  }
}
