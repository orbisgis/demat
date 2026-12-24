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
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The data of the web addresses, downloaded for the V8 runtime. No native library needed.
 */
public class RemoteDataTest {

    private static HttpServer server;
    private static String base;
    private static final AtomicInteger downloads = new AtomicInteger();
    private static final ObjectMapper mapper = new ObjectMapper();

    @BeforeAll
    static void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            byte[] body;
            int status = 200;
            if (path.endsWith("cars.csv")) {
                body = "name,hp\nchevelle,130\n".getBytes(StandardCharsets.UTF_8);
            } else if (path.endsWith("us.json")) {
                body = "{\"type\":\"Topology\",\"objects\":{}}".getBytes(StandardCharsets.UTF_8);
            } else {
                status = 404;
                body = new byte[0];
            }
            downloads.incrementAndGet();
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        base = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    @Test
    void noWebAddress() throws IOException {
        String spec = "{\"data\":{\"url\":\"data/cars.json\"},\"mark\":\"point\"}";
        assertSame(spec, RemoteData.inline(spec, mapper));
    }

    @Test
    void csvAndTopojson() throws IOException {
        downloads.set(0);
        String spec = "{\"layer\":["
                + "{\"data\":{\"url\":\"" + base + "/cars.csv\"},\"mark\":\"point\"},"
                + "{\"data\":{\"url\":\"" + base + "/cars.csv?v=1\"},\"mark\":\"line\"},"
                + "{\"data\":{\"url\":\"" + base + "/us.json\",\"format\":{\"type\":\"topojson\",\"feature\":\"x\"}},"
                + "\"mark\":\"geoshape\"},"
                + "{\"data\":{\"url\":\"" + base + "/cars.csv\"},\"mark\":\"bar\"}"
                + "],\"usermeta\":{\"url\":\"" + base + "/not-data.csv\"}}";
        JsonNode result = mapper.readTree(RemoteData.inline(spec, mapper));
        JsonNode csv = result.get("layer").get(0).get("data");
        assertFalse(csv.has("url"));
        assertEquals("name,hp\nchevelle,130\n", csv.get("values").asText());
        assertEquals("csv", csv.get("format").get("type").asText());
        assertEquals("csv", result.get("layer").get(1).get("data").get("format").get("type").asText(),
                "the query string is not part of the extension");
        JsonNode topojson = result.get("layer").get(2).get("data");
        assertEquals("topojson", topojson.get("format").get("type").asText(), "the format of the spec is kept");
        assertEquals("x", topojson.get("format").get("feature").asText());
        assertTrue(topojson.get("values").asText().contains("Topology"));
        // the address only in "data" objects; the same address downloaded once
        assertEquals(base + "/not-data.csv", result.get("usermeta").get("url").asText());
        assertEquals(3, downloads.get());
    }

    @Test
    void missingFile() {
        String spec = "{\"data\":{\"url\":\"" + base + "/missing.json\"},\"mark\":\"point\"}";
        IOException error = assertThrows(IOException.class, () -> RemoteData.inline(spec, mapper));
        assertTrue(error.getMessage().contains("404"), error.getMessage());
    }

    @Test
    void types() {
        assertEquals("csv", RemoteData.type("https://x.org/a.CSV"));
        assertEquals("tsv", RemoteData.type("https://x.org/a.tsv#top"));
        assertEquals("json", RemoteData.type("https://x.org/a.json"));
        assertEquals("json", RemoteData.type("https://x.org/data"));
    }
}
