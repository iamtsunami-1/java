package academy.tochkavhoda.competition.service;

import academy.tochkavhoda.competition.dto.response.AccountResponses;
import academy.tochkavhoda.competition.server.ServerResponse;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.function.Function;
import java.util.function.Supplier;

final class JsonExchange {
    private static final Gson JSON = new GsonBuilder()
            .registerTypeAdapter(String.class, scalar(JsonToken.STRING, Function.identity()))
            .registerTypeAdapter(Integer.class, scalar(JsonToken.NUMBER, Integer::valueOf))
            .registerTypeAdapter(BigDecimal.class, scalar(JsonToken.NUMBER, BigDecimal::new))
            .create();

    private JsonExchange() {}

    static <T> T read(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            throw new RequestException(ErrorCode.OBJECT_REQUIRED);
        }
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                throw new RequestException(ErrorCode.OBJECT_REQUIRED);
            }
            T request = JSON.getAdapter(type).read(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new RequestException(ErrorCode.EXTRA_DATA);
            }
            return request;
        } catch (IOException | JsonParseException | IllegalStateException | NumberFormatException e) {
            throw new RequestException(ErrorCode.INVALID_JSON);
        }
    }

    static ServerResponse respond(Supplier<?> operation) {
        try {
            return new ServerResponse(200, JSON.toJson(operation.get()));
        } catch (RequestException e) {
            return new ServerResponse(400, JSON.toJson(new AccountResponses.Error(e.getMessage())));
        }
    }

    private static <T> TypeAdapter<T> scalar(JsonToken token, Function<String, T> parse) {
        return new TypeAdapter<T>() {
            @Override
            public T read(JsonReader reader) throws IOException {
                if (reader.peek() != token) {
                    throw new JsonParseException("Неверный тип значения");
                }
                return parse.apply(reader.nextString());
            }

            @Override
            public void write(JsonWriter writer, T value) throws IOException {
                if (value instanceof Number number) {
                    writer.value(number);
                } else {
                    writer.value(value.toString());
                }
            }
        }.nullSafe();
    }
}
