package pokeucsal.controller;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Codec JSON leve em Java puro (sem dependências externas) para serialização de respostas
 * e parsing de payloads de requisição.
 */
public final class JsonCodec {

    private JsonCodec() {
    }

    public static String toJson(Object value) {
        StringBuilder sb = new StringBuilder();
        escreverJson(value, sb);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Corpo JSON obrigatório.");
        }
        Parser parser = new Parser(json);
        Object valor = parser.parseValor();
        parser.pularEspacos();
        if (!parser.chegouAoFim()) {
            throw new IllegalArgumentException("JSON inválido: conteúdo inesperado após o objeto.");
        }
        if (!(valor instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("JSON deve representar um objeto.");
        }
        return (Map<String, Object>) valor;
    }

    public static String exigirString(Map<String, Object> obj, String campo) {
        Object valor = obj.get(campo);
        if (!(valor instanceof String s) || s.isBlank()) {
            throw new IllegalArgumentException("Campo obrigatório inválido ou ausente: " + campo + ".");
        }
        return s;
    }

    public static String opcionalString(Map<String, Object> obj, String campo) {
        Object valor = obj.get(campo);
        if (valor == null) {
            return null;
        }
        if (!(valor instanceof String s)) {
            throw new IllegalArgumentException("Campo deve ser texto: " + campo + ".");
        }
        return s;
    }

    public static int exigirInt(Map<String, Object> obj, String campo) {
        Object valor = obj.get(campo);
        if (!(valor instanceof Number n)) {
            throw new IllegalArgumentException("Campo numérico obrigatório inválido ou ausente: " + campo + ".");
        }
        return n.intValue();
    }

    public static Integer opcionalInt(Map<String, Object> obj, String campo) {
        Object valor = obj.get(campo);
        if (valor == null) {
            return null;
        }
        if (!(valor instanceof Number n)) {
            throw new IllegalArgumentException("Campo deve ser numérico: " + campo + ".");
        }
        return n.intValue();
    }

    public static boolean opcionalBoolean(Map<String, Object> obj, String campo, boolean padrao) {
        Object valor = obj.get(campo);
        if (valor == null) {
            return padrao;
        }
        if (!(valor instanceof Boolean b)) {
            throw new IllegalArgumentException("Campo deve ser booleano: " + campo + ".");
        }
        return b;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> opcionalObjeto(Map<String, Object> obj, String campo) {
        Object valor = obj.get(campo);
        if (valor == null) {
            return null;
        }
        if (!(valor instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("Campo deve ser um objeto JSON: " + campo + ".");
        }
        return (Map<String, Object>) valor;
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> opcionalListaDeObjetos(Map<String, Object> obj, String campo) {
        Object valor = obj.get(campo);
        if (valor == null) {
            return List.of();
        }
        if (!(valor instanceof List<?> lista)) {
            throw new IllegalArgumentException("Campo deve ser um array JSON: " + campo + ".");
        }
        List<Map<String, Object>> resultado = new ArrayList<>(lista.size());
        for (Object item : lista) {
            if (!(item instanceof Map<?, ?>)) {
                throw new IllegalArgumentException("Todos os elementos de '" + campo + "' devem ser objetos JSON.");
            }
            resultado.add((Map<String, Object>) item);
        }
        return resultado;
    }

    private static void escreverJson(Object value, StringBuilder sb) {
        if (value == null) {
            sb.append("null");
            return;
        }
        if (value instanceof String s) {
            escreverString(s, sb);
            return;
        }
        if (value instanceof Boolean || value instanceof Number) {
            sb.append(value);
            return;
        }
        if (value instanceof Enum<?> e) {
            escreverString(e.name(), sb);
            return;
        }
        if (value instanceof Map<?, ?> map) {
            escreverMapa(map, sb);
            return;
        }
        if (value instanceof Iterable<?> iterable) {
            escreverIteravel(iterable, sb);
            return;
        }
        if (value.getClass().isArray()) {
            escreverArray(value, sb);
            return;
        }
        if (value.getClass().isRecord()) {
            escreverRecord(value, sb);
            return;
        }
        escreverPojo(value, sb);
    }

    private static void escreverMapa(Map<?, ?> map, StringBuilder sb) {
        sb.append('{');
        boolean primeiro = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!primeiro) {
                sb.append(',');
            }
            primeiro = false;
            escreverString(String.valueOf(entry.getKey()), sb);
            sb.append(':');
            escreverJson(entry.getValue(), sb);
        }
        sb.append('}');
    }

    private static void escreverIteravel(Iterable<?> iterable, StringBuilder sb) {
        sb.append('[');
        boolean primeiro = true;
        for (Object item : iterable) {
            if (!primeiro) {
                sb.append(',');
            }
            primeiro = false;
            escreverJson(item, sb);
        }
        sb.append(']');
    }

    private static void escreverArray(Object array, StringBuilder sb) {
        sb.append('[');
        int len = Array.getLength(array);
        for (int i = 0; i < len; i++) {
            if (i > 0) {
                sb.append(',');
            }
            escreverJson(Array.get(array, i), sb);
        }
        sb.append(']');
    }

    private static void escreverRecord(Object record, StringBuilder sb) {
        sb.append('{');
        RecordComponent[] components = record.getClass().getRecordComponents();
        for (int i = 0; i < components.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            RecordComponent c = components[i];
            escreverString(c.getName(), sb);
            sb.append(':');
            try {
                escreverJson(c.getAccessor().invoke(record), sb);
            } catch (Exception e) {
                throw new IllegalStateException("Falha ao serializar campo " + c.getName(), e);
            }
        }
        sb.append('}');
    }

    private static void escreverPojo(Object pojo, StringBuilder sb) {
        Method[] methods = Arrays.stream(pojo.getClass().getMethods())
                .filter(m -> m.getParameterCount() == 0 && !m.getDeclaringClass().equals(Object.class))
                .filter(JsonCodec::ehGetter)
                .sorted(Comparator.comparing(Method::getName))
                .toArray(Method[]::new);

        sb.append('{');
        boolean primeiro = true;
        for (Method m : methods) {
            if (!primeiro) {
                sb.append(',');
            }
            primeiro = false;
            escreverString(nomePropriedade(m), sb);
            sb.append(':');
            try {
                escreverJson(m.invoke(pojo), sb);
            } catch (Exception e) {
                throw new IllegalStateException("Falha ao serializar propriedade " + m.getName(), e);
            }
        }
        sb.append('}');
    }

    private static boolean ehGetter(Method m) {
        String nome = m.getName();
        if (nome.startsWith("get") && nome.length() > 3) {
            return true;
        }
        return nome.startsWith("is") && nome.length() > 2
                && (m.getReturnType() == boolean.class || m.getReturnType() == Boolean.class);
    }

    private static String nomePropriedade(Method m) {
        String nome = m.getName();
        String semPrefixo = nome.startsWith("is") ? nome.substring(2) : nome.substring(3);
        return Character.toLowerCase(semPrefixo.charAt(0)) + semPrefixo.substring(1);
    }

    private static void escreverString(String s, StringBuilder sb) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        sb.append('"');
    }

