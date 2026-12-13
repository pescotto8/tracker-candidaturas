package com.impulso.db;

import com.impulso.util.Config;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;

import java.util.HashMap;
import java.util.Map;

/**
 * Punto único de acceso a Hibernate: crea el {@link EntityManagerFactory} de la unidad
 * de persistencia «impulso» y ejecuta bloques de trabajo con su propio {@link EntityManager}.
 */
public class Database {

    /** Bloque de trabajo que devuelve un resultado. */
    @FunctionalInterface
    public interface Work<T> {
        T run(EntityManager em);
    }

    /** Bloque de trabajo sin resultado. */
    @FunctionalInterface
    public interface VoidWork {
        void run(EntityManager em);
    }

    private static final String UNIDAD = "impulso";

    private static Database instance;

    private final Map<String, Object> propiedades;
    private EntityManagerFactory factory;

    static {
        System.setProperty("net.bytebuddy.experimental", "true");
    }

    /** Crea la base de datos con la configuración de {@code persistence.xml} más las propiedades indicadas. */
    public Database(Map<String, Object> overrides) {
        this.propiedades = new HashMap<>(overrides);
    }

    /** La conexión se abre en el primer uso, de modo que un fallo llega como error de acceso a datos. */
    private synchronized EntityManagerFactory factory() {
        if (factory == null) {
            try {
                factory = Persistence.createEntityManagerFactory(UNIDAD, propiedades);
            } catch (PersistenceException e) {
                throw new DataAccessException("No se pudo conectar con la base de datos: " + causaRaiz(e).getMessage(), e);
            }
        }
        return factory;
    }

    /** Instancia compartida de la aplicación, configurada con {@link Config}. */
    public static synchronized Database get() {
        if (instance == null) {
            Map<String, Object> props = new HashMap<>();
            props.put("jakarta.persistence.jdbc.url", Config.get("db.url", "jdbc:mysql://localhost:3306/impulso"));
            props.put("jakarta.persistence.jdbc.user", Config.get("db.user", "impulso"));
            props.put("jakarta.persistence.jdbc.password", Config.get("db.password", ""));
            instance = new Database(props);
        }
        return instance;
    }

    /** Cierra la instancia compartida, si existe. */
    public static synchronized void shutdown() {
        if (instance != null) {
            instance.close();
            instance = null;
        }
    }

    /** Ejecuta una lectura sin transacción explícita. */
    public <T> T query(Work<T> work) {
        try (EntityManager em = factory().createEntityManager()) {
            return work.run(em);
        } catch (DataAccessException e) {
            throw e;
        } catch (PersistenceException e) {
            throw new DataAccessException(causaRaiz(e).getMessage(), e);
        }
    }

    /** Ejecuta varias operaciones atómicamente: commit si todo va bien, rollback si algo falla. */
    public <T> T transaction(Work<T> work) {
        try (EntityManager em = factory().createEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            try {
                T result = work.run(em);
                tx.commit();
                return result;
            } catch (RuntimeException e) {
                if (tx.isActive()) {
                    tx.rollback();
                }
                throw e;
            }
        } catch (DataAccessException e) {
            throw e;
        } catch (PersistenceException e) {
            throw new DataAccessException(causaRaiz(e).getMessage(), e);
        }
    }

    public void transactionVoid(VoidWork work) {
        transaction(em -> {
            work.run(em);
            return null;
        });
    }

    public synchronized void close() {
        if (factory != null) {
            factory.close();
            factory = null;
        }
    }

    private static Throwable causaRaiz(Throwable t) {
        Throwable actual = t;
        while (actual.getCause() != null && actual.getCause() != actual) {
            actual = actual.getCause();
        }
        return actual;
    }
}
