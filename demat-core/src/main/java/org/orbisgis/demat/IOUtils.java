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

import com.kitfox.svg.SVGException;

import java.io.*;
import java.nio.charset.StandardCharsets;

/**
 * @author Erwan Bocher, CNRS 2023-2024
 */
public class IOUtils{

    /**
     * Render the vega-lite spec with the engine ({@link Renderers}) and rasterize the svg as PNG
     *
     * @param json the vega-lite spec
     * @param jsDirectory the demat folder, where an engine can deploy the vega libraries
     * @param outputImage the PNG file
     * @param delete true to replace an existing file
     * @return the absolute path of the file
     * @throws IOException if the chart cannot be rendered or saved, or if there is no engine
     */
    static String saveAsPNG(String json, String jsDirectory, File outputImage, boolean delete) throws IOException {
        if (outputImage.exists() && delete) {
            outputImage.delete();
        }
        String svg = Renderers.get().toSVG(json, jsDirectory);
        try {
            new SvgRasterizer().save(svg, 2, outputImage);
        } catch (SVGException e) {
            throw new IOException("Cannot save the PNG file", e);
        }
        return outputImage.getAbsolutePath();
    }

    /**
     * Render the vega-lite spec with the engine ({@link Renderers}) and save it into a svg file
     *
     * @param spec the vega-lite spec
     * @param jsDirectory the demat folder, where an engine can deploy the vega libraries
     * @param outputSVG the SVG file
     * @param delete true to replace an existing file
     * @return the absolute path of the file
     * @throws IOException if the chart cannot be rendered or saved, or if there is no engine
     */
    static String saveAsSVG(String spec, String jsDirectory, File outputSVG, boolean delete) throws IOException {
        if (outputSVG.exists() && delete) {
            outputSVG.delete();
        }
        String svg = Renderers.get().toSVG(spec, jsDirectory);
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(outputSVG), StandardCharsets.UTF_8)) {
            writer.write(svg);
        }
        return outputSVG.getAbsolutePath();
    }

    /**
     * Save a  json
     * @param json
     * @param outputJson
     * @param delete
     * @return
     */
    static String saveAsJSON(String json, File outputJson, boolean delete){
        if (outputJson.exists()) {
            if (delete) {
                outputJson.delete();
            }
        }
        try {
            FileWriter fileWriter = new FileWriter(outputJson);
            fileWriter.write(json);
            fileWriter.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return outputJson.getAbsolutePath();
    }

    /**
     * Save the vega-spec as and HTML file
     * @param json
     * @param jsDirectory
     * @param outputHTML
     * @param delete
     * @return
     * @throws IOException
     */
    static String saveAsHTML(String json, String jsDirectory, File outputHTML, boolean delete) throws IOException {
        FileUtils.deployJSFiles(new File(jsDirectory));
        if (outputHTML == null) {
            return null;
        }
        if (outputHTML.exists()) {
            if (delete) {
                outputHTML.delete();
            } else {
                return null;
            }
        }
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(outputHTML), StandardCharsets.UTF_8)) {
            writer.write(htmlPage(json, new File(jsDirectory, FileUtils.JS_FOLDER)));
        }
        return outputHTML.getAbsolutePath();
    }

    /**
     * The HTML page displaying a vega-lite spec with vega-embed
     *
     * @param json the vega-lite spec
     * @param jsFolder the folder of the vega libraries
     * @return the page
     */
    static String htmlPage(String json, File jsFolder) {
        StringBuilder page = new StringBuilder(json.length() + 512);
        page.append("<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"UTF-8\">\n");
        for (String library : FileUtils.JS_FILES) {
            // A file URL: a path is not a valid address on Windows (back slashes)
            page.append("<script src=\"").append(escapeAttribute(new File(jsFolder, library).toURI().toString()))
                    .append("\"></script>\n");
        }
        page.append("</head>\n<body>\n<div id=\"demat\"></div>\n<script>\n")
                .append("vegaEmbed('#demat', ").append(escapeScript(json))
                .append(", {renderer: 'svg', downloadFileName: 'demat_chart'}).catch(console.error);\n")
                .append("</script>\n</body>\n</html>\n");
        return page.toString();
    }

    /**
     * Escape a JSON text written in a script element: "&lt;/script&gt;" or "&lt;!--" in a value would end the
     * script. '&lt;' can only be in the strings of a JSON text, where \\u003c is the same character; the line
     * separators U+2028 and U+2029 are escaped for the old JavaScript engines.
     */
    static String escapeScript(String json) {
        return json.replace("<", "\\u003c").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
    }

    private static String escapeAttribute(String value) {
        return value.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;");
    }
}
