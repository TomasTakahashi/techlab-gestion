package com.techlab.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;

/**
 * Documentación de la API con OpenAPI. Swagger UI queda en /swagger-ui.html y la
 * descripción en JSON en /v3/api-docs.
 *
 * <p>El esquema "bearerAuth" agrega el botón Authorize: se pega el token de POST /auth/login
 * y Swagger lo envía en el header Authorization de los endpoints protegidos.
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "TechLab API",
        version = "1.0.0",
        description = "Gestión de productos, categorías y pedidos con control de stock."))
@SecurityScheme(
        name = OpenApiConfig.SEGURIDAD,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token de POST /auth/login (se pega solo el token, sin la palabra Bearer)")
public class OpenApiConfig {

    /** Nombre del esquema de seguridad, para usar en @SecurityRequirement. */
    public static final String SEGURIDAD = "bearerAuth";

    private static final String ESQUEMA_ERROR = "Error";

    private static final Map<String, String> TITULOS = Map.of(
            "400", "Datos inválidos",
            "401", "No autenticado",
            "403", "Acceso denegado",
            "404", "Recurso no encontrado",
            "409", "Conflicto");

    /**
     * Documenta el cuerpo de las respuestas de error (400, 404, 409, ...): siempre tiene el
     * formato Problem Details que arma GlobalExceptionHandler. Cada código muestra un ejemplo
     * con su propio título y con la descripción de la respuesta como detalle.
     */
    @Bean
    public OpenApiCustomizer respuestasDeError() {
        return openApi -> {
            openApi.getComponents().addSchemas(ESQUEMA_ERROR, esquemaError());
            openApi.getPaths().values().forEach(ruta -> ruta.readOperations().forEach(operacion ->
                    operacion.getResponses().forEach((codigo, respuesta) -> {
                        if (codigo.startsWith("4")) {
                            respuesta.setContent(new Content().addMediaType("application/problem+json",
                                    new MediaType()
                                            .schema(new Schema<>().$ref("#/components/schemas/" + ESQUEMA_ERROR))
                                            .example(ejemplo(codigo, respuesta.getDescription()))));
                        }
                    })));
        };
    }

    private static Schema<?> esquemaError() {
        ObjectSchema errores = new ObjectSchema();
        errores.setDescription("Solo en errores de validación: el mensaje de cada campo");
        errores.setAdditionalProperties(new StringSchema());

        ObjectSchema esquema = new ObjectSchema();
        esquema.setDescription("Error con formato Problem Details (RFC 9457)");
        esquema.addProperty("title", new StringSchema().description("Tipo de error"));
        esquema.addProperty("status", new IntegerSchema().description("Código HTTP"));
        esquema.addProperty("detail", new StringSchema().description("Explicación del error"));
        esquema.addProperty("instance", new StringSchema().description("Ruta de la petición"));
        esquema.addProperty("errores", errores);
        return esquema;
    }

    private static Map<String, Object> ejemplo(String codigo, String detalle) {
        Map<String, Object> ejemplo = new LinkedHashMap<>();
        ejemplo.put("title", TITULOS.getOrDefault(codigo, "Error"));
        ejemplo.put("status", Integer.valueOf(codigo));
        if ("400".equals(codigo)) {
            ejemplo.put("detail", "La solicitud tiene campos con errores");
            ejemplo.put("errores", Map.of("nombre", "El nombre es obligatorio"));
        } else {
            ejemplo.put("detail", detalle);
        }
        return ejemplo;
    }
}
