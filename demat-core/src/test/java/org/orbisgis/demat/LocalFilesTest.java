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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The local files of a spec (data:url), replaced by their content.
 */
public class LocalFilesTest {

    private static Map<String, Object> map(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put((String) keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    @Test
    void urlChannelOfImages() {
        // scatter_image: "url" in the encoding is a channel, not a file
        Map<String, Object> spec = map(
                "data", map("values", new ArrayList<>(List.of(map("x", 1, "img", "data/ffox.png")))),
                "mark", "image",
                "encoding", map("url", map("field", "img", "type", "nominal")));
        assertDoesNotThrow(() -> Plot.findDeep(spec));
        assertEquals(map("field", "img", "type", "nominal"), ((Map<?, ?>) spec.get("encoding")).get("url"));
    }

    @Test
    void localFilesInDataLayersAndLookups() {
        Map<String, Object> top = map("url", "/tmp/a.csv");
        Map<String, Object> layer = map("url", "/tmp/b.json");
        Map<String, Object> lookup = map("url", "/tmp/c.tsv");
        Map<String, Object> remote = map("url", "https://example.org/d.csv");
        Map<String, Object> spec = map(
                "data", top,
                "layer", List.of(map("data", layer, "mark", "point")),
                "transform", List.of(map("lookup", "id", "from", map("data", lookup, "key", "id"))),
                "vconcat", List.of(map("data", remote, "mark", "bar")));
        Plot.findDeep(spec);
        assertTrue(top.get("values") instanceof LocalFile);
        assertTrue(layer.get("values") instanceof LocalFile);
        assertTrue(lookup.get("values") instanceof LocalFile, "the data of a lookup too");
        assertEquals("https://example.org/d.csv", remote.get("url"), "the web addresses are kept");
        assertFalse(top.containsKey("url"));
    }
}
