package com.supermarket.pos.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

import java.io.IOException;
import java.math.BigDecimal;

/**
 * Custom Jackson serializer for BigDecimal monetary values.
 * Always serializes BigDecimal values with exactly 2 decimal places.
 * 
 * <p>This ensures consistent JSON output for all monetary values in API responses,
 * regardless of the internal scale of the BigDecimal.</p>
 * 
 * <p>Example: A BigDecimal value of 10.5 will be serialized as 10.50</p>
 */
public class MoneySerializer extends JsonSerializer<BigDecimal> {

    @Override
    public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        if (value == null) {
            gen.writeNull();
        } else {
            // Ensure exactly 2 decimal places
            BigDecimal scaledValue = value.setScale(2, java.math.RoundingMode.HALF_UP);
            gen.writeNumber(scaledValue);
        }
    }
}
