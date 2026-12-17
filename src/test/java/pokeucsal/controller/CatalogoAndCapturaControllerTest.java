package pokeucsal.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pokeucsal.dto.PokemonStatusDto;
import pokeucsal.model.Pokemon;
import pokeucsal.model.Terrenos;
import pokeucsal.model.Treinador;
import pokeucsal.service.BatalhaService;
import pokeucsal.service.CapturaService;
import pokeucsal.service.ClimaTerrenoService;
import pokeucsal.service.PokemonFactory;
import pokeucsal.service.ResultadoCaptura;
import pokeucsal.service.TorneioService;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogoAndCapturaControllerTest {
    @Mock
    BatalhaService batalhaService;
    @Mock
    TorneioService torneioService;
    @Mock
    CapturaService capturaService;
    @Mock
    ClimaTerrenoService climaTerrenoService;
    @Mock
    PokemonFactory pokemonFactory;

    @TempDir
    Path tempDir;

    private PokeSalHttpServer server;
    private HttpClient http;

    @BeforeEach
    void setUp() throws IOException {
        Files.writeString(tempDir.resolve("index.html"), "<html><body>PokeUCSAL</body></html>");
        Files.createDirectories(tempDir.resolve("styles"));
        Files.writeString(tempDir.resolve("styles/base.css"), "body { margin: 0; }");
        Files.createDirectories(tempDir.resolve("dist"));
        Files.writeString(tempDir.resolve("dist/main.js"), "console.log('ok');");

        server = new PokeSalHttpServer(
                0, batalhaService, torneioService, capturaService, climaTerrenoService, pokemonFactory, tempDir
        );
        server.start();
        http = HttpClient.newHttpClient();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + server.getPort() + path);
    }

    @Test
    void testListarCatalogoDePokemonsETerrenosECors() throws Exception {
        PokemonStatusDto charSal = new PokemonStatusDto(
                "CharSal", "Fogo", 150, 150, 51, 32, 42, "Normal", List.of("Arranhão")
        );
        when(pokemonFactory.listarCatalogo()).thenReturn(List.of(charSal));
        when(climaTerrenoService.obterTerrenoAtual()).thenReturn(Terrenos.ASFALTO_QUENTE);
        when(climaTerrenoService.ehDia(null)).thenReturn(true);
        when(climaTerrenoService.listarTerrenosDisponiveis(null)).thenReturn(List.of(Terrenos.ASFALTO_QUENTE));
        when(climaTerrenoService.descreverEfeito(Terrenos.ASFALTO_QUENTE)).thenReturn("Fogo +15%");

        HttpResponse<String> preflight = http.send(
                HttpRequest.newBuilder(uri("/api/catalogo/pokemons"))
                        .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(204, preflight.statusCode());
        assertEquals("*", preflight.headers().firstValue("Access-Control-Allow-Origin").orElse(""));

        HttpResponse<String> respPokemons = http.send(
                HttpRequest.newBuilder(uri("/api/catalogo/pokemons")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, respPokemons.statusCode());
        assertTrue(respPokemons.body().contains("\"numero\":1"));
        assertTrue(respPokemons.body().contains("\"CharSal\""));

        HttpResponse<String> respTerrenos = http.send(
                HttpRequest.newBuilder(uri("/api/catalogo/terrenos")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, respTerrenos.statusCode());
        assertTrue(respTerrenos.body().contains("\"terrenoAtual\":\"Asfalto Quente\""));
        assertTrue(respTerrenos.body().contains("\"dia\":true"));

        HttpResponse<String> methodNotAllowed = http.send(
                HttpRequest.newBuilder(uri("/api/catalogo/pokemons"))
                        .POST(HttpRequest.BodyPublishers.ofString("{}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(405, methodNotAllowed.statusCode());

        HttpResponse<String> notFound = http.send(
                HttpRequest.newBuilder(uri("/api/catalogo/desconhecido")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(404, notFound.statusCode());
    }

    @Test
    void testCapturaEndpointsPostEGet() throws Exception {
        PokemonFactory realFactory = new PokemonFactory();
        Treinador ash = realFactory.criarTreinador(new pokeucsal.service.ConfiguracaoTreinador("Ash", 2, false));
        Pokemon bulba = realFactory.criarPokemon(1);

        when(pokemonFactory.criarTreinador(any())).thenReturn(ash);
        when(pokemonFactory.criarPokemon(1)).thenReturn(bulba);
        when(pokemonFactory.criarPokemonPorNome("BulbaSal")).thenReturn(bulba);
        when(capturaService.tentarCaptura(ash, bulba)).thenReturn(
                new ResultadoCaptura(true, "Ash", "BulbaSal", "Capturado!", List.of(ash.getPokemon().toDto()))
        );
        when(capturaService.listarCapturasPorTreinador("Ash")).thenReturn(List.of("BulbaSal"));

        HttpResponse<String> postNumero = http.send(
                HttpRequest.newBuilder(uri("/api/capturas"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("""
                                {"treinador":{"nome":"Ash","numeroPokemon":2,"cpu":false},"numeroPokemonAlvo":1}
                                """))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, postNumero.statusCode());
        assertTrue(postNumero.body().contains("\"sucesso\":true"));

        HttpResponse<String> postNome = http.send(
                HttpRequest.newBuilder(uri("/api/capturas"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("""
                                {"treinador":{"nome":"Ash","numeroPokemon":2},"nomePokemonAlvo":"BulbaSal"}
                                """))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, postNome.statusCode());

        HttpResponse<String> getQuery = http.send(
                HttpRequest.newBuilder(uri("/api/capturas?treinador=Ash")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, getQuery.statusCode());
        assertTrue(getQuery.body().contains("\"BulbaSal\""));

        HttpResponse<String> getPath = http.send(
                HttpRequest.newBuilder(uri("/api/capturas/Ash")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, getPath.statusCode());
        assertTrue(getPath.body().contains("\"treinador\":\"Ash\""));

        HttpResponse<String> badRequest = http.send(
                HttpRequest.newBuilder(uri("/api/capturas")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(400, badRequest.statusCode());
    }

    @Test
    void testArquivosEstaticosSemInterceptarApiESegurancaDeRotas() throws Exception {
        when(pokemonFactory.listarCatalogo()).thenReturn(List.of());

        HttpResponse<String> index = http.send(
                HttpRequest.newBuilder(uri("/")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, index.statusCode());
        assertTrue(index.headers().firstValue("Content-Type").orElse("").contains("text/html"));

        HttpResponse<String> css = http.send(
                HttpRequest.newBuilder(uri("/styles/base.css")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, css.statusCode());
        assertTrue(css.headers().firstValue("Content-Type").orElse("").contains("text/css"));

        HttpResponse<String> js = http.send(
                HttpRequest.newBuilder(uri("/dist/main.js")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, js.statusCode());
        assertTrue(js.headers().firstValue("Content-Type").orElse("").contains("javascript"));

        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/api/catalogo/pokemons")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(404, http.send(HttpRequest.newBuilder(uri("/api/desconhecido")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(404, http.send(HttpRequest.newBuilder(uri("/nao-existe.js")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(404, http.send(HttpRequest.newBuilder(uri("/../pom.xml")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(405, http.send(HttpRequest.newBuilder(uri("/index.html")).POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/index.html")).method("HEAD", HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.discarding()).statusCode());
    }
}
