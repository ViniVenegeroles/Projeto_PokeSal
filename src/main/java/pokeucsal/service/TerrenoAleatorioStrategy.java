package pokeucsal.service;

import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.Terrenos;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

/**
 * Strategy que sorteia um dos terrenos disponíveis para o horário atual.
 */
public class TerrenoAleatorioStrategy implements EstrategiaTerreno {
    private final GeradorAleatorio gerador;

    public TerrenoAleatorioStrategy(GeradorAleatorio gerador) {
        this.gerador = Objects.requireNonNull(gerador, "GeradorAleatorio não pode ser nulo.");
    }

    @Override
    public String determinarTerreno(Clock relogio) {
        List<String> opcoes = Terrenos.disponiveis(Terrenos.ehDia(relogio));
        int indice = (int) (gerador.sortearChance() * opcoes.size());
        int seguro = Math.max(0, Math.min(indice, opcoes.size() - 1));
        return opcoes.get(seguro);
    }
}
