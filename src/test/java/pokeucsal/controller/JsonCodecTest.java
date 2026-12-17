package pokeucsal.controller;

import org.junit.jupiter.api.Test;
import pokeucsal.dto.BagResumoDto;
import pokeucsal.dto.EventoBatalha;
import pokeucsal.dto.PokemonStatusDto;
import pokeucsal.model.Bag;
import pokeucsal.model.ResultadoBatalha;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonCodecTest {

    @Test
    void testSerializaRecordsPojosColecoesEEscapes() {
        PokemonStatusDto pokemon = new PokemonStatusDto(
                "Char\"Sal\n1", "Fogo", 150, 150, 51, 32, 42, "Normal", List.of("Arranhão", "Lança-Chamas")
        );
        String jsonDto = JsonCodec.toJson(pokemon);
        assertTrue(jsonDto.contains("\"nome\":\"Char\\\"Sal\\n1\""));
        assertTrue(jsonDto.contains("\"golpes\":[\"Arranhão\",\"Lança-Chamas\"]"));

        ResultadoBatalha resultado = new ResultadoBatalha("Ash", "Bot", 4, "CharSal", "BulbaSal");
        String jsonPojo = JsonCodec.toJson(resultado);
        assertTrue(jsonPojo.contains("\"vencedor\":\"Ash\""));
        assertTrue(jsonPojo.contains("\"turnos\":4"));

        String jsonColecoes = JsonCodec.toJson(Map.of(
                "item", Bag.ItemTipo.POTION,
                "bag", new BagResumoDto(1, 1, 1, 1, 0),
                "eventos", new EventoBatalha[]{new EventoBatalha("INICIO", "ok")},
                "vazio", List.of()
        ));
        assertTrue(jsonColecoes.contains("\"item\":\"POTION\""));
        assertTrue(jsonColecoes.contains("\"pocoes\":1"));
        assertTrue(jsonColecoes.contains("\"eventos\":[{\"tipo\":\"INICIO\",\"mensagem\":\"ok\"}]"));
        assertEquals("null", JsonCodec.toJson(null));
    }

    @Test
    void testParseObjetoEExtratoresTipados() {
        String json = """
                {
                  "nome": "Ash\\t\\u0041\\\\",
                  "numero": 2,
                  "decimal": -1.5e2,
                  "cpu": false,
                  "ativo": true,
                  "nulo": null,
                  "lista": [{"a": 1}],
                  "obj": {"k": "v"}
                }
                """;
        Map<String, Object> parsed = JsonCodec.parseObject(json);

        assertEquals("Ash\tA\\", JsonCodec.exigirString(parsed, "nome"));
        assertEquals(2, JsonCodec.exigirInt(parsed, "numero"));
        assertEquals(-150.0, ((Number) parsed.get("decimal")).doubleValue());
        assertFalse(JsonCodec.opcionalBoolean(parsed, "cpu", true));
        assertTrue(JsonCodec.opcionalBoolean(parsed, "ativo", false));
        assertTrue(JsonCodec.opcionalBoolean(parsed, "ausente", true));
        assertNull(JsonCodec.opcionalString(parsed, "nulo"));
        assertNull(JsonCodec.opcionalInt(parsed, "nulo"));
        assertNull(JsonCodec.opcionalObjeto(parsed, "nulo"));
        assertEquals(1, JsonCodec.opcionalListaDeObjetos(parsed, "lista").size());
        assertEquals("v", JsonCodec.exigirString(JsonCodec.opcionalObjeto(parsed, "obj"), "k"));
    }

    @Test
    void testRejeitaJsonInvalidoECamposComTipoErrado() {
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject(""));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject("[1,2]"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject("{\"a\":1} lixo"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject("{\"a\":\"sem fim"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject("{\"a\":\\}"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject("{123:1}"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject("{\"a\":tru}"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject("{\"a\":nul}"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject("{\"a\":\"\\uZZZZ\"}"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.parseObject("{\"a\":\"\\x\"}"));

        Map<String, Object> obj = JsonCodec.parseObject("{\"s\":123,\"b\":\"nao\",\"arr\":[1]}");
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.exigirString(obj, "s"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.exigirInt(obj, "b"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.opcionalBoolean(obj, "b", false));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.opcionalObjeto(obj, "s"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.opcionalListaDeObjetos(obj, "arr"));
        assertThrows(IllegalArgumentException.class, () -> JsonCodec.opcionalListaDeObjetos(obj, "s"));
    }
}
