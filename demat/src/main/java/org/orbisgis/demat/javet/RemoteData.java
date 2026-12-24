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
package org.orbisgis.demat.javet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * The data of a specification read from a web address ({@code "data": {"url": "https://..."}}): the V8 runtime
 * cannot download it (no fetch, as a web browser or Node.js has), so the engine downloads it before the rendering
 * and puts its text in the specification ({@code "values"}, with the {@code "format"} type of the file).
 *
 * The local files are already in the specification (LocalFile); the other addresses (relative ones...) are left as
 * they are.
 *
 * @author Erwan Bocher, CNRS 2023-2026
 */
final class RemoteData {

    private static final int TIMEOUT = 30000;

    private RemoteData() {
    }

    /**
     * @param spec   a Vega-Lite specification, as JSON
     * @param mapper reads and writes the JSON
     * @return the specification with the data of the web addresses, or the same text if there is none
     * @throws IOException if a file cannot be downloaded
     */
    static String inline(String spec, ObjectMapper mapper) throws IOException {
        if (!spec.contains("http://") && !spec.contains("https://")) {
            return spec;
        }
        JsonNode root = mapper.readTree(spec);
        return inline(root, null, new HashMap<>()) ? mapper.writeValueAsString(root) : spec;
    }

    /**
     * @param key the name of the node in its parent: the data are the objects named "data"
     * @return true if the node changed
     */
    private static boolean inline(JsonNode node, String key, Map<String, String> downloaded) throws IOException {
        boolean changed = false;
        if (node.isObject()) {
            ObjectNode object = (ObjectNode) node;
            JsonNode url = object.get("url");
            if ("data".equals(key) && url != null && url.isTextual() && isWebAddress(url.asText())
                    && !object.has("values")) {
                String address = url.asText();
                String text = downloaded.get(address);
                if (text == null) {
                    text = download(address);
                    downloaded.put(address, text);
                }
                object.remove("url");
                object.put("values", text);
                JsonNode format = object.get("format");
                ObjectNode formatObject = format != null && format.isObject() ? (ObjectNode) format
                        : object.putObject("format");
                if (!formatObject.has("type")) {
                    formatObject.put("type", type(address));
                }
                changed = true;
            }
            Iterator<Map.Entry<String, JsonNode>> fields = object.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                changed |= inline(field.getValue(), field.getKey(), downloaded);
            }
        } else if (node.isArray()) {
            for (JsonNode element : node) {
                changed |= inline(element, null, downloaded);
            }
        }
        return changed;
    }

    static boolean isWebAddress(String address) {
        String lower = address.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    /**
     * @return the format of a file from its extension, as vega does: csv, tsv, else json
     */
    static String type(String address) {
        String path = address.toLowerCase(Locale.ROOT);
        int end = path.length();
        for (char c : new char[]{'?', '#'}) {
            int index = path.indexOf(c);
            if (index >= 0 && index < end) {
                end = index;
            }
        }
        path = path.substring(0, end);
        if (path.endsWith(".csv")) {
            return "csv";
        }
        if (path.endsWith(".tsv")) {
            return "tsv";
        }
        return "json";
    }

    private static String download(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);
        connection.setInstanceFollowRedirects(true);
        try {
            int status = connection.getResponseCode();
            if (status >= 400) {
                throw new IOException("Cannot download the data " + address + ": HTTP " + status);
            }
            try (InputStream input = connection.getInputStream()) {
                return new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }
}
