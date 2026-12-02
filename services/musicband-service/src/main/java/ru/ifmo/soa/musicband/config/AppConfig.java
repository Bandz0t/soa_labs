package ru.ifmo.soa.musicband.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;

/**
 * Настройки читаются из classpath:musicband.properties, затем переопределяются
 * внешним файлом из системного свойства soa.config (на Helios: ~/soa-lab2/conf/musicband.properties).
 * Пароль БД в репозиторий не попадает: драйвер PostgreSQL берёт его из ~/.pgpass.
 */
@Configuration
@EnableTransactionManagement
@ComponentScan("ru.ifmo.soa.musicband.repo")
@PropertySource("classpath:musicband.properties")
@PropertySource(value = "file:${soa.config:musicband.properties}", ignoreResourceNotFound = true)
public class AppConfig {

    @Bean(destroyMethod = "close")
    public HikariDataSource dataSource(Environment env) {
        HikariConfig cfg = new HikariConfig();
        cfg.setDriverClassName("org.postgresql.Driver");
        cfg.setJdbcUrl(env.getRequiredProperty("db.url"));
        cfg.setUsername(env.getRequiredProperty("db.user"));
        String password = env.getProperty("db.password", "");
        if (!password.isEmpty()) {
            cfg.setPassword(password);
        }
        cfg.setMaximumPoolSize(env.getProperty("db.pool.size", Integer.class, 4));
        cfg.setConnectionTimeout(5000);
        cfg.setInitializationFailTimeout(-1);
        cfg.setPoolName("musicband");
        HikariDataSource ds = new HikariDataSource(cfg);
        try {
            new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(ds);
        } catch (RuntimeException e) {
            // Сервис должен подняться и без БД: ошибки будут возвращаться как 503/500.
            org.slf4j.LoggerFactory.getLogger(AppConfig.class).error("Schema init failed", e);
        }
        return ds;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        JdbcTemplate t = new JdbcTemplate(dataSource);
        t.setQueryTimeout(10);
        return t;
    }

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
