package com.hd.lab.audit.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

@Component
public class AuditDataSanitizer {
    private static final Set<String> SECRETS = Set.of("password", "oldpassword", "newpassword", "token",
        "accesstoken", "refreshtoken", "jwt", "cookie", "authorization", "clientsecret");
    private final ObjectMapper mapper;
    private final int maxLength;

    @Autowired
    public AuditDataSanitizer(ObjectMapper mapper) { this(mapper, 8192); }
    public AuditDataSanitizer(ObjectMapper mapper, int maxLength) { this.mapper = mapper; this.maxLength = maxLength; }

    public String sanitize(Object value) {
        if (value == null) return null;
        try {
            JsonNode node = mapper.valueToTree(value);
            redact(node);
            return truncate(mapper.writeValueAsString(node));
        } catch (IllegalArgumentException | JsonProcessingException ex) {
            return "[unserializable]";
        }
    }

    private void redact(JsonNode node) {
        if (node == null) return;
        if (node.isObject()) {
            ObjectNode object = (ObjectNode) node;
            Iterator<String> names = object.fieldNames();
            while (names.hasNext()) {
                String name = names.next();
                if (SECRETS.contains(name.replace("_", "").toLowerCase(Locale.ROOT))) object.put(name, "***");
                else redact(object.get(name));
            }
        } else if (node.isArray()) node.forEach(this::redact);
    }

    private String truncate(String value) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength) + "...[truncated]";
    }
}