    private static final class Parser {
        private final String src;
        private int pos;

        private Parser(String src) {
            this.src = src;
        }

        private Object parseValor() {
            pularEspacos();
            if (chegouAoFim()) {
                throw new IllegalArgumentException("JSON inválido: fim inesperado.");
            }
            char c = src.charAt(pos);
            return switch (c) {
                case '{' -> parseObjeto();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't', 'f' -> parseBoolean();
                case 'n' -> parseNull();
                default -> {
                    if (c == '-' || Character.isDigit(c)) {
                        yield parseNumero();
                    }
                    throw new IllegalArgumentException("JSON inválido próximo a '" + c + "' na posição " + pos + ".");
                }
            };
        }

        private Map<String, Object> parseObjeto() {
            consumir('{');
            Map<String, Object> mapa = new LinkedHashMap<>();
            pularEspacos();
            if (proximoEh('}')) {
                pos++;
                return mapa;
            }
            while (true) {
                pularEspacos();
                if (!proximoEh('"')) {
                    throw new IllegalArgumentException("Chave JSON esperada na posição " + pos + ".");
                }
                String chave = parseString();
                pularEspacos();
                consumir(':');
                Object valor = parseValor();
                mapa.put(chave, valor);
                pularEspacos();
                if (proximoEh('}')) {
                    pos++;
                    return mapa;
                }
                consumir(',');
            }
        }

        private List<Object> parseArray() {
            consumir('[');
            List<Object> lista = new ArrayList<>();
            pularEspacos();
            if (proximoEh(']')) {
                pos++;
                return lista;
            }
            while (true) {
                lista.add(parseValor());
                pularEspacos();
                if (proximoEh(']')) {
                    pos++;
                    return lista;
                }
                consumir(',');
            }
        }

        private String parseString() {
            consumir('"');
            StringBuilder sb = new StringBuilder();
            while (!chegouAoFim()) {
                char c = src.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (chegouAoFim()) {
                        throw new IllegalArgumentException("Escape JSON incompleto.");
                    }
                    char esc = src.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos + 4 > src.length()) {
                                throw new IllegalArgumentException("Sequência unicode inválida.");
                            }
                            String hex = src.substring(pos, pos + 4);
                            pos += 4;
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                            } catch (NumberFormatException e) {
                                throw new IllegalArgumentException("Sequência unicode inválida: " + hex);
                            }
                        }
                        default -> throw new IllegalArgumentException("Escape JSON inválido: \\" + esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("String JSON não encerrada.");
        }

        private Boolean parseBoolean() {
            if (src.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            }
            if (src.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            throw new IllegalArgumentException("Literal booleano inválido na posição " + pos + ".");
        }

        private Object parseNull() {
            if (src.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            throw new IllegalArgumentException("Literal null inválido na posição " + pos + ".");
        }

        private Number parseNumero() {
            int inicio = pos;
            if (src.charAt(pos) == '-') {
                pos++;
            }
            while (!chegouAoFim() && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
            boolean decimal = false;
            if (!chegouAoFim() && src.charAt(pos) == '.') {
                decimal = true;
                pos++;
                while (!chegouAoFim() && Character.isDigit(src.charAt(pos))) {
                    pos++;
                }
            }
            if (!chegouAoFim() && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
                decimal = true;
                pos++;
                if (!chegouAoFim() && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) {
                    pos++;
                }
                while (!chegouAoFim() && Character.isDigit(src.charAt(pos))) {
                    pos++;
                }
            }
            String token = src.substring(inicio, pos);
            try {
                return decimal ? Double.parseDouble(token) : Long.parseLong(token);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Número JSON inválido: " + token);
            }
        }

        private void pularEspacos() {
            while (!chegouAoFim() && Character.isWhitespace(src.charAt(pos))) {
                pos++;
            }
        }

        private boolean proximoEh(char esperado) {
            return !chegouAoFim() && src.charAt(pos) == esperado;
        }

        private void consumir(char esperado) {
            if (chegouAoFim() || src.charAt(pos) != esperado) {
                throw new IllegalArgumentException("Esperado '" + esperado + "' na posição " + pos + ".");
            }
            pos++;
        }

        private boolean chegouAoFim() {
            return pos >= src.length();
        }
    }
}
