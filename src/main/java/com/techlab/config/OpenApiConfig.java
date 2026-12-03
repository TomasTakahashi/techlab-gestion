package com.techlab.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;

/**
 * Documentación de la API con OpenAPI. Swagger UI queda en /swagger-ui.html y la
 * descripción en JSON en /v3/api-docs.
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "TechLab API",
        version = "1.0.0",
        description = "Gestión de productos, categorías y pedidos con control de stock."))
public class OpenApiConfig {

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
        Map<String, Schema> propiedades = new LinkedHashMap<>();
        propiedades.put("title", new StringSchema().description("Tipo de error"));
        propiedades.put("status", new IntegerSchema().description("Código HTTP"));
        propiedades.put("detail", new StringSchema().description("Explicación del error"));
        propiedades.put("instance", new StringSchema().description("Ruta de la petición"));
        propiedades.put("errores", new ObjectSchema()
                .description("Solo en errores de validación: el mensaje de cada campo")
                .additionalProperties(new StringSchema()));
        return new ObjectSchema()
                .description("Error con formato Problem Details (RFC 9457)")
                .properties(propiedades);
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
