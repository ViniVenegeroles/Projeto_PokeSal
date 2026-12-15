package pokeucsal.service;

import pokeucsal.model.ServicoTerreno;
import pokeucsal.model.Terrenos;

import java.time.Clock;
import java.util.Objects;

/**
 * Strategy que delega a determinação do terreno a um {@link ServicoTerreno} (ex.: clima real de Salvador),
 * garantindo fallback seguro para {@link Terrenos#NEUTRO} caso o serviço externo falhe.
 */
public class TerrenoClimaRealStrategy implements EstrategiaTerreno {
    private final ServicoTerreno servicoTerreno;

    public TerrenoClimaRealStrategy(ServicoTerreno servicoTerreno) {
        this.servicoTerreno = Objects.requireNonNull(servicoTerreno, "ServicoTerreno não pode ser nulo.");
    }

    @Override
    public String determinarTerreno(Clock relogio) {
        try {
            String terreno = servicoTerreno.obterTerrenoAtual(relogio);
            return (terreno == null || terreno.isBlank()) ? Terrenos.NEUTRO : terreno;
        } catch (RuntimeException e) {
            return Terrenos.NEUTRO;
        }
    }
}
