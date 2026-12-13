package pokeucsal;

import pokeucsal.model.*;
import pokeucsal.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CapturaTorneioTest {
    @Mock RegraDeCaptura regra;
    @Mock RepositorioCapturas repositorio;
    @Mock NotificadorCaptura notificador;

    private Treinador humano, cpu, c, d;

    @BeforeEach
    void setUp() {
        Golpe[] g = { new Golpe.Normal("Tackle", 20) };
        humano = new Treinador("Ash", new Pokemon("CharSal", new TipoFogo(), 50, 40, 150, 90, g), false);
        cpu = new Treinador("Gary", new Pokemon("BulbaSal", new TipoPlanta(), 50, 40, 150, 80, g), true);
        c = new Treinador("C", new Pokemon("SquirtSal", new TipoAgua(), 50, 40, 150, 70, g), true);
        d = new Treinador("D", new Pokemon("TotoSal", new TipoAgua(), 50, 40, 150, 60, g), true);
    }

    @Test
    void testCapturaComSucessoAdicionaAoTimeENotifica() throws Exception {
        Torneio t = new Torneio(List.of(humano, cpu, c, d), regra, repositorio, notificador);
        when(regra.capturaTemSucesso(cpu.getPokemon())).thenReturn(true);

        boolean capturou = t.tentarCaptura(humano, cpu);

        assertTrue(capturou);
        assertEquals(2, humano.getEquipe().size());
        verify(repositorio).salvarCaptura("Ash", "BulbaSal");
        verify(notificador).notificarCaptura("Ash", "BulbaSal");
    }

    @Test
    void testCapturaFalhaNaoAdicionaAoTime() throws Exception {
        Torneio t = new Torneio(List.of(humano, cpu, c, d), regra, repositorio, notificador);
        when(regra.capturaTemSucesso(cpu.getPokemon())).thenReturn(false);

        boolean capturou = t.tentarCaptura(humano, cpu);

        assertFalse(capturou);
        assertEquals(1, humano.getEquipe().size());
        verifyNoInteractions(repositorio, notificador);
    }

    @Test
    void testCpuNaoCapturaPokemon() {
        Torneio t = new Torneio(List.of(humano, cpu, c, d), regra, repositorio, notificador);

        boolean capturou = t.tentarCaptura(cpu, humano);

        assertFalse(capturou);
        verifyNoInteractions(regra, repositorio, notificador);
    }
}
