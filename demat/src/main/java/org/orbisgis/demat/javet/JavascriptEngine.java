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

import com.caoccao.javet.exceptions.JavetException;
import com.caoccao.javet.interop.V8Guard;
import com.caoccao.javet.interop.V8Host;
import com.caoccao.javet.interop.V8Runtime;
import com.caoccao.javet.interop.engine.IJavetEngine;
import com.caoccao.javet.interop.engine.JavetEnginePool;
import com.caoccao.javet.values.V8Value;
import com.caoccao.javet.values.reference.V8ValueObject;
import com.caoccao.javet.values.reference.V8ValuePromise;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.orbisgis.demat.FileUtils;
import org.orbisgis.demat.SvgRasterizer;
import com.kitfox.svg.SVGException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.io.InputStream;

/**
 * This class uses the javet library to execute javascript code on V8 runtime.
 *
 * The runtime is a V8 runtime (not a Node.js one): vega and vega-lite need only JavaScript, and the native library
 * of V8 is lighter. What vega uses and V8 does not have (console, structuredClone, timers) is added by
 * {@code v8-runtime.js}; the timers are run by {@link #toSVG} once the promises are done, as an event loop would.
 *
 * @author Erwan Bocher, CNRS 2023-2024
 */
public class JavascriptEngine {

    /** The script adding to V8 what vega needs (console, structuredClone, timers) */
    static final String V8_RUNTIME = "v8-runtime.js";
    /** Maximum number of timers run for one chart: vega uses a few to wait for its resources */
    static final int MAX_TIMERS = 100000;

    V8Host v8Host;
    JavetEnginePool<V8Runtime> javetEnginePool;
    private V8Runtime v8Runtime;

    private String jsDirectory;

    private ObjectMapper jsonMapper;

    /**
     * Initialize JavetEnginePool
     */
    public JavascriptEngine(String jsDirectory) {
        v8Host = V8Host.getV8Instance();
        javetEnginePool = new JavetEnginePool<>();
        //TODO update -> javetEnginePool.getConfig().setEngineGuardCheckIntervalMillis(1000);
        javetEnginePool.getConfig().setJSRuntimeType(v8Host.getJSRuntimeType());
        this.jsDirectory = jsDirectory;
        try {
            initV8Engine();
        } catch (JavetException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    public V8Host getV8Host() {
        return v8Host;
    }


    void initV8Engine() throws JavetException, IOException {
        FileUtils.deployJSFiles(new File(jsDirectory));
        IJavetEngine iJavetEngine = javetEnginePool.getEngine();
        v8Runtime = iJavetEngine.getV8Runtime();
        v8Runtime.allowEval(true);
        try (V8Guard v8Guard = iJavetEngine.getGuard(30000)) {
            // What vega needs and V8 does not have: console, structuredClone, timers
            v8Runtime.getExecutor(readResource(V8_RUNTIME)).executeVoid();
            //Loading the vega-lite libs
        v8Runtime.getExecutor(new File(jsDirectory + File.separator + FileUtils.JS_FOLDER + File.separator + FileUtils.JS_FILES[0])).executeVoid();
        v8Runtime.getExecutor(new File(jsDirectory + File.separator + FileUtils.JS_FOLDER + File.separator + FileUtils.JS_FILES[1])).executeVoid();

        //Loading the SVG function
        String svgFunction = "var jsonFile;"+
                "function svg() {\n" +
                "var vegaspec = vegaLite.compile(JSON.parse(jsonFile)).spec;" +
                "    var view = new vega.View(vega.parse(vegaspec))\n" +
                "            .renderer('none')\n" +
                "            .initialize()\n" +
                "            .run()\n" +
                "            ;\n" +
                "    return view.toSVG();\n" +
                "}";
        v8Runtime.getExecutor(svgFunction).executeVoid();
        jsonMapper = new ObjectMapper();
        }
    }

    /**
     * Render the vega-lite chart as SVG
     *
     * @param json the vega-lite spec
     * @return the SVG document
     * @throws JavetException if the javascript cannot be run
     */
    public synchronized String toSVG(String json) throws JavetException {
        try (V8ValueObject v8ValueObject = v8Runtime.createV8ValueObject()) {
            v8Runtime.getGlobalObject().set("jsonFile", v8ValueObject);
        }
        // V8 cannot download: the data of the web addresses are put in the spec before
        try {
            json = RemoteData.inline(json, jsonMapper);
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
        v8Runtime.getGlobalObject().set("jsonFile", json);
        try (V8ValuePromise v8ValuePromise = v8Runtime.getExecutor("svg();").execute()) {
            // An event loop: the microtasks (promises), then the next timer, until the chart is rendered
            v8Runtime.await();
            for (int i = 0; i < MAX_TIMERS && v8ValuePromise.isPending(); i++) {
                if (!v8Runtime.getExecutor("__dematRunTimer();").executeBoolean()) {
                    break;
                }
                v8Runtime.await();
            }
            if (v8ValuePromise.isFulfilled()) {
                try (V8Value result = v8ValuePromise.getResult()) {
                    return result.toString();
                }
            }
            if (v8ValuePromise.isRejected()) {
                try (V8Value error = v8ValuePromise.getResult()) {
                    throw new RuntimeException("Cannot render the chart as SVG: " + error);
                }
            }
            throw new RuntimeException("Cannot render the chart as SVG: the rendering did not end");
        } finally {
            v8Runtime.getGlobalObject().delete("jsonFile");
        }
    }

    /**
     * Save the vega-lite chart in a SVG file
     *
     * @param json the vega-lite spec
     * @param outputFile the file to store the result
     * @param delete true to replace an existing file
     * @return the absolute path of the file
     */
    public String saveSVG(String json, File outputFile, boolean delete) throws JavetException, IOException {
        if (outputFile.exists() && delete) {
            outputFile.delete();
        }
        String svg = toSVG(json);
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(outputFile), StandardCharsets.UTF_8)) {
            writer.write(svg);
        }
        return outputFile.getAbsolutePath();
    }

    /**
     * Save the vega-lite chart in a PNG file
     *
     * @param vega_spec the input vega spec
     * @param outputFile the file to store the result
     * @param delete true to replace an existing file
     * @param ratio the scale of the image
     * @return the absolute path of the file
     */
    public String savePNG(String vega_spec, File outputFile, boolean delete, float ratio) throws JavetException {
        if (outputFile.exists() && delete) {
            outputFile.delete();
        }
        String svg = toSVG(vega_spec);
        try {
            new SvgRasterizer().save(svg, ratio, outputFile);
        } catch (IOException | SVGException e) {
            throw new RuntimeException("Cannot save the PNG file", e);
        }
        return outputFile.getAbsolutePath();
    }


    public synchronized void setDirectory(String jsDirectory) throws JavetException, IOException {
        if (!this.jsDirectory.equals(jsDirectory)) {
            this.jsDirectory = jsDirectory;
            initV8Engine();
        }
    }

    /**
     * @return the text of a resource of this package
     */
    static String readResource(String name) throws IOException {
        try (InputStream input = JavascriptEngine.class.getResourceAsStream(name)) {
            if (input == null) {
                throw new IOException("Missing resource " + name);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
