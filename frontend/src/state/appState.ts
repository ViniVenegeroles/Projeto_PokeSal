import {
    AcaoTurnoPayload,
    CatalogoPokemonItem,
    EstadoBatalha,
    EstadoTorneio,
    EventoBatalha,
    ModoBatalha,
    ResultadoBatalha,
    ResultadoCaptura,
    TelaAtiva,
    TerrenosResposta
} from "../types.js";

export interface BannerMensagem {
    tipo: "info" | "success" | "error";
    texto: string;
}

export interface AppState {
    tela: TelaAtiva;
    modoBatalha: ModoBatalha;
    catalogo: CatalogoPokemonItem[];
    terrenos: TerrenosResposta | null;
    batalha: EstadoBatalha | null;
    batalhaEmTorneio: boolean;
    torneio: EstadoTorneio | null;
    acaoPendenteT1: AcaoTurnoPayload | null;
    acaoPendenteT2: AcaoTurnoPayload | null;
    logBatalha: EventoBatalha[];
    logTorneio: EventoBatalha[];
    historicoResultados: ResultadoBatalha[];
    ultimaCaptura: ResultadoCaptura | null;
    capturasConsulta: string[];
    treinadorConsultaCaptura: string;
    banner: BannerMensagem | null;
    carregando: boolean;
}

type StateListener = (state: AppState) => void;

const estadoInicial: AppState = {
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
    private state: AppState = { ...estadoInicial };
    private readonly listeners = new Set<StateListener>();

    getState(): AppState {
        return this.state;
    }

    setState(patch: Partial<AppState>): void {
        this.state = { ...this.state, ...patch };
        for (const listener of this.listeners) {
            listener(this.state);
        }
    }

    appendLogBatalha(eventos: EventoBatalha[]): void {
        if (eventos.length === 0) {
            return;
        }
        this.setState({
            logBatalha: [...this.state.logBatalha, ...eventos]
        });
    }

    appendLogTorneio(eventos: EventoBatalha[]): void {
        if (eventos.length === 0) {
            return;
        }
        this.setState({
            logTorneio: [...this.state.logTorneio, ...eventos]
        });
    }

    subscribe(listener: StateListener): () => void {
        this.listeners.add(listener);
        return () => this.listeners.delete(listener);
    }
}

export const appStore = new Store();
