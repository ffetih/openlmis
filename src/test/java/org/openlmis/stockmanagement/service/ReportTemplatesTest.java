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

import static java.util.Arrays.asList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.awt.Color;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRPrintElement;
import net.sf.jasperreports.engine.JRPrintFrame;
import net.sf.jasperreports.engine.JRPrintPage;
import net.sf.jasperreports.engine.JRPrintText;
import net.sf.jasperreports.engine.JRRewindableDataSource;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.type.ModeEnum;
import org.junit.Test;
import org.openlmis.stockmanagement.migration.ReportsAsSource;
import org.openlmis.stockmanagement.service.report.ReportCompiler;

/**
 * Prints every template with fixed data and compares what is on the paper with a recorded file:
 * each text with its place, font and background. The height is left out, because it depends on
 * the fonts of the machine. A file that does not exist is recorded, and the test fails once.
 */
@SuppressWarnings("PMD.TooManyMethods")
public class ReportTemplatesTest {

  private static final Path RECORDED = Path.of("src", "test", "resources", "reports");
  private static final String DATE_FORMAT = "dd/MM/yyyy";
  private static final String DATE = "2026-09-09";
  private static final String EXPIRATION_DATE = "2027-12-31";
  private static final String NAME = "name";
  private static final String CODE = "code";
  private static final String FACILITY = "facility";
  private static final String PROGRAM = "program";
  private static final String STOCK_ON_HAND = "stockOnHand";
  private static final String QUANTITY = "quantity";
  private static final String PROGRAM_NAME = "Family Planning";
  private static final String FACILITY_NAME = "Balaka District Hospital";
  private static final String LOT_CODE = "LOT-1";
  private static final int NET_CONTENT = 10;

  @Test
  public void shouldPrintStockCard() throws JRException, IOException {
    Map<String, Object> card = card("C1", 1234);
    card.put("lineItems", asList(
        cardLine("reason", "Damage", 5, 1234),
        cardLine("source", "Central Warehouse", 1000, 1239),
        cardLine("destination", "Kanengo Clinic", -17, 239)));

    Map<String, Object> params = parameters(false);
    params.put("hasLot", true);
    params.put("orderableNetContent", NET_CONTENT);

    assertPrinted("stockCard", rows(card), params);
  }

  @Test
  public void shouldPrintStockCardSummary() throws JRException, IOException {
    Map<String, Object> withoutLot = card("C2", 7);
    withoutLot.remove("lot");

    Map<String, Object> params = parameters(true);
    params.put("stockCardSummaries", asList(card("C1", 1234), withoutLot));
    params.put(PROGRAM, named(PROGRAM_NAME, "PRG"));
    params.put(FACILITY, named(FACILITY_NAME, "HOSP"));
    params.put("showProgram", false);
    params.put("showFacility", false);
    params.put("showLot", true);

    assertPrinted("stockCardSummary", new JREmptyDataSource(), params);
  }

  @Test
  public void shouldPrintStockEvent() throws JRException, IOException {
    Map<String, Object> params = parameters(false);
    params.put("stockEventId", "b7f4d1f0-0d5e-4c2c-9a7a-1d6a1b3f0a11");

    assertPrinted("stockEvent", rows(
        eventLine("C1", LOT_CODE, 1234),
        eventLine("C1", null, 5),
        eventLine("C2", "LOT-2", -17)), params);
  }

  @Test
  public void shouldPrintPhysicalInventory() throws JRException, IOException {
    assertPrinted("physicalInventory", inventory(), inventoryParameters());
  }

  @Test
  public void shouldPrintPhysicalInventoryOfTheDatabase() throws JRException, IOException {
    String sql = new String(getClass().getResourceAsStream("/db/migration/20260924125637189"
        + "__fix_physical_inventory_report_bold_and_borders.sql").readAllBytes(),
        StandardCharsets.UTF_8);
    Matcher compiled = Pattern.compile("decode\\('([0-9A-F]+)'").matcher(sql);
    assertTrue(compiled.find());

    byte[] source = ReportsAsSource.toSource(HexFormat.of().parseHex(compiled.group(1)));

    assertPrinted("physicalInventory",
        ReportCompiler.compileReport(source),
        inventory(), inventoryParameters());
  }

