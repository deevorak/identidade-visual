package br.com.identidadevisual;

import com.google.adk.web.AdkWebServer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

@SpringBootApplication
@ComponentScan(
        basePackages = {"br.com.identidadevisual", "com.google.adk.web"},
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = AdkWebServer.class
        )
)
@ConfigurationPropertiesScan(basePackages = {"br.com.identidadevisual", "com.google.adk.web"})
public class IdentidadeVisualApplication {

    public static void main(String[] args) {
        System.setProperty(
                "org.apache.tomcat.websocket.DEFAULT_BUFFER_SIZE",
                String.valueOf(10 * 1024 * 1024)
        );
        SpringApplication.run(IdentidadeVisualApplication.class, args);
    }
}
