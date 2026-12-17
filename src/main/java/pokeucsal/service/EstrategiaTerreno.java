package pokeucsal.service;

import java.time.Clock;

/**
 * Strategy para determinação do terreno da arena.
 */
public interface EstrategiaTerreno {
    String determinarTerreno(Clock relogio);
}
