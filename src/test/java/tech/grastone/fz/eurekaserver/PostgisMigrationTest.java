package tech.grastone.fz.eurekaserver;

import java.sql.DriverManager;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="FRNU_LOCAL_PG_TEST", matches="true")
class PostgisMigrationTest {
    @Test void migrateEmptyClusterAndReplay() throws Exception {
        try (var db = DriverManager.getConnection("jdbc:postgresql://127.0.0.1:55487/frnu_stage7",
                     "frnu_test", System.getenv("FRNU_LOCAL_PG_PASSWORD"));
             var resources = new ClassLoaderResourceAccessor();
             var statement = db.createStatement()) {
            try (var rs = statement.executeQuery("select count(*) from information_schema.tables where table_schema not in ('pg_catalog','information_schema')")) {
                assertTrue(rs.next());
                assertEquals(0, rs.getInt(1));
            }
            try (var migration = new Liquibase("db/changelog/db.changelog-master.yaml",resources,new JdbcConnection(db))) {
                for (int pass = 0; pass < 2; pass++) {
                    migration.update(new Contexts(),new LabelExpression());
                    assertTrue(migration.listUnrunChangeSets(new Contexts(),new LabelExpression()).isEmpty());
                    try (var rs = statement.executeQuery("select ST_DWithin('POINT(0 0)'::geography,'POINT(0 0)'::geography,1), (select count(*) from \"user\".users where founder_premium_expiry is not null)")) {
                        assertTrue(rs.next());
                        assertTrue(rs.getBoolean(1));
                        assertEquals(0,rs.getInt(2));
                    }
                }
            }
        }
    }
}
