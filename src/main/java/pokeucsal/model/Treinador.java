package pokeucsal.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Treinador {
    private final String nome;
    private Pokemon pokemon;
    private final List<Pokemon> equipe = new ArrayList<>();
    private final Bag bag;
    private final boolean cpu;

    public Treinador(String nome, Pokemon pokemon) {
        this(nome, pokemon, false);
    }

    public Treinador(String nome, Pokemon pokemon, boolean cpu) {
        this.nome = nome;
        this.pokemon = pokemon;
        this.equipe.add(pokemon);
        this.cpu = cpu;
        this.bag = new Bag();
    }

    public String getNome() { return nome; }
    public Pokemon getPokemon() { return pokemon; }
    public Bag getBag() { return bag; }
    public boolean isCpu() { return cpu; }

    public List<Pokemon> getEquipe() { return Collections.unmodifiableList(equipe); }

    public boolean capturar(Pokemon capturado) {
        if (capturado == null || equipe.contains(capturado)) return false;
        capturado.restaurar();
        equipe.add(capturado);
        return true;
    }

    public void trocarPokemon(Pokemon novo) {
        if (!equipe.contains(novo)) {
            throw new IllegalArgumentException(nome + " não possui " + (novo == null ? "null" : novo.getNome()) + " no time.");
        }
        this.pokemon = novo;
    }
}
