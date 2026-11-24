package com.teum.spring.config;

import com.teum.repository.PreferenceRepository;
import com.teum.repository.ResetTokenRepository;
import com.teum.repository.TripRepository;
import com.teum.repository.UserRepository;
import com.teum.repository.PlaceRepository;
import com.teum.service.*;
import javax.sql.DataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.servlet.config.annotation.DefaultServletHandlerConfigurer;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

@Configuration
@EnableWebMvc
@EnableTransactionManagement
@MapperScan("com.teum.mapper")
@ComponentScan(basePackages={"com.teum.spring.controller","com.teum.spring.service","com.teum.repository.mybatis"})
public class SpringConfig implements WebMvcConfigurer {
    @Override
    public void configureDefaultServletHandling(DefaultServletHandlerConfigurer configurer) {
        configurer.enable(); // serve the existing JS/CSS/images via Tomcat's default servlet
    }

    @Bean
    public InternalResourceViewResolver viewResolver() {
        InternalResourceViewResolver resolver = new InternalResourceViewResolver();
        resolver.setPrefix("/WEB-INF/views/");
        resolver.setSuffix(".jsp");
        return resolver;
    }

    @Bean
    public DataSource dataSource() {
        String url = System.getenv("TEUM_DB_URL");
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("TEUM_DB_URL is required in Spring/MyBatis mode");
        }
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
        ds.setUrl(url);
        ds.setUsername(System.getenv().getOrDefault("TEUM_DB_USER", ""));
        ds.setPassword(System.getenv().getOrDefault("TEUM_DB_PASSWORD", ""));
        return ds;
    }

    @Bean
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/*.xml"));
        return factory.getObject();
    }

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    // Existing Java services stay free of framework dependencies; Spring owns their instances.
    @Bean public UserService userService(UserRepository users) { return new UserService(users); }
    @Bean public TripService tripService(TripRepository trips) { return new TripService(trips); }
    @Bean public PreferenceService preferenceService(PreferenceRepository preferences) { return new PreferenceService(preferences); }
    @Bean public PlaceService placeService(PlaceRepository places) { return new PlaceService(places); }
    @Bean public PasswordResetService.Sender resetSender() { return new ResendResetSender(); }
    @Bean public PasswordResetService passwordResetService(UserRepository users, ResetTokenRepository tokens,
                                                           PasswordResetService.Sender sender) {
        return new PasswordResetService(users, tokens, sender);
    }
}
