package pokeucsal;

import pokeucsal.model.*;
import pokeucsal.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class BagTest {
    private static final Clock DIA = Clock.fixed(Instant.parse("2026-11-13T15:00:00Z"), ZoneOffset.UTC);

    private RegistroEmMemoria registro;
    private GeradorFixo gerador;
    private Bag bag;
    private Pokemon aliado;
    private Treinador treinador;
    private Batalha arena;

    @BeforeEach
    void setUp() {
        registro = new RegistroEmMemoria();
        gerador = new GeradorFixo(0, 0.0);
        bag = new Bag();
        aliado = new Pokemon("CharSal", new TipoFogo(), 50, 40, 200, 80, new Golpe[]{});
        treinador = new Treinador("Jogador", aliado);
        arena = new Batalha(c -> Terrenos.NEUTRO, DIA, r -> { }, registro, gerador);
    }

    private boolean usar(Bag.ItemTipo item) {
        return bag.usarItem(item, aliado, arena, registro, treinador, gerador).sucesso();
    }

    @Test
    void testPotionCuraQuinzePorCentoDoHpMaximo() {
        aliado.dano(150);
        int antes = aliado.getHp();

        assertTrue(usar(Bag.ItemTipo.POTION));

        assertEquals(antes + (int) (aliado.getMaxHp() * 0.15), aliado.getHp());
        assertEquals(1, registro.quantos("item:Jogador:Potion"));
    }

    @Test
    void testSuperPotionCuraTrintaECincoPorCentoDoHpMaximo() {
        aliado.dano(150);
        int antes = aliado.getHp();

        assertTrue(usar(Bag.ItemTipo.SUPER_POTION));

        assertEquals(antes + (int) (aliado.getMaxHp() * 0.35), aliado.getHp());
        assertEquals(1, registro.quantos("item:Jogador:Super Potion"));
    }

    @Test
    void testAntidotoLimpaTodosOsStatusEDevolveVelocidade() {
        int spdOriginal = aliado.getSpd();
        aliado.setQueimado(true);
        aliado.setEnvenenado(true);
        aliado.setParalisado(true);

        assertTrue(usar(Bag.ItemTipo.ANTIDOTO));

        assertFalse(aliado.isQueimado());
        assertFalse(aliado.isEnvenenado());
        assertFalse(aliado.isParalisado());
        assertEquals(spdOriginal, aliado.getSpd());
    }

    @Test
    void testSalShardMudaTerrenoERegistraUso() {
        assertTrue(usar(Bag.ItemTipo.SAL_SHARD));

        assertNotEquals(Terrenos.NEUTRO, arena.getClimaAtual());
        assertEquals(1, registro.quantos("item:Jogador:Sal Shard"));
    }

    @Test
    void testLimiteDeDoisItensPorBatalha() {
        assertTrue(usar(Bag.ItemTipo.POTION));
        assertTrue(usar(Bag.ItemTipo.SUPER_POTION));
        assertFalse(usar(Bag.ItemTipo.ANTIDOTO));
        assertEquals(2, bag.getItensUsados());
    }

    @Test
    void testNaoPermiteRepetirMesmoItem() {
        assertTrue(usar(Bag.ItemTipo.POTION));
        assertFalse(usar(Bag.ItemTipo.POTION));
    }

    @Test
    void testResetarUsoBatalhaRestauraEstoqueELimite() {
        assertTrue(usar(Bag.ItemTipo.POTION));
        assertTrue(usar(Bag.ItemTipo.SUPER_POTION));
        bag.resetarUsoBatalha();

        assertEquals(0, bag.getItensUsados());
        assertEquals(1, bag.getPotion());
        assertEquals(1, bag.getSuperPotion());
        assertTrue(usar(Bag.ItemTipo.POTION));
    }
}
