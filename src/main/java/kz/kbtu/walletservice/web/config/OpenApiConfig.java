package kz.kbtu.walletservice.web.config;

import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.OpenAPI;
import kz.kbtu.walletservice.app.config.ApiInfoProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI walletOpenApi(ApiInfoProperties props) {
        return new OpenAPI()
                .info(new Info()
                        .title(props.title())
                        .version(props.version())
                        .description(props.description()));
    }
}
