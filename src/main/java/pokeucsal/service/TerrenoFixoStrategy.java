package pokeucsal.service;

import pokeucsal.model.Terrenos;

import java.time.Clock;

/**
 * Strategy que fixa um terreno específico, respeitando a restrição de horário do Asfalto Quente.
 */
public class TerrenoFixoStrategy implements EstrategiaTerreno {
    private final String terreno;

    public TerrenoFixoStrategy(String terreno) {
        this.terreno = (terreno == null || terreno.isBlank()) ? Terrenos.NEUTRO : terreno;
    }

    @Override
    public String determinarTerreno(Clock relogio) {
        if (Terrenos.ASFALTO_QUENTE.equals(terreno) && !Terrenos.ehDia(relogio)) {
            return Terrenos.NEUTRO;
        }
        return terreno;
    }
}
