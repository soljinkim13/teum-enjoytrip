package com.teum.spring.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRegistration;
import org.springframework.web.WebApplicationInitializer;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;

/** Starts Spring MVC on Tomcat without Spring Boot. */
public class WebAppInitializer implements WebApplicationInitializer {
    @Override
    public void onStartup(ServletContext servletContext) throws ServletException {
        AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        context.register(SpringConfig.class);
        ServletRegistration.Dynamic servlet = servletContext.addServlet("springDispatcher", new DispatcherServlet(context));
        servlet.setLoadOnStartup(1);
        servlet.setAsyncSupported(false);
        servlet.addMapping("/");
    }
}
