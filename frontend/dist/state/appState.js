const estadoInicial = {
    tela: "menu",
    modoBatalha: "pve",
    catalogo: [],
    terrenos: null,
    batalha: null,
    batalhaEmTorneio: false,
    torneio: null,
    acaoPendenteT1: null,
    acaoPendenteT2: null,
    logBatalha: [],
    logTorneio: [],
    historicoResultados: [],
    ultimaCaptura: null,
    capturasConsulta: [],
    treinadorConsultaCaptura: "Ash",
    banner: null,
    carregando: false
};
class Store {
    constructor() {
        this.state = { ...estadoInicial };
        this.listeners = new Set();
    }
    getState() {
        return this.state;
    }
    setState(patch) {
        this.state = { ...this.state, ...patch };
        for (const listener of this.listeners) {
            listener(this.state);
        }
    }
    appendLogBatalha(eventos) {
        if (eventos.length === 0) {
            return;
        }
        this.setState({
            logBatalha: [...this.state.logBatalha, ...eventos]
        });
    }
    appendLogTorneio(eventos) {
        if (eventos.length === 0) {
            return;
        }
        this.setState({
            logTorneio: [...this.state.logTorneio, ...eventos]
        });
    }
    subscribe(listener) {
        this.listeners.add(listener);
        return () => this.listeners.delete(listener);
    }
}
export const appStore = new Store();
