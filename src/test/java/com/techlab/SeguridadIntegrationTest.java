package com.techlab;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/**
 * Prueba las reglas de acceso de la API contra una base MySQL real (Testcontainers),
 * con los mismos filtros de seguridad que en producción.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SeguridadIntegrationTest {

    private static final String PRODUCTO = """
            {"nombre": "%s", "precio": 1500, "stock": 3, "categoriaId": 1}
            """;

    @Autowired
    private MockMvc mvc;

    @Test
    void losProductosSeConsultanSinToken() throws Exception {
        mvc.perform(get("/productos")).andExpect(status().isOk());
    }

    @Test
    void crearUnProductoSinTokenDevuelve401() throws Exception {
        mvc.perform(post("/productos").contentType(MediaType.APPLICATION_JSON).content(producto()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.title").value("No autenticado"));
    }

    @Test
    void unClienteNoPuedeCrearProductos() throws Exception {
        String token = registrarCliente();
        mvc.perform(post("/productos").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(producto()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Acceso denegado"));
    }

    @Test
    void elAdminPuedeCrearProductos() throws Exception {
        String token = login("admin@techlab.com", "admin1234");
        mvc.perform(post("/productos").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(producto()))
                .andExpect(status().isCreated());
    }

    @Test
    void unaContrasenaIncorrectaDevuelve401() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"admin@techlab.com\", \"password\": \"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email o contraseña incorrectos"));
    }

    @Test
    void unTokenInvalidoDevuelve401() throws Exception {
        mvc.perform(get("/pedidos").header(HttpHeaders.AUTHORIZATION, "Bearer token.invalido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("El token no es válido."));
    }

    @Test
    void unClientePuedeVerPedidos() throws Exception {
        String token = registrarCliente();
        mvc.perform(get("/pedidos").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void unClienteSoloVeSusPedidos() throws Exception {
        String admin = login("admin@techlab.com", "admin1234");
        String respuestaProducto = mvc.perform(post("/productos").header(HttpHeaders.AUTHORIZATION, "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content(producto()))
                .andReturn().getResponse().getContentAsString();
        Integer productoId = JsonPath.read(respuestaProducto, "$.id");

        String duenio = registrarCliente();
        String respuestaPedido = mvc.perform(post("/pedidos").header(HttpHeaders.AUTHORIZATION, "Bearer " + duenio)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\": [{\"productoId\": " + productoId + ", \"cantidad\": 1}]}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer pedidoId = JsonPath.read(respuestaPedido, "$.id");
        String otro = registrarCliente();

        mvc.perform(get("/pedidos/" + pedidoId).header(HttpHeaders.AUTHORIZATION, "Bearer " + duenio))
                .andExpect(status().isOk());
        mvc.perform(get("/pedidos/" + pedidoId).header(HttpHeaders.AUTHORIZATION, "Bearer " + otro))
                .andExpect(status().isNotFound());
        mvc.perform(get("/pedidos/" + pedidoId).header(HttpHeaders.AUTHORIZATION, "Bearer " + admin))
                .andExpect(status().isOk());
    }

    private String registrarCliente() throws Exception {
        String email = "cliente-" + UUID.randomUUID() + "@techlab.com";
        String respuesta = mvc.perform(post("/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"" + email + "\", \"password\": \"clave1234\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("USER"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private String login(String email, String password) throws Exception {
        String respuesta = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"" + email + "\", \"password\": \"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private static String producto() {
        return PRODUCTO.formatted("Producto de prueba " + UUID.randomUUID());
    }
}
