package pokeucsal.controller;

import pokeucsal.service.AcaoTurno;
import pokeucsal.service.ConfiguracaoTreinador;
import pokeucsal.service.PokemonFactory;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Converte mapas JSON recebidos nos endpoints para objetos de entrada da camada de serviço.
 */
public final class PayloadMapper {
    private final PokemonFactory pokemonFactory;

    public PayloadMapper(PokemonFactory pokemonFactory) {
        this.pokemonFactory = Objects.requireNonNull(pokemonFactory, "PokemonFactory é obrigatório.");
    }

    public ConfiguracaoTreinador lerConfiguracaoTreinador(Map<String, Object> obj) {
        if (obj == null) {
            throw new IllegalArgumentException("Configuração do treinador é obrigatória.");
        }
        String nome = JsonCodec.exigirString(obj, "nome");
        int numeroPokemon = JsonCodec.exigirInt(obj, "numeroPokemon");
        boolean cpu = JsonCodec.opcionalBoolean(obj, "cpu", false);
        return new ConfiguracaoTreinador(nome, numeroPokemon, cpu);
    }

    public AcaoTurno lerAcaoTurno(Map<String, Object> obj) {
        if (obj == null) {
            return null;
        }
        String tipoStr = JsonCodec.exigirString(obj, "tipo").trim().toUpperCase(Locale.ROOT);
        return switch (tipoStr) {
            case "GOLPE" -> AcaoTurno.golpe(JsonCodec.exigirInt(obj, "indiceGolpe"));
            case "ITEM" -> {
                String nomeItem = JsonCodec.exigirString(obj, "item");
                yield AcaoTurno.item(pokemonFactory.resolverItem(nomeItem));
            }
            case "TROCAR_POKEMON" -> AcaoTurno.trocarPokemon(JsonCodec.exigirInt(obj, "indicePokemon"));
            default -> throw new IllegalArgumentException("Tipo de ação inválido: " + tipoStr);
        };
    }
}
