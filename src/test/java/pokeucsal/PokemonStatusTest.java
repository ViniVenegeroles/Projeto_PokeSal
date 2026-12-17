package pokeucsal;

import pokeucsal.model.*;
import pokeucsal.repository.*;
import pokeucsal.dto.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Dano, cura e status do Pokésal. Classe sob teste = não se mocka; só o registro é um recorder em memória. */
class PokemonStatusTest {
    private RegistroEmMemoria registro;
    private Pokemon p;

    @BeforeEach
    void setUp() {
registro = new RegistroEmMemoria();
        p = new Pokemon("CharSal", new TipoFogo(), 50, 40, 160, 80, new Golpe[]{});
    }
@Test
    void testQueimaduraTiraUmDezesseisAvosDoHpMaximoPorTurno() {
        p.setQueimado(true);
        p.processarStatusFimDeTurno(registro);
        assertEquals(150, p.getHp());
        assertEquals(1, registro.quantos("status:CharSal:Dano Queimadura"));
    }

    @Test
    void testVenenoCausaDanoProgressivoEReiniciaAoEnvenenarDeNovo() {
        p.setEnvenenado(true);
        p.processarStatusFimDeTurno(registro);   // 10
        p.processarStatusFimDeTurno(registro);   // 20
        assertEquals(130, p.getHp());

        p.setEnvenenado(true);                   // reinicia a contagem
        p.processarStatusFimDeTurno(registro);   // volta a 10
        assertEquals(120, p.getHp());
        assertEquals(3, registro.quantos("status:CharSal:Dano Veneno"));
    }

    @Test
    void testSemStatusNadaAcontece() {
        p.processarStatusFimDeTurno(registro);
        assertEquals(160, p.getHp());
        assertTrue(registro.eventos.isEmpty());
    }

    @Test
    void testDanoDeStatusTemMinimoDeUmEHpNuncaFicaNegativo() {
        Pokemon fraco = new Pokemon("Fraquinho", new TipoAgua(), 10, 10, 10, 10, new Golpe[]{});
        fraco.setQueimado(true);                 // 10 / 16 = 0, mas o mínimo é 1
        for (int i = 0; i < 12; i++) fraco.processarStatusFimDeTurno(registro);
        assertEquals(0, fraco.getHp());
    }

    @Test
    void testDanoMinimoDeDoisEMaximoDe85PorCentoDoHp() {
        p.dano(0);                               // 0 - 13 de mitigação = negativo; vale o mínimo de 2
        assertEquals(158, p.getHp());

        p.dano(10000);                           // limitado a 85% do HP máximo
        assertEquals(158 - (int) (p.getMaxHp() * 0.85), p.getHp());

        p.dano(10000);
        p.dano(10000);
        assertEquals(0, p.getHp());              // HP nunca fica negativo
    }

    @Test
    void testCurarNaoPassaDoHpMaximo() {
        p.dano(10000);
        int antes = p.getHp();
        p.curar(0.5);
        assertEquals(antes + (int) (p.getMaxHp() * 0.5), p.getHp());
        p.curar(1.0);
        assertEquals(160, p.getHp());
    }

    @Test
    void testCurarStatusLimpaTudoEDevolveAVelocidade() {
        p.setQueimado(true);
        p.setEnvenenado(true);
        p.setParalisado(true);
        assertEquals(60, p.getSpd());

        p.curarStatus();

        assertFalse(p.isQueimado());
        assertFalse(p.isEnvenenado());
        assertFalse(p.isParalisado());
        assertEquals(80, p.getSpd());
    }

    @Test
    void testDesligarStatusIndividualmente() {
        p.setQueimado(true); p.setQueimado(false);
        p.setEnvenenado(true); p.setEnvenenado(false);
        p.setParalisado(true); p.setParalisado(false);
        assertFalse(p.isQueimado());
        assertFalse(p.isEnvenenado());
        assertFalse(p.isParalisado());
        assertEquals(80, p.getSpd());
    }

    @Test
    void testAtributosNuncaFicamNegativos() {
        p.setAtk(-5); p.setDef(-1); p.setSpd(-3);
        assertEquals(0, p.getAtk());
        assertEquals(0, p.getDef());
        assertEquals(0, p.getSpd());
    }

    @Test
    void testPrecisaoCaiMasNaoPassaDoMinimo() {
        assertEquals(100, p.getPrecisao());
        p.diminuirPrecisao(10);
        assertEquals(90, p.getPrecisao());
        p.diminuirPrecisao(500);
        assertEquals(Pokemon.PRECISAO_MINIMA, p.getPrecisao());
    }

    @Test
    void testGettersBasicos() {
        assertEquals("Fogo", p.getTipo().getNomeTipo());
        assertEquals(160, p.getMaxHp());
        assertEquals(0, p.getGolpes().length);
    }

    @Test
    void testParalisiaNaoAcumulaERestaurarDesfazTudo() {
        p.setParalisado(true);
        p.setParalisado(true);
        assertEquals(60, p.getSpd());

        p.getTipo().apBf(p); // Fogo: atk +10, def -5
        p.diminuirPrecisao(10);
        p.setQueimado(true);
        p.dano(100);

        p.restaurar();

        assertEquals(50, p.getAtk());
        assertEquals(40, p.getDef());
        assertEquals(80, p.getSpd());
        assertEquals(100, p.getPrecisao());
        assertEquals(160, p.getHp());
        assertFalse(p.isQueimado());
        assertFalse(p.isParalisado());
        assertFalse(p.isEnvenenado());
    }

}
