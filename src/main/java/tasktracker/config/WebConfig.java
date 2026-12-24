package tasktracker.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    /** Адреса страниц React: сервер отдаёт для них index.html. */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        for (String path : new String[]{"/", "/epics", "/epics/{id}", "/history", "/settings", "/reset"}) {
            registry.addViewController(path).setViewName("forward:/index.html");
        }
    }

    /** В именах файлов сборки есть хеш, поэтому их можно кешировать надолго. */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }
}
