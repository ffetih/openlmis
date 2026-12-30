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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;
import org.springframework.stereotype.Component;

/**
 * Turns the compiled reports in the database into their source, the jrxml file. A compiled report
 * is a Java object that only the same major version of JasperReports can read.
 */
@Component
public class ReportsAsSource implements JavaMigration {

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
  public void migrate(Context context) throws SQLException, JRException {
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
   * Writes the source of a compiled report.
   *
   * @param compiled the report as a Java object
   * @return the jrxml file
   */
  public static byte[] toSource(byte[] compiled) throws JRException {
    ByteArrayOutputStream source = new ByteArrayOutputStream();
    JasperCompileManager.writeReportToXmlStream(new ByteArrayInputStream(compiled), source);
    return source.toByteArray();
  }
}
