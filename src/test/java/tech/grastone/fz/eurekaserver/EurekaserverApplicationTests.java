package tech.grastone.fz.eurekaserver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Never apply the deployment changelog to a configured database from a context test.
@SpringBootTest(properties={"spring.liquibase.enabled=false",
        "spring.datasource.url=jdbc:postgresql://127.0.0.1:1/test",
        "eureka.client.register-with-eureka=false","eureka.client.fetch-registry=false"})
class EurekaserverApplicationTests {

	@Test
	void contextLoads() {
	}

    @Test
    void changelogResolvesWithoutConnectingToADeployment() throws Exception {
        var file = "db/changelog/db.changelog-master.yaml";
        try (var resources = new liquibase.resource.ClassLoaderResourceAccessor()) {
            var parser = liquibase.parser.ChangeLogParserFactory.getInstance().getParser(file,resources);
            var log = parser.parse(file,new liquibase.changelog.ChangeLogParameters(),resources);
            var changes = log.getChangeSets();
            org.junit.jupiter.api.Assertions.assertFalse(changes.isEmpty());
            var ids = new java.util.HashSet<String>();
            for (var change : changes) {
                org.junit.jupiter.api.Assertions.assertTrue(ids.add(change.getFilePath()+":"+change.getAuthor()+":"+change.getId()));
            }
        }
    }

}
