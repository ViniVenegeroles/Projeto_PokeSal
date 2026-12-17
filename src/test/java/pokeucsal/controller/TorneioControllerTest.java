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
import pokeucsal.model.Terrenos;
import pokeucsal.service.AcaoTurno;
import pokeucsal.service.BatalhaService;
import pokeucsal.service.CapturaService;
import pokeucsal.service.ClimaTerrenoService;
import pokeucsal.service.EstadoBatalha;
import pokeucsal.service.EstadoTorneio;
import pokeucsal.service.PokemonFactory;
import pokeucsal.service.ResultadoCaptura;
import pokeucsal.service.TorneioService;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TorneioControllerTest {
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

    private EstadoTorneio estadoTorneio(String id) {
        PokemonStatusDto p1 = new PokemonStatusDto("CharSal", "Fogo", 150, 150, 51, 32, 42, "Normal", List.of("Arranhão"));
        return new EstadoTorneio(
                id,
                "Semifinal",
                0,
                2,
                false,
                null,
                "bat-1",
                false,
                List.of(new EstadoTorneio.ParticipanteEstado("Ash", false, 0, "", p1, List.of(p1))),
                List.of(new EstadoTorneio.ConfrontoResumo(0, "Ash", "Bot 1", false)),
                List.of(new EventoBatalha("TORNEIO", "Criado"))
        );
    }

    @Test
    void testCriarConsultarEOrquestrarTorneioViaHttp() throws Exception {
        EstadoTorneio estado = estadoTorneio("tor-1");
        PokemonStatusDto p1 = estado.participantes().get(0).pokemonAtivo();
        BagResumoDto bag = new BagResumoDto(1, 1, 1, 1, 0);
        EstadoBatalha estadoBatalha = new EstadoBatalha(
                "bat-1", Terrenos.NEUTRO, "Neutro", 1, false, false, false,
                new EstadoBatalha.TreinadorEstado("Ash", false, p1, 0, bag, List.of(p1)),
                new EstadoBatalha.TreinadorEstado("Bot 1", true, p1, 0, bag, List.of(p1)),
                new ResultadoAcaoTurno(true, "ok", List.of()), null, List.of()
        );

        when(torneioService.criarTorneioComPreenchimentoCpu(anyList(), eq(4))).thenReturn(estado);
        when(torneioService.criarTorneio(anyList())).thenReturn(estado);
        when(torneioService.consultarEstado("tor-1")).thenReturn(estado);
        when(torneioService.iniciarProximoConfronto("tor-1")).thenReturn(estado);
        when(torneioService.executarTurnoConfronto(eq("tor-1"), eq(AcaoTurno.golpe(0)), isNull()))
                .thenReturn(estadoBatalha);
        when(torneioService.substituirPokemonConfronto("tor-1", 1, 0)).thenReturn(estadoBatalha);
        when(torneioService.simularConfrontoAtual("tor-1")).thenReturn(estado);
        when(torneioService.tentarCapturaPosConfronto("tor-1"))
                .thenReturn(new ResultadoCaptura(true, "Ash", "BulbaSal", "Capturado!", List.of(p1)));
        when(torneioService.trocarPokemonAtivoParticipante("tor-1", "Ash", 0)).thenReturn(estado);

        HttpResponse<String> criadoCpu = http.send(
                HttpRequest.newBuilder(uri("/api/torneios"))
                        .POST(HttpRequest.BodyPublishers.ofString("""
                                {"participantes":[{"nome":"Ash","numeroPokemon":2,"cpu":false}],"totalParticipantes":4,"preencherComCpu":true}
                                """))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(201, criadoCpu.statusCode());
        assertTrue(criadoCpu.body().contains("\"sessaoId\":\"tor-1\""));

        HttpResponse<String> criadoExplicit = http.send(
                HttpRequest.newBuilder(uri("/api/torneios"))
                        .POST(HttpRequest.BodyPublishers.ofString("""
                                {"participantes":[
                                  {"nome":"A","numeroPokemon":1,"cpu":false},
                                  {"nome":"B","numeroPokemon":2,"cpu":true},
                                  {"nome":"C","numeroPokemon":3,"cpu":true},
                                  {"nome":"D","numeroPokemon":4,"cpu":true}
                                ]}
                                """))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(201, criadoExplicit.statusCode());

        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());

        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1/confrontos/proximo"))
                .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());

        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1/confrontos/atual/turnos"))
                .POST(HttpRequest.BodyPublishers.ofString("{\"acaoT1\":{\"tipo\":\"GOLPE\",\"indiceGolpe\":0}}")).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());

        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1/confrontos/atual/substituicao"))
                .POST(HttpRequest.BodyPublishers.ofString("{\"numeroTreinador\":1,\"indicePokemon\":0}")).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());

        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1/confrontos/atual/simular"))
                .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());

        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1/captura"))
                .POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());

        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1/participantes/troca"))
                .POST(HttpRequest.BodyPublishers.ofString("{\"nomeTreinador\":\"Ash\",\"indiceEquipe\":0}")).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());

        assertEquals(200, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1"))
                .DELETE().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
        verify(torneioService).encerrarSessao("tor-1");
    }

    @Test
    void testErrosDeMetodoERotaNoTorneioControllerEIntegracaoCriarPadrao() throws Exception {
        assertEquals(405, http.send(HttpRequest.newBuilder(uri("/api/torneios")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(405, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1")).POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(405, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1/captura")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(404, http.send(HttpRequest.newBuilder(uri("/api/torneios/tor-1/inexistente")).POST(HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());

        PokeSalHttpServer padrao = PokeSalHttpServer.criarPadrao(0);
        padrao.start();
        try {
            assertTrue(padrao.getPort() > 0);
            HttpResponse<String> catalogo = http.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + padrao.getPort() + "/api/catalogo/pokemons"))
                            .GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(200, catalogo.statusCode());
            assertTrue(catalogo.body().contains("\"BulbaSal\""));
        } finally {
            padrao.stop(0);
        }
    }
}
