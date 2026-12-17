package pokeucsal.model;

import pokeucsal.dto.BagResumoDto;
import pokeucsal.dto.EventoBatalha;
import pokeucsal.dto.ResultadoAcaoTurno;

import java.util.List;

public class Bag {
    public static final int LIMITE_ITENS_BATALHA = 2;

    public enum ItemTipo {
        POTION,
        SUPER_POTION,
        ANTIDOTO,
        SAL_SHARD
    }

    private int itensUsd = 0;
    private int potion = 1;
    private int superPotion = 1;
    private int antidoto = 1;
    private int salShard = 1;

    public void resetarUsoBatalha() {
        this.itensUsd = 0;
        this.potion = 1;
        this.superPotion = 1;
        this.antidoto = 1;
        this.salShard = 1;
    }

    public int getItensUsados() { return itensUsd; }
    public int getPotion() { return potion; }
    public int getSuperPotion() { return superPotion; }
    public int getAntidoto() { return antidoto; }
    public int getSalShard() { return salShard; }

    public BagResumoDto toDto() {
        return new BagResumoDto(potion, superPotion, antidoto, salShard, 0);
    }

    public ResultadoAcaoTurno usarItem(ItemTipo item, Pokemon aliado, Batalha arena, RegistroBatalha registro, Treinador treinador, GeradorAleatorio gerador) {
        if (itensUsd >= LIMITE_ITENS_BATALHA) {
            return new ResultadoAcaoTurno(false, "Limite máximo de 2 itens atingido nesta batalha.", List.of());
        }

        String msg;
        switch (item) {
            case POTION -> {
                if (potion <= 0) return new ResultadoAcaoTurno(false, "Sem Potion disponível.", List.of());
                potion--;
                aliado.curar(0.15);
                registro.registrarUsoItem(treinador.getNome(), "Potion");
                msg = aliado.getNome() + " usou Potion e curou 15% de HP!";
            }
            case SUPER_POTION -> {
                if (superPotion <= 0) return new ResultadoAcaoTurno(false, "Sem Super Potion disponível.", List.of());
                superPotion--;
                aliado.curar(0.35);
                registro.registrarUsoItem(treinador.getNome(), "Super Potion");
                msg = aliado.getNome() + " usou Super Potion e curou 35% de HP!";
            }
            case ANTIDOTO -> {
                if (antidoto <= 0) return new ResultadoAcaoTurno(false, "Sem Antídoto disponível.", List.of());
                antidoto--;
                aliado.curarStatus();
                registro.registrarUsoItem(treinador.getNome(), "Antídoto");
                msg = aliado.getNome() + " usou Antídoto e limpou os status!";
            }
            case SAL_SHARD -> {
                if (salShard <= 0) return new ResultadoAcaoTurno(false, "Sem Sal Shard disponível.", List.of());
                salShard--;
                arena.mudarTerrenoSalShard(registro, gerador);
                registro.registrarUsoItem(treinador.getNome(), "Sal Shard");
                msg = treinador.getNome() + " usou Sal Shard e mudou o terreno!";
            }
            default -> {
                return new ResultadoAcaoTurno(false, "Item inválido.", List.of());
            }
        }

        itensUsd++;
        return new ResultadoAcaoTurno(true, msg, List.of(new EventoBatalha("ITEM", msg)));
    }
}
