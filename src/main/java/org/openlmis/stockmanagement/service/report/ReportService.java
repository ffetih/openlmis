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

import java.io.ByteArrayOutputStream;
import java.sql.Connection;
import java.text.DecimalFormat;
import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.engine.export.JRCsvExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.Exporter;
import net.sf.jasperreports.export.ExporterInput;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleWriterExporterOutput;
import net.sf.jasperreports.pdf.JRPdfExporter;
import net.sf.jasperreports.poi.export.JRXlsExporter;
import org.openlmis.stockmanagement.domain.JasperTemplate;
import org.openlmis.stockmanagement.exception.JasperReportViewException;
import org.openlmis.stockmanagement.util.RestTemplates;
import org.springframework.stereotype.Service;

/**
 * Prints the reports. Before version 7 of JasperReports the report service of OpenLMIS did it.
 */
@Service
@RequiredArgsConstructor
public class ReportService {

  private static final String DATASOURCE = "datasource";
  private static final String FORMAT = "format";

  private final DataSource replicationDataSource;
  private final ReportConfig reportConfig;

  /**
   * Prints a report from the database.
   *
   * @param jasperTemplate the jasper template
   * @param params         the params
   * @return the file, in the format of the parameter "format"
   */
  public byte[] generateReport(JasperTemplate jasperTemplate, Map<String, Object> params) {
    try {
      return export(ReportCompiler.compileReport(jasperTemplate.getData()), params);
    } catch (JRException ex) {
      throw new JasperReportViewException(ERROR_GENERATE_REPORT_FAILED, ex);
    }
  }

  /**
   * Prints a report.
   *
   * @param report the compiled report
   * @param params the params
   * @return the file, in the format of the parameter "format", or as PDF without it
   */
  // Jasper throws many kinds of runtime exceptions, and all of them mean the same here
  public byte[] export(JasperReport report, Map<String, Object> params) {
    try {
      Map<String, Object> all = toReportParameters(params);
      all.putAll(reportConfig.getTexts(String.valueOf(params.getOrDefault("lang", "en"))));
      all.putAll(reportConfig.getHeader(report));

      return write(fill(report, all),
          String.valueOf(params.getOrDefault(FORMAT, "pdf")).toLowerCase(Locale.ENGLISH));
    } catch (Exception ex) {
      throw new JasperReportViewException(ERROR_GENERATE_REPORT_FAILED, ex);
    }
  }

  // The reports know the data as JSON, because it came to the report service in this way.
  private Map<String, Object> toReportParameters(Map<String, Object> params) {
    Map<String, Object> data = new HashMap<>();
    Map<String, Object> objects = new HashMap<>();
    params.forEach((key, value) ->
        (value instanceof JasperReport || value instanceof DecimalFormat ? objects : data)
            .put(key, value));

    Map<String, Object> result = RestTemplates.toJsonAndBack(data);
    result.putAll(objects);
    return result;
  }

  private JasperPrint fill(JasperReport report, Map<String, Object> params) throws Exception {
    if (params.get(DATASOURCE) != null) {
      @SuppressWarnings("unchecked")
      Collection<Map<String, ?>> rows = (Collection<Map<String, ?>>) params.get(DATASOURCE);
      return JasperFillManager.fillReport(report, params, new JRMapCollectionDataSource(rows));
    }
    try (Connection connection = replicationDataSource.getConnection()) {
      return JasperFillManager.fillReport(report, params, connection);
    }
  }

  private byte[] write(JasperPrint print, String format) throws JRException {
    ByteArrayOutputStream file = new ByteArrayOutputStream();
    switch (format) {
      case "pdf":
        JRPdfExporter pdf = new JRPdfExporter();
        pdf.setExporterOutput(new SimpleOutputStreamExporterOutput(file));
        run(pdf, print);
        break;
      case "xlsx":
        JRXlsxExporter xlsx = new JRXlsxExporter();
        xlsx.setExporterOutput(new SimpleOutputStreamExporterOutput(file));
        run(xlsx, print);
        break;
      case "xls":
        JRXlsExporter xls = new JRXlsExporter();
        xls.setExporterOutput(new SimpleOutputStreamExporterOutput(file));
        run(xls, print);
        break;
      case "csv":
        JRCsvExporter csv = new JRCsvExporter();
        csv.setExporterOutput(new SimpleWriterExporterOutput(file));
        run(csv, print);
        break;
      case "html":
        HtmlExporter html = new HtmlExporter();
        html.setExporterOutput(new SimpleHtmlExporterOutput(file));
        run(html, print);
        break;
      default:
        throw new IllegalArgumentException("Unknown format " + format);
    }
    return file.toByteArray();
  }

  private void run(Exporter<ExporterInput, ?, ?, ?> exporter, JasperPrint print)
      throws JRException {
    exporter.setExporterInput(new SimpleExporterInput(print));
    exporter.exportReport();
  }
}
