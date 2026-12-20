package br.com.companyhoteis.servicehoteis;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HotelMySqlIntegrationTest {
    @Container
    static final MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void fixtures() {
        jdbc.sql("DELETE FROM endereco").update();
        jdbc.sql("DELETE FROM hotel").update();
        jdbc.sql("""
                INSERT INTO hotel (id, nome, email, telefone) VALUES
                (7, 'Sol', 'sol@example.org', '123'), (8, 'Lua', 'lua@example.org', '456')
                """).update();
    }

    private String request(String path, JsonNode payload, int status) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        if (payload != null) {
            builder.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload.toString()));
        }
        var result = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(result.statusCode()).as("%s %s", path, result.body()).isEqualTo(status);
        return result.body();
    }

    private JsonNode get(String path) throws Exception {
        return json.readTree(request("/hotel" + path, null, 200));
    }

    private ObjectNode address(long hotelId) {
        return json.createObjectNode().put("idHotel", hotelId).put("logradouro", "Praça São João")
                .put("numero", 15).put("complemento", "A").put("estado", "Bahia")
                .put("uf", "BA").put("cep", "01234567");
    }

    private ObjectNode createAddress(long hotelId) throws Exception {
        ObjectNode input = address(hotelId);
        assertThat(request("/hotel/endereco", input, 201)).isEmpty();
        long id = jdbc.sql("SELECT id FROM endereco WHERE id_hotel = ?")
                .param(hotelId).query(Long.class).single();
        return input.put("id", id);
    }

    @Test
    void createsAndReadsHotelWithOriginalResponseShape() throws Exception {
        ObjectNode input = json.createObjectNode().put("nome", "Mar").put("email", "mar@example.org")
                .put("telefone", "00123");
        assertThat(request("/hotel", input, 200)).isEmpty();
        JsonNode list = get("/listar").get("hoteis");
        assertThat(list.size()).isEqualTo(3);
        long id = list.get(2).get("id").asLong();
        assertThat(get("/" + id)).isEqualTo(json.readTree(input.put("id", id).toString()));
    }

    @Test
    void bothListFormatsFilterByHotelAndKeepAddressIdsDistinct() throws Exception {
        assertThat(get("/7/enderecos")).isEqualTo(json.readTree("{\"enderecos\":[]}"));
        ObjectNode first = createAddress(7);
        createAddress(8);
        JsonNode expected = json.readTree("[" + first + "]");
        assertThat(get("/7/enderecos").get("enderecos")).isEqualTo(expected);
        assertThat(get("/7/listar-enderecos")).isEqualTo(expected);
        assertThat(get("/" + first.get("id").asLong() + "/get-endereco")).isEqualTo(expected.get(0));
    }

    @Test
    void acceptsLegacyEditWithoutHotelAndKeepsOwner() throws Exception {
        ObjectNode input = createAddress(7);
        input.remove("idHotel");
        input.put("numero", 42);
        assertThat(request("/hotel/editar-endereco", input, 201)).isEmpty();
        JsonNode saved = get("/7/enderecos").get("enderecos").get(0);
        assertThat(saved.get("numero").asInt()).isEqualTo(42);
        assertThat(saved.get("idHotel").asLong()).isEqualTo(7);
    }

    @Test
    void rejectsWrongOwnerAndAllowsRepeatedValidUpdates() throws Exception {
        ObjectNode input = createAddress(7).put("idHotel", 8).put("numero", 99);
        request("/hotel/editar-endereco", input, 404);
        assertThat(get("/7/enderecos").get("enderecos").get(0).get("numero").asInt()).isEqualTo(15);
        input.put("idHotel", 7);
        assertThat(request("/hotel/editar-endereco", input, 201)).isEmpty();
        assertThat(request("/hotel/editar-endereco", input, 201)).isEmpty();
        assertThat(get("/7/enderecos").get("enderecos").get(0).get("numero").asInt()).isEqualTo(99);
    }

    @Test
    void validatesRequestsAndHandlesMissingRows() throws Exception {
        request("/hotel", json.createObjectNode(), 400);
        request("/hotel/endereco", address(999), 404);
        request("/hotel/endereco", address(7).putNull("idHotel"), 400);
        request("/hotel/editar-endereco", address(7), 400);
        request("/hotel/editar-endereco", address(7).put("id", 999), 404);
        request("/hotel/999", null, 404);
        request("/hotel/999/get-endereco", null, 404);
        assertThat(get("/7/listar-enderecos").size()).isZero();
    }

    @Test
    void exposesDatabaseReadinessAndMetrics() throws Exception {
        assertThat(request("/actuator/health/readiness", null, 200)).contains("UP");
        assertThat(request("/actuator/prometheus", null, 200)).contains("hikaricp", "http_server_requests");
    }
}
