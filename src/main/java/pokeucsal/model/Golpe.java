package pokeucsal.model;

public abstract class Golpe {
    public static final double CHANCE_CRITICO = 0.0625;
    public static final double MULTIPLICADOR_CRITICO = 1.5;
    public static final double CHANCE_STATUS = 0.125;

    protected final String nome;
    protected final int poderBase;

    protected Golpe(String nome, int poderBase) {
        this.nome = nome;
        this.poderBase = poderBase;
    }

    public String getNome() { return nome; }

    protected boolean errou(Pokemon atacante, GeradorAleatorio gerador) {
        return gerador.sortearPrecisao() >= atacante.getPrecisao();
    }

    protected void anunciar(Pokemon atk, RegistroBatalha reg) {
        reg.registrarAtaque(atk.getNome(), nome);
    }

    protected boolean causarDano(Pokemon atk, Pokemon def, String clima, GeradorAleatorio ger, RegistroBatalha reg, boolean elemental) {
        if (errou(atk, ger)) {
            return false;
        }

        double mult = elemental ? atk.getTipo().calcMult(def.getTipo()) : 1.0;

        boolean critico = ger.sortearChance() <= CHANCE_CRITICO;
        int danoBase = poderBase + (atk.getAtk() / 2);
        if (critico) {
            danoBase = (int) (danoBase * MULTIPLICADOR_CRITICO);
        }

        double danoCalc = danoBase * mult;
        if (elemental) {
            danoCalc *= bonusDeTerreno(atk, clima);
        }

        int hpAntigo = def.getHp();
        def.dano((int) danoCalc);
        reg.registrarDano(def.getNome(), hpAntigo - def.getHp());
        if (critico) {
            reg.registrarEfeitoStatus(atk.getNome(), "Acerto Crítico!");
        }
        return true;
    }

    private double bonusDeTerreno(Pokemon atk, String clima) {
        String tipoAtk = atk.getTipo().getNomeTipo();
        if (Terrenos.ASFALTO_QUENTE.equals(clima) && tipoAtk.equals("Fogo")) {
            return 1.15;
        }
        if (Terrenos.PISO_ESCORREGADIO.equals(clima) && tipoAtk.equals("Água")) {
            return 1.10;
        }
        return 1.0;
    }

    public abstract void executar(Pokemon atacante, Pokemon defensor, String climaAtual, GeradorAleatorio gerador, RegistroBatalha registro);

    public static class Normal extends Golpe {
        public Normal(String nome, int poderBase) { super(nome, poderBase); }

        @Override
        public void executar(Pokemon atk, Pokemon def, String clima, GeradorAleatorio ger, RegistroBatalha reg) {
            anunciar(atk, reg);
            causarDano(atk, def, clima, ger, reg, false);
        }
    }

    public static class Elemental extends Golpe {
        public Elemental(String nome, int poderBase) { super(nome, poderBase); }

        @Override
        public void executar(Pokemon atk, Pokemon def, String clima, GeradorAleatorio ger, RegistroBatalha reg) {
            anunciar(atk, reg);
            if (!causarDano(atk, def, clima, ger, reg, true)) return;

            if (def.getHp() > 0 && ger.sortearChance() < CHANCE_STATUS) {
                String tAtk = atk.getTipo().getNomeTipo();
                if (tAtk.equals("Fogo") && !def.isQueimado()) {
                    def.setQueimado(true);
                    reg.registrarEfeitoStatus(def.getNome(), "Queimado");
                } else if (tAtk.equals("Planta") && !def.isEnvenenado()) {
                    def.setEnvenenado(true);
                    reg.registrarEfeitoStatus(def.getNome(), "Envenenado");
                } else if (tAtk.equals("Água") && !def.isParalisado()) {
                    def.setParalisado(true);
                    reg.registrarEfeitoStatus(def.getNome(), "Paralisado");
                }
            }
        }
    }

    public static class Buff extends Golpe {
        public Buff(String nome) { super(nome, 0); }

        @Override
        public void executar(Pokemon atk, Pokemon def, String clima, GeradorAleatorio ger, RegistroBatalha reg) {
            anunciar(atk, reg);
            atk.getTipo().apBf(atk);
            atk.diminuirPrecisao(10);
            reg.registrarEfeitoStatus(atk.getNome(), "Buff de Tipo");
        }
    }

    public static class Debuff extends Golpe {
        public Debuff(String nome, int poderBase) { super(nome, poderBase); }

        @Override
        public void executar(Pokemon atk, Pokemon def, String clima, GeradorAleatorio ger, RegistroBatalha reg) {
            anunciar(atk, reg);
            if (!causarDano(atk, def, clima, ger, reg, true)) return;

            if (def.getHp() > 0) {
                atk.getTipo().apDb(def);
                reg.registrarEfeitoStatus(def.getNome(), "Debuff de Tipo");
            }
        }
    }
}
