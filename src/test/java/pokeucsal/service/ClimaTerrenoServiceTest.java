package pokeucsal.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.ServicoTerreno;
import pokeucsal.model.Terrenos;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClimaTerrenoServiceTest {
    private static final Clock DIA = Clock.fixed(Instant.parse("2026-11-13T15:00:00Z"), ZoneOffset.UTC);
    private static final Clock NOITE = Clock.fixed(Instant.parse("2026-11-13T23:00:00Z"), ZoneOffset.UTC);

    @Mock
    ServicoTerreno servicoTerreno;

    @Mock
    GeradorAleatorio gerador;

    @Test
    void testClimaRealStrategyRetornaTerrenoEFazFallbackParaNeutro() {
        when(servicoTerreno.obterTerrenoAtual(DIA)).thenReturn(Terrenos.ASFALTO_QUENTE);
        ClimaTerrenoService service = new ClimaTerrenoService(new TerrenoClimaRealStrategy(servicoTerreno), DIA, gerador);

        assertEquals(Terrenos.ASFALTO_QUENTE, service.obterTerrenoAtual());

        when(servicoTerreno.obterTerrenoAtual(NOITE)).thenThrow(new IllegalStateException("falha"));
        assertEquals(Terrenos.NEUTRO, service.obterTerrenoAtual(NOITE));

        when(servicoTerreno.obterTerrenoAtual(DIA)).thenReturn(" ");
        assertEquals(Terrenos.NEUTRO, service.obterTerrenoAtual(DIA));
    }

    @Test
    void testTerrenoFixoRespeitaRegraDeAsfaltoApenasDeDia() {
        ClimaTerrenoService service = new ClimaTerrenoService(new TerrenoFixoStrategy(Terrenos.ASFALTO_QUENTE), DIA, gerador);

        assertEquals(Terrenos.ASFALTO_QUENTE, service.obterTerrenoAtual(DIA));
        assertEquals(Terrenos.NEUTRO, service.obterTerrenoAtual(NOITE));

        service.definirEstrategia(new TerrenoFixoStrategy(Terrenos.PISO_ESCORREGADIO));
        assertEquals(Terrenos.PISO_ESCORREGADIO, service.obterTerrenoAtual(NOITE));
    }

    @Test
    void testTerrenoAleatorioStrategyESorteioAlternativo() {
        when(gerador.sortearChance()).thenReturn(0.0, 0.99);
        ClimaTerrenoService service = new ClimaTerrenoService(new TerrenoAleatorioStrategy(gerador), DIA, gerador);

        assertEquals(Terrenos.ASFALTO_QUENTE, service.obterTerrenoAtual(DIA));
        assertEquals(Terrenos.CANTEIRO_CENTRAL, service.obterTerrenoAtual(NOITE));

        when(gerador.sortearChance()).thenReturn(0.0);
        String alternativo = service.sortearTerrenoAlternativo(Terrenos.PISO_ESCORREGADIO, NOITE, gerador);
        assertEquals(Terrenos.CANTEIRO_CENTRAL, alternativo);
    }

    @Test
    void testListarTerrenosEDescreverEfeitos() {
        ClimaTerrenoService service = new ClimaTerrenoService(servicoTerreno);

        List<String> dia = service.listarTerrenosDisponiveis(DIA);
        List<String> noite = service.listarTerrenosDisponiveis(NOITE);

        assertTrue(service.ehDia(DIA));
        assertFalse(service.ehDia(NOITE));
        assertEquals(3, dia.size());
        assertEquals(2, noite.size());
        assertTrue(service.descreverEfeito(Terrenos.ASFALTO_QUENTE).contains("Fogo"));
        assertTrue(service.descreverEfeito(Terrenos.PISO_ESCORREGADIO).contains("Água"));
        assertTrue(service.descreverEfeito(Terrenos.CANTEIRO_CENTRAL).contains("Planta"));
        assertTrue(service.descreverEfeito(Terrenos.NEUTRO).contains("neutro"));
    }

    @Test
    void testProtegeContraEstrategiaLancandoExcecao() {
        EstrategiaTerreno falha = relogio -> {
            throw new RuntimeException("erro inesperado");
        };
        ClimaTerrenoService service = new ClimaTerrenoService(falha, DIA, gerador);

        assertEquals(Terrenos.NEUTRO, service.obterTerrenoAtual(null));
        assertSame(falha, service.getEstrategia());
    }
}
