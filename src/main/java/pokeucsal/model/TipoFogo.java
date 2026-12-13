package pokeucsal.model;

public class TipoFogo implements TipoPoke {
    @Override
    public String getNomeTipo() {
        return "Fogo";
    }

    @Override
    public double calcMult(TipoPoke d) {
        return d.getNomeTipo().equals("Planta") ? 2.0 : d.getNomeTipo().equals("Água") ? 0.5 : 1.0;
    }

    @Override
    public void apBf(Pokemon u) {
        u.setAtk(u.getAtk() + 10);
        u.setDef(u.getDef() - 5);
    }

    @Override
    public void apDb(Pokemon a) {
        a.setDef(a.getDef() - 5);
    }
}
