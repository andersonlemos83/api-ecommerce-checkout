package br.com.alc.ecommerce.checkout.infrastructure.dto.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import org.springframework.http.HttpStatus;

import java.io.Serializable;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

@Data
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(NON_NULL)
public class ErrorResponseDto implements Serializable {

    @Schema(description = "Response HTTP status", example = "BAD_REQUEST")
    @JsonDeserialize(using = HttpStatusDeserializer.class)
    private HttpStatus httpStatus;
    static class HttpStatusDeserializer extends JsonDeserializer<HttpStatus> {
        @Override
        public HttpStatus deserialize(JsonParser p, DeserializationContext ctxt) throws java.io.IOException {
            String value = p.getValueAsString();
            if (value == null) return null;
            String name = value.contains(" ") ? value.substring(value.indexOf(' ') + 1) : value;
            return HttpStatus.valueOf(name);
        }
    }

    @Schema(description = "Response error message", example = "O campo totalValue não foi informado.")
    private String message;

}