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
class TorneioTest {
    @Mock RegraDeCaptura regra;
    @Mock RepositorioCapturas repositorio;
    @Mock NotificadorCaptura notificador;

    private Treinador a, b, c, d;

    @BeforeEach
    void setUp() {
        Golpe[] g = { new Golpe.Normal("Tackle", 20) };
        a = new Treinador("A", new Pokemon("CharSal", new TipoFogo(), 50, 40, 150, 90, g), false);
        b = new Treinador("B", new Pokemon("BulbaSal", new TipoPlanta(), 50, 40, 150, 80, g), true);
        c = new Treinador("C", new Pokemon("SquirtSal", new TipoAgua(), 50, 40, 150, 70, g), true);
        d = new Treinador("D", new Pokemon("TotoSal", new TipoAgua(), 50, 40, 150, 60, g), true);
    }

    private Torneio torneio(List<Treinador> participantes) {
        return new Torneio(participantes, regra, repositorio, notificador);
    }

    @Test
    void testExigeQuatroOuOitoParticipantes() {
        assertThrows(IllegalArgumentException.class, () -> torneio(List.of(a, b, c)));
        assertThrows(IllegalArgumentException.class, () -> torneio(null));
    }

    @Test
    void testRegistrarResultadoConfrontoAtualizaVitoriasESituacao() {
        Torneio t = torneio(List.of(a, b, c, d));

        t.registrarResultadoConfronto(a, b, 4);
        t.registrarResultadoConfronto(c, d, 4);
        t.registrarResultadoConfronto(a, c, 2);

        assertEquals(2, t.getVitorias().get(a));
        assertEquals(1, t.getVitorias().get(c));
        assertEquals(0, t.getVitorias().get(b));
        assertEquals("Campeão", t.getSituacao().get(a));
        assertEquals("Vice-campeão", t.getSituacao().get(c));
        assertEquals("Eliminado: Semifinal", t.getSituacao().get(b));
    }

    @Test
    void testRevitalizarRestauraEquipeCompleta() {
        Torneio t = torneio(List.of(a, b, c, d));
        a.getPokemon().dano(100);
        a.getPokemon().setQueimado(true);

        t.revitalizar(a);

        assertEquals(a.getPokemon().getMaxHp(), a.getPokemon().getHp());
        assertFalse(a.getPokemon().isQueimado());
    }

    @Test
    void testNomeDaFase() {
        assertEquals("Final", Torneio.nomeDaFase(2));
        assertEquals("Semifinal", Torneio.nomeDaFase(4));
        assertEquals("Quartas de Final", Torneio.nomeDaFase(8));
    }

    @Test
    void testCapturaComSucessoFalhaERegraDeCpu() throws Exception {
        Torneio t = torneio(List.of(a, b, c, d));

        when(regra.capturaTemSucesso(b.getPokemon())).thenReturn(true);
        assertTrue(t.tentarCaptura(a, b));
        assertEquals(2, a.getEquipe().size());
        verify(repositorio).salvarCaptura("A", "BulbaSal");
        verify(notificador).notificarCaptura("A", "BulbaSal");

        when(regra.capturaTemSucesso(c.getPokemon())).thenReturn(false);
        assertFalse(t.tentarCaptura(a, c));
        assertEquals(2, a.getEquipe().size());

        assertFalse(t.tentarCaptura(b, a));
        verifyNoMoreInteractions(regra, repositorio, notificador);
    }
}
