package pokeucsal.model;

import pokeucsal.dto.PokemonStatusDto;

import java.util.Arrays;

public class Pokemon {
    public static final int PRECISAO_MAXIMA = 100;
    public static final int PRECISAO_MINIMA = 30;

    private final String nome;
    private final TipoPoke tipo;
    private final int maxHp;
    private final Golpe[] golpes;

    private final int atkBase;
    private final int defBase;
    private final int spdBase;

    private int atk;
    private int def;
    private int hp;
    private int spd;
    private int precisao = PRECISAO_MAXIMA;
    private boolean queimado = false;
    private boolean envenenado = false;
    private boolean paralisado = false;
    private int turnosEnvenenado = 0;
    private int spdPerdidoParalisia = 0;

    public Pokemon(String nome, TipoPoke tipo, int atk, int def, int hp, int spd, Golpe[] golpes) {
        this.nome = nome;
        this.tipo = tipo;
        this.atk = atk;
        this.def = def;
        this.hp = hp;
        this.maxHp = hp;
        this.spd = spd;
        this.golpes = golpes;
        this.atkBase = atk;
        this.defBase = def;
        this.spdBase = spd;
    }

    public String getNome() { return nome; }
    public TipoPoke getTipo() { return tipo; }
    public int getAtk() { return atk; }
    public void setAtk(int atk) { this.atk = Math.max(0, atk); }
    public int getDef() { return def; }
    public void setDef(int def) { this.def = Math.max(0, def); }
    public int getHp() { return hp; }
    public int getMaxHp() { return maxHp; }
    public int getSpd() { return spd; }
    public void setSpd(int spd) { this.spd = Math.max(0, spd); }
    public int getPrecisao() { return precisao; }
    public Golpe[] getGolpes() { return golpes; }

    public void setQueimado(boolean q) {
        this.queimado = q;
    }

    public boolean isQueimado() { return queimado; }

    public void setEnvenenado(boolean e) {
        this.envenenado = e;
        if (e) {
            turnosEnvenenado = 0;
        }
    }

    public boolean isEnvenenado() { return envenenado; }

    public void setParalisado(boolean p) {
        if (p && !this.paralisado) {
            int novaSpd = (int) (this.spd * 0.75);
            this.spdPerdidoParalisia = this.spd - novaSpd;
            this.spd = novaSpd;
        } else if (!p && this.paralisado) {
            this.spd += this.spdPerdidoParalisia;
            this.spdPerdidoParalisia = 0;
        }
        this.paralisado = p;
    }

    public boolean isParalisado() { return paralisado; }

    public void diminuirPrecisao(int valor) {
        this.precisao = Math.max(PRECISAO_MINIMA, this.precisao - valor);
    }

    public void processarStatusFimDeTurno(RegistroBatalha registro) {
        if (queimado) {
            int d = Math.max(1, maxHp / 16);
            this.hp = Math.max(0, this.hp - d);
            registro.registrarEfeitoStatus(nome, "Dano Queimadura");
        }
        if (envenenado) {
            turnosEnvenenado++;
            int d = Math.max(1, (maxHp / 16) * turnosEnvenenado);
            this.hp = Math.max(0, this.hp - d);
            registro.registrarEfeitoStatus(nome, "Dano Veneno");
        }
    }

    public void dano(int danoBruto) {
        int mitigacao = this.def / 3;
        int danoEfetivo = Math.max(2, danoBruto - mitigacao);
        int danoFinal = Math.min(danoEfetivo, (int) (this.maxHp * 0.85));
        this.hp = Math.max(0, this.hp - danoFinal);
    }

    public void curar(double pct) {
        this.hp = Math.min(this.maxHp, this.hp + (int) (this.maxHp * pct));
    }

    public void curarStatus() {
        setParalisado(false);
        this.queimado = false;
        this.envenenado = false;
        this.turnosEnvenenado = 0;
    }

    public void restaurar() {
        curarStatus();
        this.atk = atkBase;
        this.def = defBase;
        this.spd = spdBase;
        this.precisao = PRECISAO_MAXIMA;
        this.hp = maxHp;
    }

    public PokemonStatusDto toDto() {
        String status = "Normal";
        if (queimado) status = "Queimado";
        else if (envenenado) status = "Envenenado";
        else if (paralisado) status = "Paralisado";

        return new PokemonStatusDto(
                nome,
                tipo.getNomeTipo(),
                hp,
                maxHp,
                atk,
                def,
                spd,
                status,
                Arrays.stream(golpes).map(Golpe::getNome).toList()
        );
    }
}
