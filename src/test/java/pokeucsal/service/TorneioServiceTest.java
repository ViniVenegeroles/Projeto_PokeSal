package pokeucsal.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.NotificadorCaptura;
import pokeucsal.model.RegraDeCaptura;
import pokeucsal.model.Terrenos;
import pokeucsal.repository.RepositorioCapturasMemoria;
import pokeucsal.repository.RepositorioResultadosMemoria;
import pokeucsal.repository.RepositorioSessoesMemoria;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TorneioServiceTest {
    private static final Clock DIA = Clock.fixed(Instant.parse("2026-11-13T15:00:00Z"), ZoneOffset.UTC);

    @Mock
    GeradorAleatorio gerador;

    @Mock
    RegraDeCaptura regraDeCaptura;

    @Mock
    NotificadorCaptura notificadorCaptura;

    private RepositorioSessoesMemoria repositorioSessoes;
    private RepositorioCapturasMemoria repositorioCapturas;
    private BatalhaService batalhaService;
    private CapturaService capturaService;
    private TorneioService torneioService;

    @BeforeEach
    void setUp() {
        repositorioSessoes = new RepositorioSessoesMemoria();
        repositorioCapturas = new RepositorioCapturasMemoria();
        ClimaTerrenoService climaService = new ClimaTerrenoService(
                new TerrenoFixoStrategy(Terrenos.NEUTRO), DIA, gerador
        );
        batalhaService = new BatalhaService(
                repositorioSessoes,
                new RepositorioResultadosMemoria(),
                climaService,
                DIA,
                gerador
        );
        capturaService = new CapturaService(regraDeCaptura, repositorioCapturas, notificadorCaptura);
        torneioService = new TorneioService(
                repositorioSessoes,
                batalhaService,
                capturaService,
                regraDeCaptura,
                repositorioCapturas,
                notificadorCaptura,
                gerador
        );
    }

    @Test
    void testTorneioDeQuatroParticipantesComHumanoECaptura() throws Exception {
        when(gerador.sortearPrecisao()).thenReturn(0);
        when(gerador.sortearChance()).thenReturn(0.99);
        when(regraDeCaptura.capturaTemSucesso(any())).thenReturn(true);

        EstadoTorneio criado = torneioService.criarTorneio(List.of(
                new ConfiguracaoTreinador("Ash", 2, false),
                new ConfiguracaoTreinador("Bot 1", 1, true),
                new ConfiguracaoTreinador("Bot 2", 3, true),
                new ConfiguracaoTreinador("Bot 3", 4, true)
        ));

        assertEquals("Semifinal", criado.faseAtual());
        assertEquals(2, criado.totalConfrontosNaFase());
        assertTrue(repositorioSessoes.buscarTorneio(criado.sessaoId()).isPresent());

        // Confronto 1: Ash (CharSal) vs Bot 1 (BulbaSal)
        EstadoTorneio confronto1 = torneioService.iniciarProximoConfronto(criado.sessaoId());
        assertNotNull(confronto1.batalhaAtualId());

        EstadoBatalha estadoBatalha = batalhaService.consultarEstado(confronto1.batalhaAtualId());
        while (!estadoBatalha.finalizada()) {
            estadoBatalha = torneioService.executarTurnoConfronto(
                    criado.sessaoId(), AcaoTurno.golpe(1), null
            );
        }

        EstadoTorneio posConfronto1 = torneioService.consultarEstado(criado.sessaoId());
        assertTrue(posConfronto1.podeTentarCaptura());

        ResultadoCaptura captura = torneioService.tentarCapturaPosConfronto(criado.sessaoId());
        assertTrue(captura.sucesso());
        assertEquals(List.of("BulbaSal"), capturaService.listarCapturasPorTreinador("Ash"));
        verify(notificadorCaptura).notificarCaptura("Ash", "BulbaSal");
        assertThrows(IllegalStateException.class, () -> torneioService.tentarCapturaPosConfronto(criado.sessaoId()));

        // Troca Pokémon titular antes do próximo confronto
        EstadoTorneio aposTroca = torneioService.trocarPokemonAtivoParticipante(criado.sessaoId(), "Ash", 1);
        assertEquals("BulbaSal", aposTroca.participantes().get(0).pokemonAtivo().nome());

        // Volta para CharSal para a final
        torneioService.trocarPokemonAtivoParticipante(criado.sessaoId(), "Ash", 0);

        // Confronto 2: Bot 2 vs Bot 3 (simulação automática)
        torneioService.iniciarProximoConfronto(criado.sessaoId());
        EstadoTorneio posConfronto2 = torneioService.simularConfrontoAtual(criado.sessaoId());
        assertEquals("Final", posConfronto2.faseAtual());
        assertEquals(1, posConfronto2.totalConfrontosNaFase());

        // Final: Ash vs vencedor da semifinal 2
        EstadoTorneio finalIniciada = torneioService.iniciarProximoConfronto(criado.sessaoId());
        EstadoBatalha batalhaFinal = batalhaService.consultarEstado(finalIniciada.batalhaAtualId());
        while (!batalhaFinal.finalizada()) {
            batalhaFinal = torneioService.executarTurnoConfronto(
                    criado.sessaoId(), AcaoTurno.golpe(0), null
            );
            if (batalhaFinal.aguardandoTrocaT1()) {
                batalhaFinal = torneioService.substituirPokemonConfronto(criado.sessaoId(), 1, 1);
            }
        }

        EstadoTorneio encerrado = torneioService.consultarEstado(criado.sessaoId());
        assertTrue(encerrado.finalizado());
        assertNotNull(encerrado.campeao());
    }

    @Test
    void testCriarTorneioComPreenchimentoDeCpusParaOitoParticipantes() {
        when(gerador.sortearChance()).thenReturn(0.5);

        EstadoTorneio torneio8 = torneioService.criarTorneioComPreenchimentoCpu(
                List.of(new ConfiguracaoTreinador("Vinicius", 2, false)),
                8
        );

        assertEquals("Quartas de Final", torneio8.faseAtual());
        assertEquals(8, torneio8.participantes().size());
        assertEquals(4, torneio8.totalConfrontosNaFase());
        assertFalse(torneio8.participantes().get(0).cpu());
        assertTrue(torneio8.participantes().get(7).cpu());

        torneioService.encerrarSessao(torneio8.sessaoId());
        assertTrue(repositorioSessoes.buscarTorneio(torneio8.sessaoId()).isEmpty());
        assertThrows(NoSuchElementException.class, () -> torneioService.consultarEstado(torneio8.sessaoId()));
    }

    @Test
    void testValidacoesDeQuantidadeEFluxoDeTorneio() {
        assertThrows(IllegalArgumentException.class, () -> torneioService.criarTorneio(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> torneioService.criarTorneioComPreenchimentoCpu(List.of(), 6));
    }
}
