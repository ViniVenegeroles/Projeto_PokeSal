package pokeucsal.service;

import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.GeradorAleatorioPadrao;
import pokeucsal.model.ServicoTerreno;
import pokeucsal.model.Terrenos;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Serviço de clima e terreno da arena, utilizando {@link EstrategiaTerreno}
 * e implementando {@link ServicoTerreno} para integração direta com {@link pokeucsal.model.Batalha}.
 */
public class ClimaTerrenoService implements ServicoTerreno {
    private EstrategiaTerreno estrategia;
    private final Clock clockPadrao;
    private final GeradorAleatorio geradorPadrao;

    public ClimaTerrenoService(ServicoTerreno servicoTerreno) {
        this(new TerrenoClimaRealStrategy(servicoTerreno), Clock.systemDefaultZone(), new GeradorAleatorioPadrao());
    }

    public ClimaTerrenoService(EstrategiaTerreno estrategia) {
        this(estrategia, Clock.systemDefaultZone(), new GeradorAleatorioPadrao());
    }

    public ClimaTerrenoService(EstrategiaTerreno estrategia, Clock clockPadrao, GeradorAleatorio geradorPadrao) {
        this.estrategia = Objects.requireNonNull(estrategia, "EstrategiaTerreno não pode ser nula.");
        this.clockPadrao = Objects.requireNonNull(clockPadrao, "Clock não pode ser nulo.");
        this.geradorPadrao = Objects.requireNonNull(geradorPadrao, "GeradorAleatorio não pode ser nulo.");
    }

    public String obterTerrenoAtual() {
        return obterTerrenoAtual(clockPadrao);
    }

    @Override
    public String obterTerrenoAtual(Clock relogio) {
        Clock ck = relogio == null ? clockPadrao : relogio;
        try {
            String terreno = estrategia.determinarTerreno(ck);
            return (terreno == null || terreno.isBlank()) ? Terrenos.NEUTRO : terreno;
        } catch (RuntimeException e) {
            return Terrenos.NEUTRO;
        }
    }

    public void definirEstrategia(EstrategiaTerreno novaEstrategia) {
        this.estrategia = Objects.requireNonNull(novaEstrategia, "EstrategiaTerreno não pode ser nula.");
    }

    public EstrategiaTerreno getEstrategia() {
        return estrategia;
    }

    public boolean ehDia(Clock relogio) {
        return Terrenos.ehDia(relogio == null ? clockPadrao : relogio);
    }

    public List<String> listarTerrenosDisponiveis(Clock relogio) {
        return List.copyOf(Terrenos.disponiveis(ehDia(relogio)));
    }

    public String sortearTerrenoAlternativo(String terrenoAtual, Clock relogio, GeradorAleatorio gerador) {
        GeradorAleatorio ger = gerador == null ? geradorPadrao : gerador;
        List<String> opcoes = new ArrayList<>(listarTerrenosDisponiveis(relogio));
        opcoes.remove(terrenoAtual);
        if (opcoes.isEmpty()) {
            return Terrenos.NEUTRO;
        }
        int indice = (int) (ger.sortearChance() * opcoes.size());
        int seguro = Math.max(0, Math.min(indice, opcoes.size() - 1));
        return opcoes.get(seguro);
    }

    public String descreverEfeito(String terreno) {
        if (Terrenos.ASFALTO_QUENTE.equals(terreno)) {
            return "Golpes elementais de Fogo causam +15% de dano (disponível apenas durante o dia).";
        }
        if (Terrenos.PISO_ESCORREGADIO.equals(terreno)) {
            return "Golpes elementais de Água causam +10% de dano.";
        }
        if (Terrenos.CANTEIRO_CENTRAL.equals(terreno)) {
            return "Pokémon do tipo Planta recuperam 5% do HP máximo ao fim de cada turno.";
        }
        return "Terreno neutro, sem modificadores climáticos.";
    }
}
