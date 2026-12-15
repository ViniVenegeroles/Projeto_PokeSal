package pokeucsal.service;

import pokeucsal.model.Batalha;
import pokeucsal.model.Golpe;
import pokeucsal.model.Pokemon;
import pokeucsal.model.Treinador;

import java.util.List;

/**
 * Strategy para treinador controlado pela máquina (CPU).
 */
public class DecisaoCpuStrategy implements DecisaoTurnoStrategy {

    @Override
    public AcaoTurno decidirAcao(Treinador treinador, Treinador oponente, Batalha batalha, AcaoTurno acaoInformada) {
        Pokemon ativo = treinador.getPokemon();
        if (ativo.getHp() <= 0) {
            List<Pokemon> equipe = treinador.getEquipe();
            for (int i = 0; i < equipe.size(); i++) {
                if (equipe.get(i).getHp() > 0) {
                    return AcaoTurno.trocarPokemon(i);
                }
            }
        }

        Golpe escolhido = batalha.escolherGolpeAleatorio(ativo);
        Golpe[] golpes = ativo.getGolpes();
        for (int i = 0; i < golpes.length; i++) {
            if (golpes[i] == escolhido) {
                return AcaoTurno.golpe(i);
            }
        }
        return AcaoTurno.golpe(0);
    }
}
