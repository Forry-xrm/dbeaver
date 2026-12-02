/*
 * DBeaver - Universal Database Manager
 * Copyright (C) 2010-2026 DBeaver Corp and others
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jkiss.dbeaver.model.data.order;

import org.jkiss.code.NotNull;
import org.jkiss.dbeaver.DBException;
import org.jkiss.dbeaver.model.DBPDataSource;
import org.jkiss.dbeaver.model.DBPIdentifierCase;
import org.jkiss.dbeaver.model.data.DBDDataFilter;
import org.jkiss.dbeaver.model.impl.sql.BasicSQLDialect;
import org.jkiss.dbeaver.model.runtime.DBRProgressMonitor;
import org.jkiss.dbeaver.model.struct.DBSEntityConstraintType;
import org.jkiss.dbeaver.model.struct.rdb.DBSTable;
import org.jkiss.dbeaver.model.struct.rdb.DBSTableColumn;
import org.jkiss.dbeaver.model.struct.rdb.DBSTableIndex;
import org.jkiss.dbeaver.model.struct.rdb.DBSTableIndexColumn;
import org.jkiss.junit.DBeaverUnitTest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

public class OrderingUtilsTest extends DBeaverUnitTest {

    private static final BasicSQLDialect DIALECT = new BasicSQLDialect() {
        @NotNull
        @Override
        public String[][] getIdentifierQuoteStrings() {
            return new String[][]{{"\"", "\""}};
        }

        @NotNull
        @Override
        public DBPIdentifierCase storesUnquotedCase() {
            return DBPIdentifierCase.LOWER;
        }

        @NotNull
        @Override
        public DBPIdentifierCase storesQuotedCase() {
            return DBPIdentifierCase.MIXED;
        }
    };

    @Test
    public void testServerSideOrderingUsesPrimaryIndex() throws DBException {
        DBRProgressMonitor monitor = Mockito.mock(DBRProgressMonitor.class);
        DBPDataSource dataSource = Mockito.mock(DBPDataSource.class);
        Mockito.when(dataSource.getSQLDialect()).thenReturn(DIALECT);

        DBSTableColumn idColumn = Mockito.mock(DBSTableColumn.class);
        Mockito.when(idColumn.getName()).thenReturn("id");
        Mockito.when(idColumn.isRequired()).thenReturn(true);
        DBSTableColumn uuidColumn = Mockito.mock(DBSTableColumn.class);
        Mockito.when(uuidColumn.getName()).thenReturn("uuid");
        Mockito.when(uuidColumn.isRequired()).thenReturn(true);

        DBSTableIndex primaryIndex = Mockito.mock(DBSTableIndex.class);
        Mockito.when(primaryIndex.getConstraintType()).thenReturn(DBSEntityConstraintType.INDEX);
        Mockito.when(primaryIndex.isPrimary()).thenReturn(true);
        Mockito.when(primaryIndex.isUnique()).thenReturn(true);
        Mockito.doReturn(List.of(indexColumn(idColumn))).when(primaryIndex).getAttributeReferences(monitor);

        DBSTableIndex uniqueIndex = Mockito.mock(DBSTableIndex.class);
        Mockito.when(uniqueIndex.getConstraintType()).thenReturn(DBSEntityConstraintType.INDEX);
        Mockito.when(uniqueIndex.isUnique()).thenReturn(true);
        Mockito.doReturn(List.of(indexColumn(uuidColumn))).when(uniqueIndex).getAttributeReferences(monitor);

        DBSTable table = Mockito.mock(DBSTable.class);
        Mockito.when(table.getDataSource()).thenReturn(dataSource);
        Mockito.doReturn(List.of(idColumn, uuidColumn)).when(table).getAttributes(monitor);
        Mockito.doReturn(List.of(primaryIndex, uniqueIndex)).when(table).getIndexes(monitor);

        DBDDataFilter dataFilter = new DBDDataFilter();
        OrderingUtils.addOrderingOnServerSide(monitor, table, dataFilter, OrderingPolicy.PRIMARY_KEY_DESC);

        Assertions.assertEquals("id DESC", dataFilter.getOrder());
    }

    private static DBSTableIndexColumn indexColumn(DBSTableColumn column) {
        DBSTableIndexColumn indexColumn = Mockito.mock(DBSTableIndexColumn.class);
        Mockito.when(indexColumn.getAttribute()).thenReturn(column);
        Mockito.when(indexColumn.getTableColumn()).thenReturn(column);
        return indexColumn;
    }
}