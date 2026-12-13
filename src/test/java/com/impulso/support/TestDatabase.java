package com.impulso.support;

import com.impulso.db.Database;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Base de datos H2 en memoria, con el esquema generado por Hibernate, para las pruebas. */
public final class TestDatabase {

    private TestDatabase() {
    }

    public static Database crear() {
        Map<String, Object> props = new HashMap<>();
        props.put("jakarta.persistence.jdbc.url",
                "jdbc:h2:mem:impulso-" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        props.put("jakarta.persistence.jdbc.user", "sa");
        props.put("jakarta.persistence.jdbc.password", "");
        props.put("hibernate.hbm2ddl.auto", "create-drop");
        return new Database(props);
    }
}
