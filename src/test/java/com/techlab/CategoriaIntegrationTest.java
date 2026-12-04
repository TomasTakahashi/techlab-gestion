package com.techlab;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

/**
 * Prueba el CRUD de categorías contra una base MySQL real (Testcontainers):
 * respuestas correctas, reglas de negocio y permisos de cada rol.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CategoriaIntegrationTest {

    @Autowired
    private MockMvc mvc;

    private String tokenAdmin;

    @BeforeEach
    void iniciarSesionComoAdmin() throws Exception {
        tokenAdmin = token(post("/auth/login"), "{\"email\": \"admin@techlab.com\", \"password\": \"admin1234\"}");
    }

    @Test
    void elAdminPuedeCrearConsultarRenombrarYEliminarUnaCategoria() throws Exception {
        String nombre = nombreUnico();
        // Los espacios de los extremos se descartan.
        MockHttpServletResponse respuesta = mvc
                .perform(comoAdmin(post("/categorias")).content(categoria("  " + nombre + "  ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value(nombre))
                .andReturn().getResponse();
        Integer id = JsonPath.read(respuesta.getContentAsString(), "$.id");
        assertThat(respuesta.getHeader(HttpHeaders.LOCATION)).endsWith("/categorias/" + id);

        mvc.perform(get("/categorias/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value(nombre));
        mvc.perform(get("/categorias"))
                .andExpect(jsonPath("$[*].nombre", hasItem(nombre)));

        String nombreNuevo = nombreUnico();
        mvc.perform(comoAdmin(put("/categorias/" + id)).content(categoria(nombreNuevo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value(nombreNuevo));

        mvc.perform(comoAdmin(delete("/categorias/" + id)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/categorias/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Categoría con ID " + id + " no encontrada"));
    }

    @Test
    void unNombreRepetidoDevuelve409SinDistinguirMayusculasNiAcentos() throws Exception {
        // "Audio" la carga la migración V2.
        mvc.perform(comoAdmin(post("/categorias")).content(categoria("ÁUDIO")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La categoría 'ÁUDIO' ya existe"));

        Integer id = crearCategoria(nombreUnico());
        mvc.perform(comoAdmin(put("/categorias/" + id)).content(categoria("audio")))
                .andExpect(status().isConflict());
    }

    @Test
    void unNombreVacioDevuelve400() throws Exception {
        mvc.perform(comoAdmin(post("/categorias")).content(categoria("   ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").value("El nombre es obligatorio"));
    }

    @Test
    void unaCategoriaConProductosNoSeElimina() throws Exception {
        String nombre = nombreUnico();
        Integer id = crearCategoria(nombre);
        mvc.perform(comoAdmin(post("/productos")).content("""
                {"nombre": "Producto de %s", "precio": 1000, "stock": 1, "categoriaId": %d}
                """.formatted(nombre, id)))
                .andExpect(status().isCreated());

        mvc.perform(comoAdmin(delete("/categorias/" + id)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("La categoría '" + nombre + "' no se puede eliminar porque tiene 1 producto"));
    }

    @Test
    void soloElAdminPuedeModificarCategorias() throws Exception {
        mvc.perform(post("/categorias").contentType(MediaType.APPLICATION_JSON).content(categoria(nombreUnico())))
                .andExpect(status().isUnauthorized());

        String tokenCliente = token(post("/auth/registro"),
                "{\"email\": \"cliente-" + UUID.randomUUID() + "@techlab.com\", \"password\": \"clave1234\"}");
        Integer id = crearCategoria(nombreUnico());
        mvc.perform(conToken(post("/categorias"), tokenCliente).content(categoria(nombreUnico())))
                .andExpect(status().isForbidden());
        mvc.perform(conToken(put("/categorias/" + id), tokenCliente).content(categoria(nombreUnico())))
                .andExpect(status().isForbidden());
        mvc.perform(conToken(delete("/categorias/" + id), tokenCliente))
                .andExpect(status().isForbidden());
    }

    private Integer crearCategoria(String nombre) throws Exception {
        String respuesta = mvc.perform(comoAdmin(post("/categorias")).content(categoria(nombre)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.id");
    }

    private String token(MockHttpServletRequestBuilder peticion, String cuerpo) throws Exception {
        String respuesta = mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder peticion) {
        return conToken(peticion, tokenAdmin);
    }

    private static MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder peticion, String token) {
        return peticion.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON);
    }

    private static String categoria(String nombre) {
        return "{\"nombre\": \"" + nombre + "\"}";
    }

    /** Nombre corto y distinto en cada ejecución (la columna admite 50 caracteres). */
    private static String nombreUnico() {
        return "Categoría " + UUID.randomUUID().toString().substring(0, 8);
    }
}
