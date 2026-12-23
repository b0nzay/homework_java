package ru.mediaportal.config;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.mediaportal.common.ApiError;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI mediaPortalApi() {
        return new OpenAPI().info(new Info()
                .title("Media Portal API")
                .version("1.0.0")
                .description("CRUD статей, видео и подкастов. Рейтинг просмотров за текущий час UTC."));
    }

    @Bean
    OpenApiCustomizer errorResponses() {
        return api -> {
            ModelConverters.getInstance().read(ApiError.class).forEach(api.getComponents()::addSchemas);
            api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
                ApiResponses responses = operation.getResponses();
                boolean byId = path.endsWith("/{id}");
                boolean write = method == PathItem.HttpMethod.POST
                        || method == PathItem.HttpMethod.PUT || method == PathItem.HttpMethod.DELETE;

                if (byId || method == PathItem.HttpMethod.POST) {
                    addError(responses, "400", "Некорректные входные данные");
                }
                if (byId) {
                    addError(responses, "404", "Материал не найден");
                }
                if (write) {
                    addError(responses, "409", "Нарушение ограничений целостности");
                }
                if (byId || path.equals("/api/popular")) {
                    addError(responses, "503", "Redis временно недоступен");
                }
                addError(responses, "500", "Внутренняя ошибка сервера");
            }));
        };
    }

    private void addError(ApiResponses responses, String code, String description) {
        responses.addApiResponse(code, new ApiResponse().description(description)
                .content(new Content().addMediaType("application/json", new MediaType()
                        .schema(new Schema<>().$ref("#/components/schemas/ApiError")))));
    }
}
