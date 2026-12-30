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

import static org.openlmis.stockmanagement.i18n.MessageKeys.ERROR_GENERATE_REPORT_FAILED;
import static org.openlmis.stockmanagement.i18n.MessageKeys.ERROR_IO;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import org.openlmis.stockmanagement.exception.JasperReportViewException;
import org.openlmis.stockmanagement.util.Message;

/**
 * The database keeps the source of a report, and the report service wants it compiled.
 */
public final class ReportCompiler {

  private ReportCompiler() {
    throw new UnsupportedOperationException();
  }

  /**
   * Compiles a report, also one that was made for an older version of JasperReports.
   *
   * @param source the jrxml file
   * @return the compiled report
   */
  public static JasperReport compileReport(byte[] source) throws JRException {
    return JasperCompileManager.compileReport(
        new ByteArrayInputStream(OldReports.convert(source)));
  }

  /**
   * Compiles a report for the report service.
   *
   * @param source the jrxml file
   * @return the compiled report as a Java object
   */
  public static byte[] compile(byte[] source) {
    try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
         ObjectOutputStream out = new ObjectOutputStream(bytes)) {
      out.writeObject(compileReport(source));
      out.flush();
      return bytes.toByteArray();
    } catch (JRException ex) {
      throw new JasperReportViewException(ERROR_GENERATE_REPORT_FAILED, ex);
    } catch (IOException ex) {
      throw new JasperReportViewException(new Message(ERROR_IO, ex.getMessage()), ex);
    }
  }
}
