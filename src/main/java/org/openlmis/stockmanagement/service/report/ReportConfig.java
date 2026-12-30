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
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.IllformedLocaleException;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.ResourceBundle;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.type.OrientationEnum;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * The texts and the header of the reports. A country can bring its own in a folder, with the same
 * files as for the report service of OpenLMIS.
 */
@Component
public class ReportConfig {

  private static final String TEXTS = "report_translations";
  private static final String BUNDLES = "resourceBundles";
  private static final String HEADER_TEMPLATE = "headerTemplate";

  private final Path folder;

  public ReportConfig(@Value("${report.config}") String folder) {
    this.folder = Path.of(folder);
  }

  /**
   * Finds the texts for a language, in English where there is no translation.
   *
   * @param lang the tag of the language
   * @return the parameters for the report
   */
  Map<String, Object> getTexts(String lang) throws IOException {
    Locale locale = toLocale(lang);

    Properties english = new Properties();
    try (InputStream file = getClass().getResourceAsStream(
        "/" + BUNDLES + "/" + TEXTS + ".properties");
         Reader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
      english.load(reader);
    }

    Properties texts = new Properties();
    texts.putAll(english);
    // the later file wins, but not with an English text that it only copied
    for (String suffix : Arrays.asList("", "_" + locale.getLanguage(), "_" + locale)) {
      Properties own = load(folder.resolve(BUNDLES).resolve(TEXTS + suffix + ".properties"));
      own.entrySet().removeIf(text -> text.getValue().equals(english.get(text.getKey())));
      texts.putAll(own);
    }

    Map<String, Object> params = new HashMap<>();
    params.put(JRParameter.REPORT_LOCALE, locale);
    params.put(JRParameter.REPORT_RESOURCE_BUNDLE, new Texts(texts));
    return params;
  }

  /**
   * Finds the header of the country, if there is one and the report has a place for it.
   *
   * @param report the compiled report
   * @return the parameters for the report
   */
  Map<String, Object> getHeader(JasperReport report) throws IOException, JRException {
    Path file = folder.resolve(report.getOrientation() == OrientationEnum.LANDSCAPE
        ? "GlobalHeaderLandscape.jrxml" : "GlobalHeaderPortrait.jrxml");
    if (Files.notExists(file) || Arrays.stream(report.getParameters())
        .noneMatch(param -> HEADER_TEMPLATE.equals(param.getName()))) {
      return Collections.emptyMap();
    }

    Map<String, Object> params = new HashMap<>();
    params.put(HEADER_TEMPLATE, ReportCompiler.compileReport(Files.readAllBytes(file)));
    load(folder.resolve("header_config.properties")).forEach((key, value) -> {
      if (!key.toString().endsWith("Image")) {
        params.put(key.toString(), value);
      } else if (Files.exists(folder.resolve(value.toString()))) {
        params.put(key.toString(), folder.resolve(value.toString()).toString());
      }
    });
    return params;
  }

  private static Locale toLocale(String lang) {
    try {
      return new Locale.Builder().setLanguageTag(lang).build();
    } catch (IllformedLocaleException ex) {
      return Locale.ENGLISH;
    }
  }

  private static Properties load(Path file) throws IOException {
    Properties properties = new Properties();
    if (Files.exists(file)) {
      byte[] content = Files.readAllBytes(file);
      try {
        properties.load(new StringReader(
            StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(content)).toString()));
      } catch (CharacterCodingException ex) {
        // the old encoding of these files, which is what this method expects
        properties.load(new ByteArrayInputStream(content));
      }
    }
    return properties;
  }

  private static final class Texts extends ResourceBundle {

    private final Properties properties;

    private Texts(Properties properties) {
      this.properties = properties;
    }

    @Override
    protected Object handleGetObject(String key) {
      return properties.getProperty(key);
    }

    @Override
    public Enumeration<String> getKeys() {
      return Collections.enumeration(properties.stringPropertyNames());
    }
  }
}
