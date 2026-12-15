package pokeucsal.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pokeucsal.model.Bag;
import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.Pokemon;
import pokeucsal.model.Terrenos;
import pokeucsal.model.Treinador;
import pokeucsal.repository.RepositorioResultadosMemoria;
import pokeucsal.repository.RepositorioSessoesMemoria;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BatalhaServiceTest {
    private static final Clock DIA = Clock.fixed(Instant.parse("2026-11-13T15:00:00Z"), ZoneOffset.UTC);

    @Mock
    GeradorAleatorio gerador;

    private RepositorioSessoesMemoria repositorioSessoes;
    private RepositorioResultadosMemoria repositorioResultados;
    private ClimaTerrenoService climaTerrenoService;
    private BatalhaService batalhaService;
    private PokemonFactory pokemonFactory;

    @BeforeEach
    void setUp() {
        repositorioSessoes = new RepositorioSessoesMemoria();
        repositorioResultados = new RepositorioResultadosMemoria();
        climaTerrenoService = new ClimaTerrenoService(new TerrenoFixoStrategy(Terrenos.NEUTRO), DIA, gerador);
        pokemonFactory = new PokemonFactory();
        batalhaService = new BatalhaService(
                repositorioSessoes,
                repositorioResultados,
                climaTerrenoService,
                DIA,
                gerador
        );
    }

    @Test
    void testBatalhaPvpExecutaTurnosESalvaResultadoAoFinal() {
        when(gerador.sortearPrecisao()).thenReturn(0);
        when(gerador.sortearChance()).thenReturn(0.99);

        EstadoBatalha inicio = batalhaService.iniciarBatalha(
                new ConfiguracaoTreinador("Jogador 1", 2, false),
                new ConfiguracaoTreinador("Jogador 2", 1, false)
        );
        assertNotNull(inicio.sessaoId());
        assertEquals(Terrenos.NEUTRO, inicio.terrenoAtual());
        assertTrue(repositorioSessoes.buscarBatalha(inicio.sessaoId()).isPresent());

        EstadoBatalha estado = inicio;
        while (!estado.finalizada()) {
            // CharSal usa Lança-Chamas (índice 1) contra BulbaSal (Planta -> 2x)
            estado = batalhaService.executarTurno(
                    inicio.sessaoId(),
                    AcaoTurno.golpe(1),
                    AcaoTurno.golpe(0)
            );
        }

        assertTrue(estado.finalizada());
        assertNotNull(estado.resultadoFinal());
        assertEquals("Jogador 1", estado.resultadoFinal().getVencedor());
        assertEquals(1, batalhaService.listarHistoricoResultados().size());
        assertThrows(IllegalStateException.class,
                () -> batalhaService.executarTurno(inicio.sessaoId(), AcaoTurno.golpe(0), AcaoTurno.golpe(0)));
    }

    @Test
    void testBatalhaContraCpuEExecucaoDeItensComValidacao() {
        when(gerador.sortearPrecisao()).thenReturn(0);
        when(gerador.sortearChance()).thenReturn(0.3); // 0.3 * 4 = índice 1 (Elemental, causa dano)

        EstadoBatalha inicio = batalhaService.iniciarBatalha(
                new ConfiguracaoTreinador("Humano", 2, false), // CharSal (Fogo)
                new ConfiguracaoTreinador("Bot", 1, true)      // BulbaSal (Planta, 0.5x contra Fogo)
        );

        // Turno 1: ambos atacam (CPU escolhe automaticamente com acaoT2 = null)
        EstadoBatalha aposTurno1 = batalhaService.executarTurno(inicio.sessaoId(), AcaoTurno.golpe(0), null);
        assertEquals(1, aposTurno1.turnoAtual());
        assertTrue(aposTurno1.treinador1().pokemonAtivo().hp() < 150);

        // Turno 2: humano usa Potion e depois tenta repetir Potion (deve falhar sem gastar turno)
        EstadoBatalha aposPotion = batalhaService.executarTurno(
                inicio.sessaoId(),
                AcaoTurno.item(Bag.ItemTipo.POTION),
                null
        );
        assertEquals(2, aposPotion.turnoAtual());
        assertTrue(aposPotion.ultimoResultadoAcao().sucesso());
        assertEquals(0, aposPotion.treinador1().bag().pocoes());

        EstadoBatalha potionRepetida = batalhaService.executarTurno(
                inicio.sessaoId(),
                AcaoTurno.item(Bag.ItemTipo.POTION),
                null
        );
        assertFalse(potionRepetida.ultimoResultadoAcao().sucesso());
        assertEquals(2, potionRepetida.turnoAtual());

        // Turno 3: humano usa Sal Shard para mudar terreno (excede limite no turno 4)
        EstadoBatalha aposSalShard = batalhaService.executarTurno(
                inicio.sessaoId(),
                AcaoTurno.item(Bag.ItemTipo.SAL_SHARD),
                null
        );
        assertEquals(3, aposSalShard.turnoAtual());
        assertNotEquals(Terrenos.NEUTRO, aposSalShard.terrenoAtual());

        EstadoBatalha limiteItens = batalhaService.executarTurno(
                inicio.sessaoId(),
                AcaoTurno.item(Bag.ItemTipo.SUPER_POTION),
                null
        );
        assertFalse(limiteItens.ultimoResultadoAcao().sucesso());
        assertEquals(3, limiteItens.turnoAtual());
    }

    @Test
    void testValidacoesDeAcaoESubstituicao() {
        Treinador t1 = pokemonFactory.criarTreinador(new ConfiguracaoTreinador("Ash", 1, false));
        Treinador t2 = pokemonFactory.criarTreinador(new ConfiguracaoTreinador("Bot", 2, true));
        EstadoBatalha inicio = batalhaService.iniciarBatalha(t1, t2);

        assertThrows(IllegalArgumentException.class,
                () -> batalhaService.executarTurno(inicio.sessaoId(), null, null));
        assertThrows(IllegalArgumentException.class,
                () -> batalhaService.executarTurno(inicio.sessaoId(), AcaoTurno.golpe(99), null));
        assertThrows(IllegalStateException.class,
                () -> batalhaService.substituirPokemonDesmaiado(inicio.sessaoId(), 1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> batalhaService.substituirPokemonDesmaiado(inicio.sessaoId(), 3, 0));

        EstadoBatalha trocaInvalida = batalhaService.executarTurno(
                inicio.sessaoId(), AcaoTurno.trocarPokemon(0), null
        );
        assertFalse(trocaInvalida.ultimoResultadoAcao().sucesso());
    }

    @Test
    void testTrocaTaticaESubstituicaoAposDesmaioComEquipeMultipla() {
        when(gerador.sortearPrecisao()).thenReturn(0);
        when(gerador.sortearChance()).thenReturn(0.99);

        Treinador t1 = pokemonFactory.criarTreinador(new ConfiguracaoTreinador("Ash", 1, false));
        Pokemon reserva = pokemonFactory.criarPokemon(3); // SquirtSal
        t1.capturar(reserva);
        Treinador t2 = pokemonFactory.criarTreinador(new ConfiguracaoTreinador("Bot", 2, true));

        EstadoBatalha inicio = batalhaService.iniciarBatalha(t1, t2);

        // Troca tática para SquirtSal (índice 1)
        EstadoBatalha aposTroca = batalhaService.executarTurno(inicio.sessaoId(), AcaoTurno.trocarPokemon(1), null);
        assertEquals("SquirtSal", aposTroca.treinador1().pokemonAtivo().nome());

        // Derruba SquirtSal manualmente para testar substituição pós-desmaio para BulbaSal (índice 0)
        reserva.dano(1000);
        reserva.dano(1000);
        assertEquals(0, reserva.getHp());

        EstadoBatalha aposSubstituicao = batalhaService.substituirPokemonDesmaiado(inicio.sessaoId(), 1, 0);
        assertEquals("BulbaSal", aposSubstituicao.treinador1().pokemonAtivo().nome());
        assertFalse(aposSubstituicao.aguardandoTrocaT1());
    }

    @Test
    void testSimulacaoCpuVsCpuEEncerramentoSessao() {
        when(gerador.sortearPrecisao()).thenReturn(0);
        when(gerador.sortearChance()).thenReturn(0.3); // 0.3 * 4 = índice 1 (Elemental, causa dano)

        EstadoBatalha inicio = batalhaService.iniciarBatalha(
                new ConfiguracaoTreinador("Bot 1", 2, true),
                new ConfiguracaoTreinador("Bot 2", 1, true)
        );

        EstadoBatalha finalSimulado = batalhaService.simularBatalhaCompleta(inicio.sessaoId());
        assertTrue(finalSimulado.finalizada());
        assertNotNull(finalSimulado.resultadoFinal());
        assertEquals("Bot 1", finalSimulado.resultadoFinal().getVencedor());

        batalhaService.encerrarSessao(inicio.sessaoId());
        assertTrue(repositorioSessoes.buscarBatalha(inicio.sessaoId()).isEmpty());
        assertThrows(NoSuchElementException.class, () -> batalhaService.consultarEstado(inicio.sessaoId()));
    }
}
