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

import static java.util.Collections.singletonList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import net.sf.jasperreports.engine.JRException;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.openlmis.stockmanagement.domain.JasperTemplate;
import org.openlmis.stockmanagement.exception.JasperReportViewException;
import org.openlmis.stockmanagement.testutils.StockCardDtoDataBuilder;

@SuppressWarnings("PMD.TooManyMethods")
public class ReportServiceTest {

  private static final String STOCK_CARD = "/jasperTemplates/stockCard.jrxml";
  private static final String CSV = "csv";
  private static final String TITLE = "Stock Card Report";

  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  private ReportService reportService;

  @Before
  public void setUp() {
    reportService = new ReportService(mock(DataSource.class),
        new ReportConfig(folder.getRoot().getPath()));
  }

  @Test
  public void shouldPrintEveryFormat() throws IOException {
    assertThat(print("pdf")).startsWith("%PDF".getBytes(StandardCharsets.US_ASCII));
    assertThat(print("xlsx")).startsWith("PK".getBytes(StandardCharsets.US_ASCII));
    assertThat(print("xls")).startsWith(0xD0, 0xCF);
    assertThat(asText(print(CSV))).contains(TITLE, "Transfer In", "HF1", "13/02/2017");
    assertThat(asText(print("html"))).contains(TITLE, "Transfer In");
  }

  @Test
  public void shouldGenerateReportFromTemplate() throws IOException {
    byte[] source = getClass().getResourceAsStream(STOCK_CARD).readAllBytes();

    byte[] file = reportService.generateReport(
        new JasperTemplate("name", source, "type", "description"), parameters(CSV));

    assertThat(asText(file)).contains(TITLE);
  }

  @Test
  public void shouldTakeHeaderAndTextsOfTheCountry() throws IOException {
    copy("header.jrxml", "GlobalHeaderPortrait.jrxml");
    write("header_config.properties", "country=Malawi");
    write("resourceBundles/report_translations.properties", "report.title.stockCard=Bin card");
    write("resourceBundles/report_translations_pt.properties",
        "report.title.stockCard=Ficha de estoque");

    assertThat(asText(print(CSV))).contains("Ministry of Health, Malawi", "Bin card");

    Map<String, Object> params = parameters(CSV);
    params.put("lang", "pt");
    assertThat(asText(print(params))).contains("Ficha de estoque").doesNotContain("Bin card");
  }

  @Test
  public void shouldNotTakeCopiedEnglishText() throws IOException {
    write("resourceBundles/report_translations.properties", "report.title.stockCard=Bin card");
    write("resourceBundles/report_translations_pt.properties",
        "report.title.stockCard=" + TITLE);

    Map<String, Object> params = parameters(CSV);
    params.put("lang", "pt");
    assertThat(asText(print(params))).contains("Bin card");
  }

  @Test
  public void shouldRefuseUnknownFormat() {
    assertThatThrownBy(() -> print("doc"))
        .isInstanceOf(JasperReportViewException.class)
        .hasRootCauseInstanceOf(IllegalArgumentException.class);
  }

  // the files stay in build/printed, to look at them
  private byte[] print(String format) throws IOException {
    byte[] file = print(parameters(format));
    Path printed = Path.of("build", "printed", "stockCard." + format);
    Files.createDirectories(printed.getParent());
    Files.write(printed, file);
    return file;
  }

  private byte[] print(Map<String, Object> params) throws IOException {
    try {
      return reportService.export(ReportCompiler.compileReport(
          getClass().getResourceAsStream(STOCK_CARD).readAllBytes()), params);
    } catch (JRException ex) {
      throw new IOException(ex);
    }
  }

  private Map<String, Object> parameters(String format) {
    Map<String, Object> params = new HashMap<>();
    params.put("datasource", singletonList(StockCardDtoDataBuilder.createStockCardDto()));
    params.put("format", format);
    params.put("lang", "en");
    params.put("hasLot", false);
    params.put("showInDoses", true);
    params.put("orderableNetContent", 1L);
    params.put("dateFormat", "dd/MM/yyyy");
    params.put("decimalFormat", new DecimalFormat("#,###"));
    return params;
  }

  private void copy(String resource, String file) throws IOException {
    Files.write(folder.getRoot().toPath().resolve(file),
        getClass().getResourceAsStream("/report-config/" + resource).readAllBytes());
  }

  private void write(String file, String content) throws IOException {
    Path path = folder.getRoot().toPath().resolve(file);
    Files.createDirectories(path.getParent());
    Files.writeString(path, content);
  }

  private String asText(byte[] file) {
    return new String(file, StandardCharsets.UTF_8);
  }
}
