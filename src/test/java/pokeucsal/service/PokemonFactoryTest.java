package pokeucsal.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pokeucsal.dto.PokemonStatusDto;
import pokeucsal.model.Bag;
import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.Pokemon;
import pokeucsal.model.Treinador;
import pokeucsal.repository.CatalogoPokemon;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PokemonFactoryTest {

    @Mock
    GeradorAleatorio gerador;

    private final PokemonFactory factory = new PokemonFactory();

    @Test
    void testCriarPorNumeroENomeEListarCatalogo() {
        Pokemon porNumero = factory.criarPokemon(2);
        Pokemon porNome = factory.criarPokemonPorNome("charsal");

        assertEquals("CharSal", porNumero.getNome());
        assertEquals("CharSal", porNome.getNome());
        assertNotSame(porNumero, porNome);

        List<PokemonStatusDto> catalogo = factory.listarCatalogo();
        assertEquals(CatalogoPokemon.TOTAL, catalogo.size());
        assertThrows(IllegalArgumentException.class, () -> factory.criarPokemonPorNome("Inexistente"));
        assertThrows(IllegalArgumentException.class, () -> factory.criarPokemonPorNome(" "));
    }

    @Test
    void testCriarTreinadoresHumanoECpuAleatorio() {
        Treinador humano = factory.criarTreinador(new ConfiguracaoTreinador("Ash", 1, false));
        assertEquals("Ash", humano.getNome());
        assertFalse(humano.isCpu());
        assertEquals("BulbaSal", humano.getPokemon().getNome());

        when(gerador.sortearChance()).thenReturn(0.99);
        Treinador bot = factory.criarTreinadorAleatorio("Bot", true, gerador);
        assertTrue(bot.isCpu());
        assertEquals("TotoSal", bot.getPokemon().getNome());

        assertThrows(IllegalArgumentException.class, () -> factory.criarTreinador(null));
        assertThrows(IllegalArgumentException.class, () -> new ConfiguracaoTreinador(" ", 1, false));
        assertThrows(IllegalArgumentException.class, () -> factory.criarTreinadorAleatorio("", true, gerador));
    }

    @Test
    void testResolverItemAceitaVariacoesDeTexto() {
        assertEquals(Bag.ItemTipo.POTION, factory.resolverItem("potion"));
        assertEquals(Bag.ItemTipo.POTION, factory.resolverItem("Poção"));
        assertEquals(Bag.ItemTipo.SUPER_POTION, factory.resolverItem("Super Potion"));
        assertEquals(Bag.ItemTipo.ANTIDOTO, factory.resolverItem("Antídoto"));
        assertEquals(Bag.ItemTipo.SAL_SHARD, factory.resolverItem("sal-shard"));

        assertThrows(IllegalArgumentException.class, () -> factory.resolverItem(null));
        assertThrows(IllegalArgumentException.class, () -> factory.resolverItem("Elixir"));
    }
}
