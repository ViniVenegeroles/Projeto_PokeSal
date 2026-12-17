package pokeucsal;

import pokeucsal.model.*;
import pokeucsal.repository.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TerrenoTest {
    private static final Clock DIA = Clock.fixed(Instant.parse("2026-11-10T15:00:00Z"), ZoneOffset.UTC);
    private static final Clock NOITE = Clock.fixed(Instant.parse("2026-11-10T23:00:00Z"), ZoneOffset.UTC);

    @Mock GeradorAleatorio gerador;
    @Mock ServicoTerreno servicoTerreno;
    @Mock RepositorioResultados repositorio;
    @Mock RegistroBatalha registro;

    private static Clock as(String horaUtc) {
        return Clock.fixed(Instant.parse("2026-11-13T" + horaUtc + "Z"), ZoneOffset.UTC);
    }

    @Test
    void testFronteirasDoDiaEDisponibilidadeDeAsfaltoQuente() {
        assertFalse(Terrenos.ehDia(as("05:59:00")));
        assertTrue(Terrenos.ehDia(as("06:00:00")));
        assertTrue(Terrenos.ehDia(as("17:59:00")));
        assertFalse(Terrenos.ehDia(as("18:00:00")));
        assertFalse(Terrenos.ehDia(as("00:00:00")));

        List<String> dia = Terrenos.disponiveis(true);
        assertEquals(3, dia.size());
        assertTrue(dia.contains(Terrenos.ASFALTO_QUENTE));

        List<String> noite = Terrenos.disponiveis(false);
        assertEquals(2, noite.size());
        assertFalse(noite.contains(Terrenos.ASFALTO_QUENTE));
        assertTrue(noite.contains(Terrenos.PISO_ESCORREGADIO));
        assertTrue(noite.contains(Terrenos.CANTEIRO_CENTRAL));
    }

    @Test
    void testBatalhaUsaTerrenoDoServicoEProtegeContraNull() {
        when(servicoTerreno.obterTerrenoAtual(DIA)).thenReturn(Terrenos.ASFALTO_QUENTE);
        Batalha comTerreno = new Batalha(servicoTerreno, DIA, repositorio, registro, gerador);
        assertEquals(Terrenos.ASFALTO_QUENTE, comTerreno.getClimaAtual());

        // Serviço devolvendo null (ou falhando) não pode causar NullPointerException depois.
        when(servicoTerreno.obterTerrenoAtual(NOITE)).thenReturn(null);
        Batalha semTerreno = new Batalha(servicoTerreno, NOITE, repositorio, registro, gerador);
        assertEquals(Terrenos.NEUTRO, semTerreno.getClimaAtual());
    }

    @Test
    void testSalShardMudaOTerrenoENuncaCriaAsfaltoDeNoite() {
        when(servicoTerreno.obterTerrenoAtual(NOITE)).thenReturn(Terrenos.PISO_ESCORREGADIO);
        when(gerador.sortearChance()).thenReturn(0.0);
        Batalha noite = new Batalha(servicoTerreno, NOITE, repositorio, registro, gerador);

        noite.mudarTerrenoSalShard(registro, gerador);

        // Tinha que MUDAR (era Piso) e, de noite, não pode virar Asfalto Quente.
        assertEquals(Terrenos.CANTEIRO_CENTRAL, noite.getClimaAtual());
        verify(registro).registrarEfeitoTerreno("Campo", "Sal Shard ativou: " + Terrenos.CANTEIRO_CENTRAL);
    }
}
