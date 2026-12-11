package com.group42.migration;

import com.group42.boot.SmartDietApplication;
import com.group42.dao.UserMapper;
import com.github.pagehelper.PageInterceptor;
import org.apache.ibatis.session.SqlSessionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = {SmartDietApplication.class, ApplicationMigrationTest.InMemoryDatabase.class}, webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {"spring.profiles.active=migration-test", "spring.sql.init.mode=never", "spring.datasource.url=jdbc:h2:mem:migration;MODE=MySQL;DB_CLOSE_DELAY=-1", "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa", "spring.datasource.password="})
class ApplicationMigrationTest {
    @Autowired DataSource dataSource;
    @Autowired SqlSessionFactory sessionFactory;

    @Test
    void startsTheApplicationAndRegistersMappersAndPaginationWithAnInMemoryDatabase() throws Exception {
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement(); var result = statement.executeQuery("SELECT 1")) {
            assertTrue(connection.getMetaData().getURL().startsWith("jdbc:h2:mem:migration"));
            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
        assertTrue(sessionFactory.getConfiguration().hasMapper(UserMapper.class));
        assertTrue(sessionFactory.getConfiguration().getInterceptors().stream().anyMatch(PageInterceptor.class::isInstance));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class InMemoryDatabase {
        @Bean
        @Primary
        DataSource dataSource() {
            JdbcDataSource source = new JdbcDataSource();
            source.setURL("jdbc:h2:mem:migration;MODE=MySQL;DB_CLOSE_DELAY=-1");
            source.setUser("sa");
            source.setPassword("");
            return source;
        }
    }
}
