package app.languageexchange.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;


@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Language Exchange API")
                        .version("1.0")
                        .description("REST API for language exchange platform.")
                        .contact(new Contact()
                                .name("Language Exchange Team")
                                .email("support@languageexchange.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .components(new Components()
                        .addSchemas("ErrorResponse", createErrorResponseSchema())
                        .addExamples("Error400", createBadRequestExample())
                        .addExamples("Error401", createUnauthorizedExample())
                        .addExamples("Error404", createNotFoundExample())
                        .addExamples("Error409", createConflictExample())
                        .addExamples("Error500", createServerErrorExample()));
    }

    private Schema<?> createErrorResponseSchema() {
        Schema<Object> schema = new Schema<>();
        schema.setType("object");
        schema.addProperty("error", new Schema<>().type("string").description("Error message"));
        schema.addProperty("message", new Schema<>().type("string").description("Detailed error message (development only)"));
        schema.addProperty("type", new Schema<>().type("string").description("Error type (development only)"));
        return schema;
    }

    private Example createBadRequestExample() {
        Example example = new Example();
        example.setValue(Map.of("error", "email Email is required"));
        return example;
    }

    private Example createUnauthorizedExample() {
        Example example = new Example();
        example.setValue(Map.of("error", "Unauthorized"));
        return example;
    }

    private Example createNotFoundExample() {
        Example example = new Example();
        example.setValue(Map.of("error", "User not found"));
        return example;
    }


    private Example createConflictExample() {
        Example example = new Example();
        example.setValue(Map.of("error", "Email already in use"));
        return example;
    }


    private Example createServerErrorExample() {
        Example example = new Example();
        example.setValue(Map.of("error", "Internal server error"));
        return example;
    }
}
