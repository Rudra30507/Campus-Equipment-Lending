package edu.sst.campusequipmentlending.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class InvalidRequestException extends RuntimeException {

    private final Map<String, String> errors;

    public InvalidRequestException(String message) {
        super(message);
        this.errors = Collections.emptyMap();
    }

    public InvalidRequestException(String message, Map<String, String> errors) {
        super(message);
        this.errors = errors == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
