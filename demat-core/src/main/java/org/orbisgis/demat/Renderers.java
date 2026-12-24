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

import java.io.IOException;
import java.util.Iterator;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.function.Function;

/**
 * The engine rendering the charts as SVG and PNG.
 *
 * The engine is the one set with {@link #set}, else the first one found by {@link ServiceLoader} (the module
 * {@code demat} gives the Javet engine). Without engine, {@link Plot#toSVG} and {@link Plot#toPNG} fail with a
 * message telling which module to add; the JSON and HTML exports need no engine.
 *
 * @author Erwan Bocher, CNRS 2023-2026
 */
public final class Renderers {

    private static volatile VegaRenderer renderer;

    private Renderers() {
    }

    /**
     * Use an engine.
     *
     * @param engine the engine, null to use again the one found by {@link ServiceLoader}
     */
    public static void set(VegaRenderer engine) {
        renderer = engine;
    }

    /**
     * Use an engine given as a function, for an application which cannot implement {@link VegaRenderer} (an
     * other class loader): only the JDK types are used.
     *
     * @param name   name of the engine
     * @param toSVG  gives the SVG document of a Vega-Lite specification (JSON)
     */
    public static void set(String name, Function<String, String> toSVG) {
        if (toSVG == null) {
            set(null);
            return;
        }
        set(new VegaRenderer() {
            @Override
            public String toSVG(String spec, String dematFolder) throws IOException {
                try {
                    return toSVG.apply(spec);
                } catch (RuntimeException e) {
                    throw new IOException("The " + name + " engine cannot render the chart: " + e.getMessage(), e);
                }
            }

            @Override
            public String getName() {
                return name;
            }
        });
    }

    /**
     * @return the engine, null if there is none
     */
    public static VegaRenderer find() {
        VegaRenderer current = renderer;
        if (current != null) {
            return current;
        }
        current = load(Thread.currentThread().getContextClassLoader());
        if (current == null) {
            current = load(Renderers.class.getClassLoader());
        }
        if (current != null) {
            renderer = current;
        }
        return current;
    }

    /**
     * @return the engine
     * @throws IOException if there is none
     */
    static VegaRenderer get() throws IOException {
        VegaRenderer current = find();
        if (current == null) {
            throw new IOException("No engine to render the chart as SVG or PNG. Add the module org.orbisgis:demat "
                    + "(Javet engine) with its native library for this system, or set an engine with "
                    + "Renderers.set(...). The JSON and HTML exports need no engine.");
        }
        return current;
    }

    private static VegaRenderer load(ClassLoader loader) {
        if (loader == null) {
            return null;
        }
        try {
            Iterator<VegaRenderer> engines = ServiceLoader.load(VegaRenderer.class, loader).iterator();
            while (engines.hasNext()) {
                try {
                    return engines.next();
                } catch (ServiceConfigurationError e) {
                    // an engine which cannot be loaded (a missing library): the next one
                }
            }
        } catch (ServiceConfigurationError e) {
            // no usable engine
        }
        return null;
    }
}
