package br.com.identidadevisual.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.adk.JsonBaseModel;
import com.google.adk.agents.LlmAgent;
import com.google.adk.memory.BaseMemoryService;
import com.google.adk.memory.InMemoryMemoryService;
import com.google.adk.web.AgentLoader;
import com.google.adk.web.AgentStaticLoader;
import com.google.adk.web.config.BackendUrl;
import com.google.adk.web.config.DevUiAssets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.AbstractJacksonHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.lang.reflect.Type;
import java.time.InstantSource;
import java.util.List;

/**
 * Configuracao da Google ADK Web Dev UI (/dev-ui/) integrada a aplicacao Spring Boot.
 */
@Configuration
public class AdkWebUiConfig implements WebMvcConfigurer {

    @Value("${adk.web.ui.dir:#{null}}")
    private String webUiDir;

    @Value("${adk.web.backend-url:}")
    private String backendUrlProperty;

    @Value("${app.dev-ui.enabled:true}")
    private boolean devUiEnabled;

    @Bean
    public BackendUrl backendUrl() {
        return BackendUrl.from(backendUrlProperty);
    }

    @Bean
    public InstantSource instantSource() {
        return InstantSource.system();
    }

    @Bean
    public BaseMemoryService baseMemoryService() {
        return new InMemoryMemoryService();
    }

    @Bean
    public AgentLoader agentLoader(LlmAgent identidadeVisualAgent) {
        return new AgentStaticLoader(identidadeVisualAgent);
    }

    @Bean
    @Primary
    public ObjectMapper adkObjectMapper() {
        return JsonBaseModel.getMapper();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        MappingJackson2HttpMessageConverter adkJacksonConverter =
                new MappingJackson2HttpMessageConverter(JsonBaseModel.getMapper()) {
                    @Override
                    public boolean canWrite(Class<?> clazz, MediaType mediaType) {
                        if (clazz != null && ProblemDetail.class.isAssignableFrom(clazz)) {
                            return false;
                        }
                        return super.canWrite(clazz, mediaType);
                    }

                    @Override
                    public boolean canWrite(Type type, Class<?> clazz, MediaType mediaType) {
                        if (clazz != null && ProblemDetail.class.isAssignableFrom(clazz)) {
                            return false;
                        }
                        return super.canWrite(type, clazz, mediaType);
                    }
                };

        int insertIndex = -1;
        for (int i = 0; i < converters.size(); i++) {
            if (converters.get(i) instanceof AbstractJacksonHttpMessageConverter<?>) {
                insertIndex = i;
                break;
            }
        }
        if (insertIndex >= 0) {
            converters.add(insertIndex, adkJacksonConverter);
        } else {
            converters.add(adkJacksonConverter);
        }
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!devUiEnabled) {
            return;
        }
        String location = DevUiAssets.assetRoot(webUiDir);
        registry.addResourceHandler("/dev-ui/**")
                .addResourceLocations(location)
                .setCachePeriod(0)
                .resourceChain(true);
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        if (!devUiEnabled) {
            return;
        }
        String prefix = BackendUrl.from(backendUrlProperty).pathPrefix();
        boolean contextRelative = prefix.isEmpty();

        registry.addRedirectViewController("/", prefix + "/dev-ui/")
                .setKeepQueryParams(true)
                .setContextRelative(contextRelative);
        registry.addRedirectViewController("/dev-ui", prefix + "/dev-ui/")
                .setKeepQueryParams(true)
                .setContextRelative(contextRelative);
        registry.addViewController("/dev-ui/")
                .setViewName("forward:/dev-ui/index.html");
    }
}
