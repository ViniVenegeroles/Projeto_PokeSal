package pokeucsal.service;

import pokeucsal.dto.PokemonStatusDto;
import pokeucsal.model.Bag;
import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.Pokemon;
import pokeucsal.model.Treinador;
import pokeucsal.repository.CatalogoPokemon;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Factory responsável pela criação de Pokémon, treinadores e resolução de itens da mochila.
 */
public class PokemonFactory {

    public Pokemon criarPokemon(int numero) {
        return CatalogoPokemon.criar(numero);
    }

    public Pokemon criarPokemonPorNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome do Pokésal é obrigatório.");
        }
        String alvo = nome.trim();
        for (int i = 1; i <= CatalogoPokemon.TOTAL; i++) {
            Pokemon candidato = CatalogoPokemon.criar(i);
            if (candidato.getNome().equalsIgnoreCase(alvo)) {
                return candidato;
            }
        }
        throw new IllegalArgumentException("Pokésal não encontrado no catálogo: " + nome);
    }

    public List<PokemonStatusDto> listarCatalogo() {
        List<PokemonStatusDto> catalogo = new ArrayList<>(CatalogoPokemon.TOTAL);
        for (int i = 1; i <= CatalogoPokemon.TOTAL; i++) {
            catalogo.add(CatalogoPokemon.criar(i).toDto());
        }
        return List.copyOf(catalogo);
    }

    public Treinador criarTreinador(ConfiguracaoTreinador config) {
        if (config == null) {
            throw new IllegalArgumentException("Configuração do treinador é obrigatória.");
        }
        return new Treinador(config.nome().trim(), criarPokemon(config.numeroPokemon()), config.cpu());
    }

    public Treinador criarTreinadorAleatorio(String nome, boolean cpu, GeradorAleatorio gerador) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome do treinador é obrigatório.");
        }
        if (gerador == null) {
            throw new IllegalArgumentException("GeradorAleatorio é obrigatório.");
        }
        int indice = (int) (gerador.sortearChance() * CatalogoPokemon.TOTAL);
        int numero = Math.max(1, Math.min(indice + 1, CatalogoPokemon.TOTAL));
        return new Treinador(nome.trim(), criarPokemon(numero), cpu);
    }

    public Bag.ItemTipo resolverItem(String codigoOuNome) {
        if (codigoOuNome == null || codigoOuNome.isBlank()) {
            throw new IllegalArgumentException("Nome do item é obrigatório.");
        }
        String normalizado = Normalizer.normalize(codigoOuNome.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replace(' ', '_')
                .replace('-', '_');

        return switch (normalizado) {
            case "POTION", "POCAO" -> Bag.ItemTipo.POTION;
            case "SUPER_POTION", "SUPER_POCAO" -> Bag.ItemTipo.SUPER_POTION;
            case "ANTIDOTO" -> Bag.ItemTipo.ANTIDOTO;
            case "SAL_SHARD" -> Bag.ItemTipo.SAL_SHARD;
            default -> throw new IllegalArgumentException("Item desconhecido: " + codigoOuNome);
        };
    }
}
