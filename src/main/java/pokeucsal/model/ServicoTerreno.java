package pokeucsal.model;
import java.time.Clock;
public interface ServicoTerreno {
    String obterTerrenoAtual(Clock relogio);
}
