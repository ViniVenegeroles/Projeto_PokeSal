package pokeucsal.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pokeucsal.dto.BagResumoDto;
import pokeucsal.dto.EventoBatalha;
import pokeucsal.dto.PokemonStatusDto;
import pokeucsal.dto.ResultadoAcaoTurno;
import pokeucsal.model.Bag;
import pokeucsal.model.ResultadoBatalha;
import pokeucsal.model.Terrenos;
import pokeucsal.service.AcaoTurno;
import pokeucsal.service.BatalhaService;
import pokeucsal.service.CapturaService;
import pokeucsal.service.ClimaTerrenoService;
import pokeucsal.service.ConfiguracaoTreinador;
import pokeucsal.service.EstadoBatalha;
import pokeucsal.service.PokemonFactory;
import pokeucsal.service.TorneioService;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BatalhaControllerTest {
    @Mock
    BatalhaService batalhaService;
    @Mock
    TorneioService torneioService;
    @Mock
    CapturaService capturaService;
    @Mock
    ClimaTerrenoService climaTerrenoService;

    private final PokemonFactory pokemonFactory = new PokemonFactory();
    private PokeSalHttpServer server;
    private HttpClient http;

    @BeforeEach
    void setUp() throws IOException {
        server = new PokeSalHttpServer(
                0, batalhaService, torneioService, capturaService, climaTerrenoService, pokemonFactory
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

    private EstadoBatalha estadoExemplo(String id, boolean finalizada) {
        PokemonStatusDto p1 = new PokemonStatusDto("CharSal", "Fogo", 150, 150, 51, 32, 42, "Normal", List.of("Arranhão"));
        PokemonStatusDto p2 = new PokemonStatusDto("BulbaSal", "Planta", 100, 150, 49, 32, 45, "Normal", List.of("Chicote"));
        BagResumoDto bag = new BagResumoDto(1, 1, 1, 1, 0);
        return new EstadoBatalha(
                id,
                Terrenos.NEUTRO,
                "Sem modificadores",
                1,
                finalizada,
                false,
                false,
                new EstadoBatalha.TreinadorEstado("Ash", false, p1, 0, bag, List.of(p1)),
                new EstadoBatalha.TreinadorEstado("Bot", true, p2, 0, bag, List.of(p2)),
                new ResultadoAcaoTurno(true, "Turno 1 concluído.", List.of()),
                finalizada ? new ResultadoBatalha("Ash", "Bot", 3, "CharSal", "BulbaSal") : null,
                List.of(new EventoBatalha("INICIO", "ok"))
        );
    }

    @Test
    void testFluxoCompletoDeBatalhaViaHttp() throws Exception {
        EstadoBatalha inicial = estadoExemplo("bat-1", false);
        when(batalhaService.iniciarBatalha(
                new ConfiguracaoTreinador("Ash", 2, false),
                new ConfiguracaoTreinador("Bot", 1, true)
        )).thenReturn(inicial);
        when(batalhaService.consultarEstado("bat-1")).thenReturn(inicial);
        when(batalhaService.executarTurno(eq("bat-1"), eq(AcaoTurno.item(Bag.ItemTipo.POTION)), isNull()))
                .thenReturn(inicial);
        when(batalhaService.substituirPokemonDesmaiado("bat-1", 1, 0)).thenReturn(inicial);
        when(batalhaService.simularBatalhaCompleta("bat-1")).thenReturn(estadoExemplo("bat-1", true));
        when(batalhaService.listarHistoricoResultados()).thenReturn(
                List.of(new ResultadoBatalha("Ash", "Bot", 3, "CharSal", "BulbaSal"))
        );

        HttpResponse<String> criada = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas"))
                        .POST(HttpRequest.BodyPublishers.ofString("""
                                {
                                  "treinador1": {"nome":"Ash","numeroPokemon":2,"cpu":false},
                                  "treinador2": {"nome":"Bot","numeroPokemon":1,"cpu":true}
                                }
                                """))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(201, criada.statusCode());
        assertTrue(criada.body().contains("\"sessaoId\":\"bat-1\""));

        HttpResponse<String> consultada = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/bat-1")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, consultada.statusCode());

        HttpResponse<String> turnoItem = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/bat-1/turnos"))
                        .POST(HttpRequest.BodyPublishers.ofString("""
                                {"acaoT1":{"tipo":"ITEM","item":"Potion"},"acaoT2":null}
                                """))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, turnoItem.statusCode());

        HttpResponse<String> substituicao = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/bat-1/substituicao"))
                        .POST(HttpRequest.BodyPublishers.ofString("""
                                {"numeroTreinador":1,"indicePokemon":0}
                                """))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, substituicao.statusCode());

        HttpResponse<String> simulada = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/bat-1/simular"))
                        .POST(HttpRequest.BodyPublishers.noBody())
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, simulada.statusCode());
        assertTrue(simulada.body().contains("\"finalizada\":true"));

        HttpResponse<String> historico = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/historico")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, historico.statusCode());
        assertTrue(historico.body().contains("\"vencedor\":\"Ash\""));

        HttpResponse<String> encerrada = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/bat-1")).DELETE().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, encerrada.statusCode());
        verify(batalhaService).encerrarSessao("bat-1");
    }

    @Test
    void testRespostasDeErro400_404_405_500() throws Exception {
        when(batalhaService.consultarEstado("inexistente"))
                .thenThrow(new NoSuchElementException("Sessão de batalha não encontrada."));
        when(batalhaService.simularBatalhaCompleta("boom"))
                .thenThrow(new RuntimeException("falha inesperada"));

        HttpResponse<String> naoEncontrado = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/inexistente")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(404, naoEncontrado.statusCode());
        assertTrue(naoEncontrado.body().contains("\"status\":404"));

        HttpResponse<String> metodoInvalido = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(405, metodoInvalido.statusCode());

        HttpResponse<String> jsonInvalido = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas"))
                        .POST(HttpRequest.BodyPublishers.ofString("{invalido"))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(400, jsonInvalido.statusCode());

        HttpResponse<String> acaoInvalida = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/bat-1/turnos"))
                        .POST(HttpRequest.BodyPublishers.ofString("{\"acaoT1\":{\"tipo\":\"FUGIR\"}}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(400, acaoInvalida.statusCode());

        HttpResponse<String> rotaInvalida = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/bat-1/desconhecida"))
                        .POST(HttpRequest.BodyPublishers.noBody())
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(404, rotaInvalida.statusCode());

        HttpResponse<String> erroInterno = http.send(
                HttpRequest.newBuilder(uri("/api/batalhas/boom/simular"))
                        .POST(HttpRequest.BodyPublishers.noBody())
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(500, erroInterno.statusCode());
        assertTrue(erroInterno.body().contains("\"ErroInterno\""));
    }
}
