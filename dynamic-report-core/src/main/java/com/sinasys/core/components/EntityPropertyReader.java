package com.sinasys.core.components;

import org.springframework.stereotype.Component;

import java.beans.PropertyDescriptor;
import java.util.Arrays;
import java.util.Collection;

/**
 * Reads a MetadataColumn#path (dotted, from the report's root entity) off a
 * fetched entity via reflection. Shared by JSON report output and CSV export
 * so both walk the object graph identically.
 */
@Component
public class EntityPropertyReader {

    public Object read(Object target, String path) {
        if (target == null || path == null || path.isBlank()) {
            return target;
        }
        return read(target, path.split("\\."), 0);
    }

    private Object read(Object current, String[] parts, int index) {
        if (current == null) {
            return null;
        }

        if (index >= parts.length) {
            return current;
        }

        // If the current object is a collection, evaluate the remaining path
        // for every element in the collection.
        if (current instanceof Collection<?> collection) {
            return collection.stream()
                    .map(item -> read(item, parts, index))
                    .toList();
        }

        try {
            Object value = new PropertyDescriptor(parts[index], current.getClass())
                    .getReadMethod()
                    .invoke(current);

            return read(value, parts, index + 1);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Unable to read path '" +
                            String.join(".", Arrays.copyOfRange(parts, index, parts.length)) +
                            "' from " +
                            current.getClass().getSimpleName(),
                    e
            );
        }
    }
}
