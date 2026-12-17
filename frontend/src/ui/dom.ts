import { ApiClientError } from "../api/httpClient.js";
import { appStore } from "../state/appState.js";

export function el<K extends keyof HTMLElementTagNameMap>(
    tag: K,
    className?: string,
    text?: string
): HTMLElementTagNameMap[K] {
    const node = document.createElement(tag);
    if (className) {
        node.className = className;
    }
    if (text !== undefined) {
        node.textContent = text;
    }
    return node;
}

export function limpar(node: HTMLElement): void {
    while (node.firstChild) {
        node.removeChild(node.firstChild);
    }
}

export function criarBadgeTipo(tipo: string): HTMLElement {
    const lower = tipo.toLowerCase();
    let classe = "badge ";
    if (lower.includes("fogo")) {
        classe += "badge-fogo";
    } else if (lower.includes("água") || lower.includes("agua")) {
        classe += "badge-agua";
    } else if (lower.includes("planta")) {
        classe += "badge-planta";
    }
    return el("span", classe, tipo);
}

export function criarBadgeStatus(status: string): HTMLElement {
    const classe =
        status === "Normal"
            ? "badge badge-status-normal"
            : "badge badge-status-alerta";
    return el("span", classe, status);
}

export function mostrarErro(err: unknown): void {
    if (err instanceof ApiClientError) {
        appStore.setState({
            banner: {
                tipo: "error",
                texto: `[${err.status || "REDE"}] ${err.erro}: ${err.message}`
            },
            carregando: false
        });
        return;
    }
    const msg = err instanceof Error ? err.message : "Erro inesperado.";
    appStore.setState({
        banner: { tipo: "error", texto: msg },
        carregando: false
    });
}

export function mostrarSucesso(texto: string): void {
    appStore.setState({
        banner: { tipo: "success", texto }
    });
}

export async function executarAcao(acao: () => Promise<void>): Promise<void> {
    appStore.setState({ carregando: true, banner: null });
    try {
        await acao();
        appStore.setState({ carregando: false });
    } catch (err) {
        mostrarErro(err);
    }
}
