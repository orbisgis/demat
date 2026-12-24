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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * demat-core without engine, and with an engine set by the application.
 */
public class RenderersTest {

    private static final String SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"40\" height=\"30\">"
            + "<rect x=\"0\" y=\"0\" width=\"40\" height=\"30\" fill=\"#4c78a8\"/></svg>";

    @TempDir
    File folder;

    private String dematFolder;

    @BeforeEach
    void setUp() {
        dematFolder = Plot.getDematFolder();
        Plot.setDematFolder(new File(folder, "demat").getAbsolutePath());
        Renderers.set(null);
    }

    @AfterEach
    void tearDown() {
        Renderers.set(null);
        Plot.setDematFolder(dematFolder);
    }

    private static Map<String, Object> spec() {
        Map<String, Object> spec = new LinkedHashMap<>();
        List<Map<String, Object>> values = new ArrayList<>();
        values.add(new LinkedHashMap<>(Map.of("a", "A", "b", 28)));
        values.add(new LinkedHashMap<>(Map.of("a", "B", "b", 55)));
        spec.put("data", new LinkedHashMap<>(Map.of("values", values)));
        spec.put("mark", "bar");
        spec.put("encoding", new LinkedHashMap<>(Map.of(
                "x", Map.of("field", "a", "type", "nominal"),
                "y", Map.of("field", "b", "type", "quantitative"))));
        return spec;
    }

    @Test
    void noEngine() {
        assertNull(Renderers.find());
        IOException error = assertThrows(IOException.class, () -> Plot.toSVG(spec(), new File(folder, "chart.svg")));
        assertTrue(error.getMessage().contains("org.orbisgis:demat"), error.getMessage());
        assertThrows(IOException.class, () -> Plot.toPNG(spec(), new File(folder, "chart.png")));
    }

    @Test
    void jsonAndHtmlWithoutEngine() throws IOException {
        File json = new File(folder, "chart.json");
        Plot.toJSON(spec(), json);
        assertTrue(Files.readString(json.toPath()).contains("\"mark\":\"bar\""));
        File html = new File(folder, "chart.html");
        Plot.toHTML(spec(), html);
        String page = Files.readString(html.toPath());
        assertTrue(page.contains("vegaEmbed"));
        assertTrue(new File(Plot.getDematFolder(), "js/vega-lite.js").isFile());
    }

    @Test
    void engineSetByTheApplication() throws IOException {
        List<String> specs = new ArrayList<>();
        Renderers.set("Test", spec -> {
            specs.add(spec);
            return SVG;
        });
        assertEquals("Test", Renderers.find().getName());

        File svg = new File(folder, "chart.svg");
        Plot.toSVG(spec(), svg);
        assertEquals(SVG, Files.readString(svg.toPath(), StandardCharsets.UTF_8));
        assertEquals(1, specs.size());
        assertTrue(specs.get(0).contains("\"$schema\""), "the spec is prepared before the rendering");

        File png = new File(folder, "chart.png");
        Plot.toPNG(spec(), png);
        BufferedImage image = ImageIO.read(png);
        // rasterized with a ratio of 2
        assertEquals(80, image.getWidth());
        assertEquals(60, image.getHeight());
    }

    @Test
    void engineError() {
        Renderers.set("Failing", spec -> {
            throw new IllegalStateException("no browser");
        });
        IOException error = assertThrows(IOException.class, () -> Plot.toSVG(spec(), new File(folder, "chart.svg")));
        assertTrue(error.getMessage().contains("no browser"), error.getMessage());
    }

    @Test
    void engineImplementingTheInterface() throws IOException {
        Renderers.set(new VegaRenderer() {
            @Override
            public String toSVG(String spec, String folder) {
                assertEquals(Plot.getDematFolder(), folder);
                return SVG;
            }
        });
        File svg = new File(folder, "chart.svg");
        Plot.toSVG(spec(), svg);
        assertTrue(svg.isFile());
        Renderers.set(null);
        assertNull(Renderers.find(), "back to the engines of the classpath: none");
    }
}
