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

package org.openlmis.stockmanagement.migration;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;
import org.springframework.stereotype.Component;

/**
 * Turns the compiled reports in the database into their source, the jrxml file. The last version
 * with JasperReports 6 did it for every report. This version cannot read the old objects any more,
 * so in a new database it only replaces the one that the older migrations bring along.
 */
@Component
public class ReportsAsSource implements JavaMigration {

  // the report in 20260924125637189__fix_physical_inventory_report_bold_and_borders.sql
  private static final String KNOWN_REPORT =
      "d83dbec05636b92841d9a19001e5e434b7fb4bc0fdfef22c33269701c1bf085b";
  private static final String KNOWN_SOURCE = "/jasperTemplates/physicalInventory.jrxml";

  @Override
  public MigrationVersion getVersion() {
    return MigrationVersion.fromVersion("20261231000000000");
  }

  @Override
  public String getDescription() {
    return "reports as source";
  }

  @Override
  public Integer getChecksum() {
    return null;
  }

  @Override
  public boolean canExecuteInTransaction() {
    return true;
  }

  @Override
  public void migrate(Context context) throws SQLException, IOException {
    Map<UUID, byte[]> reports = new HashMap<>();
    try (Statement select = context.getConnection().createStatement();
         ResultSet rows = select.executeQuery(
             "SELECT id, data FROM stockmanagement.jasper_templates WHERE data IS NOT NULL")) {
      while (rows.next()) {
        reports.put(rows.getObject("id", UUID.class), rows.getBytes("data"));
      }
    }

    try (PreparedStatement update = context.getConnection().prepareStatement(
        "UPDATE stockmanagement.jasper_templates SET data = ? WHERE id = ?")) {
      for (Map.Entry<UUID, byte[]> report : reports.entrySet()) {
        update.setBytes(1, toSource(report.getValue()));
        update.setObject(2, report.getKey());
        update.executeUpdate();
      }
    }
  }

  /**
   * Finds the source of a compiled report.
   *
   * @param compiled the report as a Java object of JasperReports 6
   * @return the jrxml file
   */
  public static byte[] toSource(byte[] compiled) throws IOException {
    if (!KNOWN_REPORT.equals(sha256(compiled))) {
      throw new IllegalStateException("The database holds a report of JasperReports 6 that only"
          + " an older version can read. Start the version of step 10a once, then this one.");
    }
    try (InputStream source = ReportsAsSource.class.getResourceAsStream(KNOWN_SOURCE)) {
      return source.readAllBytes();
    }
  }

  private static String sha256(byte[] data) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException(ex);
    }
  }
}
