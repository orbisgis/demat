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
import org.orbisgis.demat.VegaRenderer;

import java.io.IOException;

/**
 * The Javet engine: vega-lite run by the V8 engine of Javet (V8 runtime, without Node.js). Registered with the
 * {@link java.util.ServiceLoader}, it is used by demat-core when this module is in the classpath.
 *
 * Javet needs its native library for the system: the module declares the ones of Linux and Windows (x86_64);
 * another system needs its Javet library (com.caoccao.javet:javet-v8-macos-arm64...).
 *
 * @author Erwan Bocher, CNRS 2023-2026
 */
public class JavetRenderer implements VegaRenderer {

    private static JavascriptEngine engine;

    @Override
    public String toSVG(String spec, String dematFolder) throws IOException {
        synchronized (JavetRenderer.class) {
            try {
                if (engine == null) {
                    engine = new JavascriptEngine(dematFolder);
                } else {
                    engine.setDirectory(dematFolder);
                }
                return engine.toSVG(spec);
            } catch (JavetException e) {
                throw new IOException("Javet cannot render the chart: " + e.getMessage(), e);
            } catch (RuntimeException | LinkageError e) {
                // the native library of Javet is missing for this system...
                throw new IOException("Javet cannot render the chart: " + e.getMessage(), e);
            }
        }
    }

    @Override
    public String getName() {
        return "Javet";
    }

    /**
     * @return the engine, created by the first rendering (null before)
     */
    public static JavascriptEngine getEngine() {
        return engine;
    }
}
