package com.kakum.lodge.apitests.contract;

import com.networknt.schema.ExecutionContext;
import com.networknt.schema.SchemaContext;
import com.networknt.schema.format.Format;
import java.util.function.Predicate;
import tools.jackson.databind.JsonNode;

/** An OpenAPI number format, such as {@code int32}. Values that are not whole numbers are left to {@code type}. */
record IntegerFormat(String name, Predicate<JsonNode> fits) implements Format {

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean matches(ExecutionContext execution, SchemaContext schema, JsonNode value) {
        return !value.isIntegralNumber() || fits.test(value);
    }
}