  private JRDataSource inventory() {
    Map<String, Object> inventory = new HashMap<>();
    inventory.put("event_id", "1");
    inventory.put(FACILITY, FACILITY_NAME);
    inventory.put(PROGRAM, PROGRAM_NAME);
    inventory.put("occurreddate", DATE);
    inventory.put("processeddate", new Timestamp(0L));
    inventory.put("username", "srmanager");
    return rows(inventory);
  }

  private Map<String, Object> inventoryParameters() throws JRException {
    Map<String, Object> params = parameters(true);
    params.put("pi_id", "'1'");
    // the lines need the database, so they have a test of their own
    params.put("subreport", compile("/empty-report.jrxml"));

    return params;
  }

  @Test
  public void shouldPrintPhysicalInventoryLines() throws JRException, IOException {
    Map<String, Object> params = parameters(false);
    params.put("pi_id", "'1'");

    assertPrinted("physicalinventoryLines", rows(
        inventoryLine("C1", LOT_CODE, 3, "Damage"),
        inventoryLine("C1", LOT_CODE, 2, "Theft"),
        inventoryLine("C1", null, null, null),
        inventoryLine("C2", "LOT-2", null, null)), params);
  }

  private void assertPrinted(String template, JRDataSource data, Map<String, Object> params)
      throws JRException, IOException {
    assertPrinted(template, compile("/jasperTemplates/" + template + ".jrxml"), data, params);

    // the same file, but still for JasperReports 6
    byte[] old = getClass().getResourceAsStream("/jrxml6/" + template + ".jrxml").readAllBytes();
    ((JRRewindableDataSource) data).moveFirst();
    assertPrinted(template, ReportCompiler.compileReport(old), data, params);
  }

  private void assertPrinted(String template, JasperReport report, JRDataSource data,
      Map<String, Object> params) throws JRException, IOException {
    String printed = describe(JasperFillManager.fillReport(report, new HashMap<>(params), data));

    Path file = RECORDED.resolve(template + ".txt");
    if (Files.notExists(file)) {
      Files.createDirectories(RECORDED);
      Files.writeString(file, printed);
      fail("Recorded " + file + ", look at it and run the test again");
    }
    assertEquals(template, Files.readString(file), printed);
  }

  private String describe(JasperPrint print) {
    StringBuilder lines = new StringBuilder(100);
    lines.append("paper ").append(print.getPageWidth()).append(" x ")
        .append(print.getPageHeight()).append('\n');
    for (JRPrintPage page : print.getPages()) {
      lines.append("page\n");
      describe(page.getElements(), 0, null, lines);
    }
    String today = LocalDate.now().format(DateTimeFormatter.ofPattern(DATE_FORMAT));
    return lines.toString().replace(today, "TODAY");
  }

  // The cells of a table are frames, and a text in it counts its place from the frame.
  private void describe(List<JRPrintElement> elements, int left, Color behind,
      StringBuilder lines) {
    for (JRPrintElement element : elements) {
      int x = left + element.getX();
      Color background = element.getMode() == ModeEnum.OPAQUE
          ? element.getBackcolor() : behind;
      if (element instanceof JRPrintFrame) {
        describe(((JRPrintFrame) element).getElements(), x, background, lines);
      } else if (element instanceof JRPrintText) {
        JRPrintText text = (JRPrintText) element;
        lines.append(String.format(Locale.ENGLISH, "x=%d width=%d %s %s %.0f%s%s | %s\n",
            x, text.getWidth(), text.getHorizontalTextAlign(), text.getFontName(),
            text.getFontSize(), text.isBold() ? " bold" : "",
            background == null ? "" : String.format(" #%06x", background.getRGB() & 0xffffff),
            text.getFullText()));
      }
    }
  }

  private JasperReport compile(String template) throws JRException {
    return JasperCompileManager.compileReport(getClass().getResourceAsStream(template));
  }

  private Map<String, Object> parameters(boolean showInDoses) throws JRException {
    Map<String, Object> params = new HashMap<>();
    params.put("dateFormat", DATE_FORMAT);
    params.put("dateTimeFormat", "dd/MM/yyyy HH:mm:ss");
    params.put("timeZoneId", "UTC");
    params.put("decimalFormat",
        new DecimalFormat("#,###", DecimalFormatSymbols.getInstance(Locale.ENGLISH)));
    params.put("showInDoses", showInDoses);
    params.put("headerTemplate", compile("/empty-report.jrxml"));
    params.put("REPORT_LOCALE", Locale.ENGLISH);
    params.put("REPORT_RESOURCE_BUNDLE", new KeysAsTexts());
    return params;
  }

