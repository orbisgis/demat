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

import com.fasterxml.jackson.databind.module.SimpleModule;
import org.orbisgis.data.api.dataset.ITable;

/**
 * The serialization of the tables of orbisdata ({@code ITable}) in the specifications.
 *
 * orbisdata (data-api) is an optional dependency of demat-core: this class, the only one referencing it with
 * {@link TableSerializer}, is loaded only when it is in the classpath (see {@link Plot#getJSONMapper()}).
 *
 * @author Erwan Bocher, CNRS 2023-2026
 */
final class TableModule {

    /** A class of data-api, to know if it is in the classpath */
    static final String TABLE_CLASS = "org.orbisgis.data.api.dataset.ITable";

    private TableModule() {
    }

    /**
     * @return true if the tables of orbisdata can be serialized (data-api in the classpath)
     */
    static boolean isAvailable() {
        try {
            Class.forName(TABLE_CLASS, false, TableModule.class.getClassLoader());
            Class.forName("org.h2gis.utilities.jts_utils.GeometryFeatureUtils", false,
                    TableModule.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /**
     * @return the jackson module serializing the tables
     */
    static SimpleModule create() {
        SimpleModule tableModule = new SimpleModule();
        tableModule.addSerializer(ITable.class, new TableSerializer());
        return tableModule;
    }
}
