package com.sinasys.core.components;

import com.sinasys.core.exceptions.NotSupportedException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.EntityType;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves a report's root entity name (from {@code mt_metadata.entity_name})
 * to the JPA entity class, by consulting the persistence unit's metamodel.
 *
 * <p>This is what makes the library pluggable: it never references a consumer's
 * entities. Any {@code @Entity} the consumer's {@code EntityManager} knows about
 * is resolvable by its JPA entity name (usually the simple class name), matched
 * case-insensitively.
 */
@Component
public class EntityRegistry {

    private final EntityManager entityManager;
    private volatile Map<String, Class<?>> byName;

    public EntityRegistry(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Class<?> resolve(String entityName) {
        if (entityName == null) {
            throw new NotSupportedException("null");
        }
        Class<?> type = index().get(entityName.toLowerCase(Locale.ROOT));
        if (type == null) {
            throw new NotSupportedException(entityName);
        }
        return type;
    }

    private Map<String, Class<?>> index() {
        Map<String, Class<?>> local = byName;
        if (local == null) {
            synchronized (this) {
                local = byName;
                if (local == null) {
                    local = buildIndex();
                    byName = local;
                }
            }
        }
        return local;
    }

    private Map<String, Class<?>> buildIndex() {
        Map<String, Class<?>> index = new HashMap<>();
        for (EntityType<?> type : entityManager.getMetamodel().getEntities()) {
            Class<?> javaType = type.getJavaType();
            // Register under both the JPA entity name and the simple class name
            // so metadata can use whichever the team standardised on.
            index.put(type.getName().toLowerCase(Locale.ROOT), javaType);
            index.put(javaType.getSimpleName().toLowerCase(Locale.ROOT), javaType);
        }
        return index;
    }
}
