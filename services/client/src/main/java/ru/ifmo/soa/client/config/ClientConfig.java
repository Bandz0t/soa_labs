package ru.ifmo.soa.client.config;

import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templatemode.TemplateMode;

/**
 * Настройки: classpath:client.properties, переопределяются файлом из -Dsoa.client.config
 * (на Helios: ~/soa-lab2/conf/client.properties с адресами сервисов и truststore).
 */
@Configuration
@EnableWebMvc
@ComponentScan({"ru.ifmo.soa.client.service", "ru.ifmo.soa.client.web"})
@PropertySource("classpath:client.properties")
@PropertySource(value = "file:${soa.client.config:client.properties}", ignoreResourceNotFound = true)
public class ClientConfig implements WebMvcConfigurer {

    @Bean
    public SpringResourceTemplateResolver templateResolver(ApplicationContext ctx) {
        SpringResourceTemplateResolver r = new SpringResourceTemplateResolver();
        r.setApplicationContext(ctx);
        r.setPrefix("classpath:/templates/");
        r.setSuffix(".html");
        r.setTemplateMode(TemplateMode.HTML);
        r.setCharacterEncoding("UTF-8");
        r.setCacheable(true);
        return r;
    }

    @Bean
    public SpringTemplateEngine templateEngine(SpringResourceTemplateResolver resolver) {
        SpringTemplateEngine e = new SpringTemplateEngine();
        e.setTemplateResolver(resolver);
        e.setEnableSpringELCompiler(true);
        return e;
    }

    @Bean
    public ThymeleafViewResolver viewResolver(SpringTemplateEngine engine) {
        ThymeleafViewResolver v = new ThymeleafViewResolver();
        v.setTemplateEngine(engine);
        v.setCharacterEncoding("UTF-8");
        v.setContentType("text/html; charset=UTF-8");
        return v;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**").addResourceLocations("/static/");
    }
}
