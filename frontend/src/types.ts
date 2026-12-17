export interface ErroApi {
    status: number;
    erro: string;
    mensagem: string;
}

export interface PokemonStatusDto {
    nome: string;
    tipo: string;
    hp: number;
    maxHp: number;
    atk: number;
    def: number;
    spd: number;
    status: string;
    golpes: string[];
}

export interface CatalogoPokemonItem {
    numero: number;
    pokemon: PokemonStatusDto;
}

export interface TerrenoDetalhe {
    nome: string;
    efeito: string;
}

export interface TerrenosResposta {
    terrenoAtual: string;
    efeitoAtual: string;
    dia: boolean;
    disponiveis: TerrenoDetalhe[];
}

export interface BagResumoDto {
    pocoes: number;
    superPocoes: number;
    antidotos: number;
    /** Campo posicionado em Bag.toDto() para quantidade de Sal Shard. */
    revives: number;
    pokebolas: number;
}

export interface EventoBatalha {
    tipo: string;
    mensagem: string;
}

export interface ResultadoAcaoTurno {
    sucesso: boolean;
    mensagem: string;
    eventos: EventoBatalha[];
}

export interface ResultadoBatalha {
    vencedor: string;
    perdedor: string;
    turnos: number;
    pokemonVencedor: string;
    pokemonPerdedor: string;
}

export interface TreinadorEstado {
    nome: string;
    cpu: boolean;
    pokemonAtivo: PokemonStatusDto;
    indicePokemonAtivo: number;
    bag: BagResumoDto;
    equipe: PokemonStatusDto[];
}

export interface EstadoBatalha {
    sessaoId: string;
    terrenoAtual: string;
    efeitoTerreno: string;
    turnoAtual: number;
    finalizada: boolean;
    aguardandoTrocaT1: boolean;
    aguardandoTrocaT2: boolean;
    treinador1: TreinadorEstado;
    treinador2: TreinadorEstado;
    ultimoResultadoAcao: ResultadoAcaoTurno | null;
    resultadoFinal: ResultadoBatalha | null;
    eventos: EventoBatalha[];
}

export type ItemTipoCodigo = "POTION" | "SUPER_POTION" | "ANTIDOTO" | "SAL_SHARD";

export type AcaoTurnoPayload =
    | { tipo: "GOLPE"; indiceGolpe: number }
    | { tipo: "ITEM"; item: ItemTipoCodigo }
    | { tipo: "TROCAR_POKEMON"; indicePokemon: number };

export interface ConfiguracaoTreinador {
    nome: string;
    numeroPokemon: number;
    cpu: boolean;
}

export interface ResultadoCaptura {
    sucesso: boolean;
    treinador: string;
    pokemon: string;
    mensagem: string;
    equipeAtual: PokemonStatusDto[];
}

export interface CapturasTreinadorResposta {
    treinador: string;
    capturas: string[];
}

export interface ParticipanteTorneio {
    nome: string;
    cpu: boolean;
    vitorias: number;
    situacao: string;
    pokemonAtivo: PokemonStatusDto;
    equipe: PokemonStatusDto[];
}

export interface ConfrontoResumo {
    indice: number;
    treinador1: string;
    treinador2: string;
    concluido: boolean;
}

export interface EstadoTorneio {
    sessaoId: string;
    faseAtual: string;
    confrontoAtualIndex: number;
    totalConfrontosNaFase: number;
    finalizado: boolean;
    campeao: string | null;
    batalhaAtualId: string | null;
    podeTentarCaptura: boolean;
    participantes: ParticipanteTorneio[];
    confrontosNaFase: ConfrontoResumo[];
    eventos: EventoBatalha[];
}

export type TelaAtiva = "menu" | "arena" | "torneio" | "captura";
export type ModoBatalha = "pvp" | "pve" | "cpu";
