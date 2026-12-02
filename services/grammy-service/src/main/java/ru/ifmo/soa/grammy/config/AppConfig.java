package ru.ifmo.soa.grammy.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.web.client.RestClient;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import javax.sql.DataSource;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;

/**
 * Настройки: classpath:grammy.properties, переопределяются файлом из -Dsoa.config.
 * MusicBand Service вызывается только по HTTPS; его самоподписанный сертификат
 * берётся из отдельного truststore (musicband.truststore).
 */
@Configuration
@ComponentScan({"ru.ifmo.soa.grammy.client", "ru.ifmo.soa.grammy.repo"})
@PropertySource("classpath:grammy.properties")
@PropertySource(value = "file:${soa.config:grammy.properties}", ignoreResourceNotFound = true)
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
        cfg.setPoolName("grammy");
        HikariDataSource ds = new HikariDataSource(cfg);
        try {
            new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(ds);
        } catch (RuntimeException e) {
            LoggerFactory.getLogger(AppConfig.class).error("Schema init failed", e);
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
    public RestClient musicBandRestClient(Environment env) throws Exception {
        HttpClient.Builder http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(env.getProperty("musicband.connect-timeout-ms", Long.class, 3000L)))
                .followRedirects(HttpClient.Redirect.NEVER);
        String trustStore = env.getProperty("musicband.truststore", "");
        if (!trustStore.isEmpty()) {
            http.sslContext(sslContext(trustStore, env.getProperty("musicband.truststore.password", "changeit")));
        }
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http.build());
        factory.setReadTimeout(Duration.ofMillis(env.getProperty("musicband.read-timeout-ms", Long.class, 5000L)));
        String baseUrl = env.getRequiredProperty("musicband.url");
        if (!baseUrl.startsWith("https://")) {
            throw new IllegalStateException("musicband.url должен использовать https: " + baseUrl);
        }
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    private static SSLContext sslContext(String path, String password) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(Path.of(path))) {
            ks.load(in, password.toCharArray());
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ks);
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(null, tmf.getTrustManagers(), null);
        return ctx;
    }
}
