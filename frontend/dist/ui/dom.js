import { ApiClientError } from "../api/httpClient.js";
import { appStore } from "../state/appState.js";
export function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) {
        node.className = className;
    }
    if (text !== undefined) {
        node.textContent = text;
    }
    return node;
}
export function limpar(node) {
    while (node.firstChild) {
        node.removeChild(node.firstChild);
    }
}
export function criarBadgeTipo(tipo) {
    const lower = tipo.toLowerCase();
    let classe = "badge ";
    if (lower.includes("fogo")) {
        classe += "badge-fogo";
    }
    else if (lower.includes("água") || lower.includes("agua")) {
        classe += "badge-agua";
    }
    else if (lower.includes("planta")) {
        classe += "badge-planta";
    }
    return el("span", classe, tipo);
}
export function criarBadgeStatus(status) {
    const classe = status === "Normal"
        ? "badge badge-status-normal"
        : "badge badge-status-alerta";
    return el("span", classe, status);
}
export function mostrarErro(err) {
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
export function mostrarSucesso(texto) {
    appStore.setState({
        banner: { tipo: "success", texto }
    });
}
export async function executarAcao(acao) {
    appStore.setState({ carregando: true, banner: null });
    try {
        await acao();
        appStore.setState({ carregando: false });
    }
    catch (err) {
        mostrarErro(err);
    }
}
