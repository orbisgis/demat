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

/**
 * Renders a Vega-Lite specification as an SVG document: the engine used by {@link Plot#toSVG} and
 * {@link Plot#toPNG}.
 *
 * demat-core has no engine: the module {@code demat} gives one running vega-lite with Javet, and a host
 * application can give its own (a web browser...) with {@link Renderers#set}. An engine found by
 * {@link java.util.ServiceLoader} is registered in {@code META-INF/services/org.orbisgis.demat.VegaRenderer}.
 *
 * @author Erwan Bocher, CNRS 2023-2026
 */
public interface VegaRenderer {

    /**
     * @param spec a Vega-Lite specification, as JSON
     * @param dematFolder the folder of demat ({@link Plot#getDematFolder()}), where the vega libraries can be
     *                    deployed
     * @return the SVG document of the chart
     * @throws IOException if the chart cannot be rendered
     */
    String toSVG(String spec, String dematFolder) throws IOException;

    /**
     * @return the name of the engine, for the messages
     */
    default String getName() {
        return getClass().getSimpleName();
    }
}
