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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.Templates;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import net.sf.jasperreports.engine.JRException;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/**
 * JasperReports 7 cannot read the jrxml files of older versions, and a country may have its own.
 */
final class OldReports {

  // version 7 has no namespace and no DTD
  private static final String OLD_NAMESPACE =
      "http://jasperreports.sourceforge.net/jasperreports";
  private static final String OLD_DTD = "jasperreport.dtd";
  private static final String FOLDER = "/jrxml/";

  private static final Templates STYLESHEET = loadStylesheet();

  private OldReports() {
    throw new UnsupportedOperationException();
  }

  /**
   * Converts a report to the format of version 7, if it is older.
   *
   * @param source the jrxml file
   * @return the same report in the new format, or the unchanged source
   */
  static byte[] convert(byte[] source) throws JRException {
    String text = new String(source, StandardCharsets.UTF_8);
    if (!text.contains(OLD_NAMESPACE) && !text.contains(OLD_DTD)) {
      return source;
    }

    ByteArrayOutputStream converted = new ByteArrayOutputStream();
    try {
      STYLESHEET.newTransformer().transform(
          new SAXSource(createParserFactory().newSAXParser().getXMLReader(),
              new InputSource(new ByteArrayInputStream(source))),
          new StreamResult(converted));
    } catch (TransformerException | SAXException | ParserConfigurationException ex) {
      throw new JRException(ex);
    }
    return converted.toByteArray();
  }

  // the file comes from outside, so it must not make the service open other files or addresses
  private static SAXParserFactory createParserFactory()
      throws SAXException, ParserConfigurationException {
    SAXParserFactory factory = SAXParserFactory.newDefaultNSInstance();
    factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
    factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
    factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
    return factory;
  }

  private static Templates loadStylesheet() {
    TransformerFactory factory = TransformerFactory.newDefaultInstance();
    factory.setURIResolver((href, base) -> open(href));
    try {
      return factory.newTemplates(open("jrxml6to7-tables.xsl"));
    } catch (TransformerConfigurationException ex) {
      throw new IllegalStateException("Cannot read the stylesheet for old reports", ex);
    }
  }

  private static StreamSource open(String file) {
    return new StreamSource(OldReports.class.getResourceAsStream(FOLDER + file));
  }
}
