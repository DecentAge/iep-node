/******************************************************************************
 * Copyright © 2013-2016 The Nxt Core Developers.                             *
 *                                                                            *
 * See the AUTHORS.txt, DEVELOPER-AGREEMENT.txt and LICENSE.txt files at      *
 * the top-level directory of this distribution for the individual copyright  *
 * holder information and the developer policies on copyright and licensing.  *
 *                                                                            *
 * Unless otherwise agreed in a custom licensing agreement, no part of the    *
 * Nxt software, including this file, may be copied, modified, propagated,    *
 * or distributed except according to the terms contained in the LICENSE.txt  *
 * file.                                                                      *
 *                                                                            *
 * Removal or modification of this copyright notice is prohibited.            *
 *                                                                            *
 ******************************************************************************/

package xin;

import xin.db.ArrayColumnTypes;
import xin.db.BasicDb;
import xin.db.FullTextTrigger;
import xin.db.H2LegacyMigrator;
import xin.db.TransactionalDb;
import xin.util.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public final class Db {

    public static final String PREFIX = "xin.db";
    public static final TransactionalDb db = new TransactionalDb(new BasicDb.DbProperties()
            .maxCacheSize(Xin.getIntProperty("xin.dbCacheKB"))
            .dbUrl(Xin.getStringProperty(PREFIX + "Url"))
            .dbType(Xin.getStringProperty(PREFIX + "Type"))
            .dbDir(Xin.getStringProperty(PREFIX + "Dir"))
            .dbParams(Xin.getStringProperty(PREFIX + "Params"))
            .dbUsername(Xin.getStringProperty(PREFIX + "Username"))
            .dbPassword(Xin.getStringProperty(PREFIX + "Password", null, true))
            .maxConnections(Xin.getIntProperty("xin.maxDbConnections"))
            .loginTimeout(Xin.getIntProperty("xin.dbLoginTimeout"))
            .defaultLockTimeout(Xin.getIntProperty("xin.dbDefaultLockTimeout") * 1000)
            .maxMemoryRows( Xin.getIntProperty("xin.dbMaxMemoryRows") )
            // .maxOperationRows( Xin.getIntProperty("xin.dbMaxOperationRows") )  // speed up trim and prevent temp disk files
    );

    static void init() {
        if ("h2".equalsIgnoreCase(Xin.getStringProperty(PREFIX + "Type"))
                && Xin.getStringProperty(PREFIX + "Url") == null) {
            H2LegacyMigrator.migrateIfNeeded(
                    Xin.getDbDir(Xin.getStringProperty(PREFIX + "Dir")),
                    Xin.getStringProperty(PREFIX + "Username"),
                    Xin.getStringProperty(PREFIX + "Password", null, true));
        }
        db.init(new XinDbVersion());
        try (Connection con = db.getConnection()) {
            List<String> wrongTypes = ArrayColumnTypes.mismatches(con);
            if (!wrongTypes.isEmpty()) {
                throw new RuntimeException("Database ARRAY columns have the wrong element type: " + wrongTypes
                        + ". Rebuild the database from the network.");
            }
        } catch (SQLException e) {
            throw new RuntimeException(e.toString(), e);
        }
        try (Connection con = db.getConnection()) {
            FullTextTrigger.rebuildIfRequired(con);
        } catch (SQLException e) {
            // search stays empty until luceneReindex is run; the node itself is unaffected
            Logger.logErrorMessage("Unable to rebuild the Lucene search index", e);
        }
    }

    static void shutdown() {
        db.shutdown();
    }

    private Db() {
    } // never

}
