/*
 * DEMAT is java wrapper on top of the vega-lite library
 *
 * Demat is breton word to said "Hello".
 *
 * DEMAT is part of the OrbisGIS platform.
 *
 * OrbisGIS platform is a set of open source tools to access, process, display
 * and share geographical informations.
 *
 * It is leaded by CNRS within the French Lab-STICC laboratory <http://www.lab-sticc.fr/>,
 * DECIDE team of Vannes.
 *
 * OrbisGIS is dedicated to research in GIScience.
 *
 * The GIS group of the DECIDE team is located at :
 *
 * Laboratoire Lab-STICC – CNRS UMR 6285
 * Equipe DECIDE
 * UNIVERSITÉ DE BRETAGNE-SUD
 * Institut Universitaire de Technologie de Vannes
 * 8, Rue Montaigne - BP 561 56017 Vannes Cedex
 *
 * DEMAT is distributed under LGPL 3 license.
 *
 * Copyright (C) 2021-2024 CNRS (Lab-STICC UMR CNRS 6285)
 *
 *
 * DEMAT is free software: you can redistribute it and/or modify it under the
 * terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * DEMAT is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * DEMAT. If not, see <http://www.gnu.org/licenses/>.
 *
 * For more information, please consult: <http://www.orbisgis.org/>
 * or contact directly:
 * info_at_ orbisgis.org
 */
package org.orbisgis.demat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The HTML export.
 */
public class HtmlPageTest {

    @TempDir
    File folder;

    @Test
    void page() {
        File js = new File(folder, "js");
        String page = IOUtils.htmlPage("{\"mark\":\"bar\"}", js);
        assertTrue(page.startsWith("<!DOCTYPE html>"));
        assertTrue(page.contains("<meta charset=\"UTF-8\">"));
        for (String library : FileUtils.JS_FILES) {
            assertTrue(page.contains("<script src=\"" + new File(js, library).toURI() + "\"></script>"), library);
        }
        assertTrue(page.contains("vegaEmbed('#demat', {\"mark\":\"bar\"}, {renderer: 'svg', downloadFileName: 'demat_chart'})"));
    }

    @Test
    void scriptEndInTheSpec() {
        String page = IOUtils.htmlPage("{\"title\":\"a </script><script>alert(1)</script> <!-- b\"}", new File(folder, "js"));
        // only the end tags of the 3 libraries and of the chart script
        assertEquals(4, page.split("</script>", -1).length - 1);
        assertFalse(page.contains("<!--"));
        assertTrue(page.contains("\\u003c/script>\\u003cscript>alert(1)\\u003c/script> \\u003c!-- b"));
    }

    @Test
    void lineSeparators() {
        assertEquals("\"a\\u2028b\\u2029c\"", IOUtils.escapeScript("\"a\u2028b\u2029c\""));
    }

    @Test
    void toHTML() throws Exception {
        String dematFolder = Plot.getDematFolder();
        try {
            Plot.setDematFolder(new File(folder, "demat").getAbsolutePath());
            Map<String, Object> spec = new LinkedHashMap<>();
            spec.put("title", "Températures </script>");
            spec.put("data", Map.of("values", List.of(Map.of("a", "é", "b", 2))));
            spec.put("mark", "bar");
            File html = new File(folder, "chart.html");
            Plot.toHTML(spec, html);
            String page = Files.readString(html.toPath(), StandardCharsets.UTF_8);
            assertTrue(page.contains("Températures \\u003c/script>"), "UTF-8 and escaped");
            for (String library : FileUtils.JS_FILES) {
                assertTrue(new File(Plot.getDematFolder(), "js/" + library).isFile(), library);
            }
        } finally {
            Plot.setDematFolder(dematFolder);
        }
    }
}