  @SafeVarargs
  private final JRDataSource rows(Map<String, ?>... rows) {
    return new JRMapCollectionDataSource(asList(rows));
  }

  private Map<String, Object> card(String productCode, int stockOnHand) {
    Map<String, Object> orderable = new HashMap<>();
    orderable.put("productCode", productCode);
    orderable.put("fullProductName", "Product " + productCode);
    orderable.put("netContent", NET_CONTENT);

    Map<String, Object> lot = new HashMap<>();
    lot.put("lotCode", LOT_CODE);
    lot.put("expirationDate", EXPIRATION_DATE);

    Map<String, Object> card = new HashMap<>();
    card.put(FACILITY, named(FACILITY_NAME, "HOSP"));
    card.put(PROGRAM, named(PROGRAM_NAME, "PRG"));
    card.put("orderable", orderable);
    card.put("lot", lot);
    card.put(STOCK_ON_HAND, stockOnHand);
    card.put("lastUpdate", DATE);
    return card;
  }

  private Map<String, Object> cardLine(String field, String name, int quantity, int stockOnHand) {
    Map<String, Object> line = new HashMap<>();
    line.put("occurredDate", DATE);
    line.put(field, named(name, CODE));
    line.put(field + "FreeText", "free text");
    line.put(QUANTITY, quantity);
    line.put(STOCK_ON_HAND, stockOnHand);
    line.put("username", "srmanager");
    line.put("signature", "sig");
    line.put("documentNumber", "DOC-1");
    return line;
  }

  private Map<String, Object> eventLine(String productCode, String lotCode, int quantity) {
    Map<String, Object> line = new HashMap<>();
    line.put("documentnumber", "DOC-1");
    line.put("processeddate", new Timestamp(0L));
    line.put("signature", "sig");
    line.put("eventorigin", "ISSUE");
    line.put(FACILITY, FACILITY_NAME);
    line.put(PROGRAM, PROGRAM_NAME);
    line.put("firstname", "Stock");
    line.put("lastname", "Manager");
    line.put("productcode", productCode);
    line.put("productname", "Product " + productCode);
    line.put("netcontent", NET_CONTENT);
    line.put("lotcode", lotCode);
    line.put("occurreddate", DATE);
    line.put("source", "Central Warehouse");
    line.put("destination", "Kanengo Clinic");
    line.put("reasonname", "Transfer");
    line.put("reasonfreetext", "free text");
    line.put(QUANTITY, quantity);
    line.put("stockonhand", 2000);
    return line;
  }

  private Map<String, Object> inventoryLine(String productCode, String lotCode,
      Integer reasonQuantity, String reason) {
    Map<String, Object> line = new HashMap<>();
    line.put("displayname", "Contraceptives");
    line.put("productcode", productCode);
    line.put("productname", "Product " + productCode);
    line.put("lotcode", lotCode);
    line.put("expirationdate", lotCode == null ? null : EXPIRATION_DATE);
    line.put("netContent", NET_CONTENT);
    line.put(QUANTITY, 1234);
    line.put("soh", 1239);
    line.put("reasonquantity", reasonQuantity);
    line.put("reasonname", reason);
    line.put("extradata", "{\"vvmStatus\": \"STAGE_1\"}");
    line.put("max_row_num", 4);
    return line;
  }

  private Map<String, Object> named(String name, String code) {
    Map<String, Object> value = new HashMap<>();
    value.put(NAME, name);
    value.put(CODE, code);
    return value;
  }

  /**
   * The real texts belong to the report service, so every text is its own key here.
   */
  private static class KeysAsTexts extends ResourceBundle {

    private static final Map<String, String> PATTERNS = Map.of(
        "report.pattern.label", "{0}:",
        "report.pattern.labelledValue", "{0}: {1}",
        "report.controls.pageNumber", "page {0}",
        "report.controls.pageTotal", "of {0}",
        "report.header.facilityProgram", "facility {0} program {1}",
        "report.header.physicalInventoryDate", "inventory of {0}",
        "report.header.submittedIntoSystem", "submitted {0} by {1}");

    @Override
    protected Object handleGetObject(String key) {
      return PATTERNS.getOrDefault(key, key);
    }

    @Override
    public Enumeration<String> getKeys() {
      return Collections.enumeration(PATTERNS.keySet());
    }
  }
}
