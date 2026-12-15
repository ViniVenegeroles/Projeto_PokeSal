package pokeucsal.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pokeucsal.model.NotificadorCaptura;
import pokeucsal.model.Pokemon;
import pokeucsal.model.RegraDeCaptura;
import pokeucsal.model.Torneio;
import pokeucsal.model.Treinador;
import pokeucsal.repository.RepositorioCapturas;
import pokeucsal.repository.RepositorioCapturasMemoria;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CapturaServiceTest {
    @Mock
    RegraDeCaptura regraDeCaptura;

    @Mock
    RepositorioCapturas repositorioCapturas;

    @Mock
    NotificadorCaptura notificadorCaptura;

    private final PokemonFactory factory = new PokemonFactory();
    private Treinador humano;
    private Treinador cpu;

    @BeforeEach
    void setUp() {
        humano = factory.criarTreinador(new ConfiguracaoTreinador("Ash", 2, false));
        cpu = factory.criarTreinador(new ConfiguracaoTreinador("Gary", 1, true));
    }

    @Test
    void testTentarCapturaComSucessoAdicionaRestauraSalvaENotifica() throws Exception {
        CapturaService service = new CapturaService(regraDeCaptura, repositorioCapturas, notificadorCaptura);
        Pokemon alvo = cpu.getPokemon();
        alvo.dano(100);
        when(regraDeCaptura.capturaTemSucesso(alvo)).thenReturn(true);

        ResultadoCaptura resultado = service.tentarCaptura(humano, alvo);

        assertTrue(resultado.sucesso());
        assertEquals(2, humano.getEquipe().size());
        assertEquals(alvo.getMaxHp(), alvo.getHp());
        verify(repositorioCapturas).salvarCaptura("Ash", "BulbaSal");
        verify(notificadorCaptura).notificarCaptura("Ash", "BulbaSal");
    }

    @Test
    void testTentarCapturaFalhaQuandoRegraRetornaFalso() {
        CapturaService service = new CapturaService(regraDeCaptura, repositorioCapturas, notificadorCaptura);
        when(regraDeCaptura.capturaTemSucesso(cpu.getPokemon())).thenReturn(false);

        ResultadoCaptura resultado = service.tentarCaptura(humano, cpu.getPokemon());

        assertFalse(resultado.sucesso());
        assertEquals(1, humano.getEquipe().size());
        verifyNoInteractions(repositorioCapturas, notificadorCaptura);
    }

    @Test
    void testCpuNaoRealizaCapturaEPokemonRepetidoEhBloqueado() {
        CapturaService service = new CapturaService(regraDeCaptura, repositorioCapturas);

        ResultadoCaptura cpuTentativa = service.tentarCaptura(cpu, humano.getPokemon());
        ResultadoCaptura repetido = service.tentarCaptura(humano, humano.getPokemon());

        assertFalse(cpuTentativa.sucesso());
        assertFalse(repetido.sucesso());
        verifyNoInteractions(regraDeCaptura);
    }

    @Test
    void testFalhaEmPersistenciaENotificacaoNaoQuebraCaptura() throws Exception {
        CapturaService service = new CapturaService(regraDeCaptura, repositorioCapturas, notificadorCaptura);
        when(regraDeCaptura.capturaTemSucesso(cpu.getPokemon())).thenReturn(true);
        doThrow(new Exception("erro repo")).when(repositorioCapturas).salvarCaptura(anyString(), anyString());
        doThrow(new Exception("erro notif")).when(notificadorCaptura).notificarCaptura(anyString(), anyString());

        ResultadoCaptura resultado = service.tentarCaptura(humano, cpu.getPokemon());

        assertTrue(resultado.sucesso());
        assertEquals(2, humano.getEquipe().size());
    }

    @Test
    void testListarCapturasComRepositorioEmMemoriaETorneio() {
        RepositorioCapturasMemoria memoria = new RepositorioCapturasMemoria();
        CapturaService service = new CapturaService(regraDeCaptura, memoria, notificadorCaptura);
        Treinador c = factory.criarTreinador(new ConfiguracaoTreinador("C", 3, true));
        Treinador d = factory.criarTreinador(new ConfiguracaoTreinador("D", 4, true));
        Torneio torneio = new Torneio(List.of(humano, cpu, c, d), regraDeCaptura, memoria, notificadorCaptura);

        when(regraDeCaptura.capturaTemSucesso(cpu.getPokemon())).thenReturn(true);
        ResultadoCaptura res = service.tentarCapturaNoTorneio(torneio, humano, cpu);

        assertTrue(res.sucesso());
        assertEquals(List.of("BulbaSal"), service.listarCapturasPorTreinador("Ash"));
        assertTrue(service.listarCapturasPorTreinador(" ").isEmpty());
    }
}
