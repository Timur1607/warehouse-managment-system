package warehouse.database;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public final class HibernateUtil {
    /** Регистрирует создание и закрытие фабрики сеансов Hibernate. */
    private static final Logger log = LogManager.getLogger(HibernateUtil.class);


    private static final SessionFactory SESSION_FACTORY = createSessionFactory();

    /** Записывает попытку подключения и результат создания фабрики сеансов. */
    private static SessionFactory createSessionFactory() {
        log.info("Инициализация Hibernate и подключения к базе данных");
        try {
            SessionFactory factory = new Configuration().configure().buildSessionFactory();
            log.info("Фабрика сеансов Hibernate создана");
            return factory;
        } catch (RuntimeException e) {
            log.error("Ошибка инициализации Hibernate", e);
            throw e;
        }
    }

    private HibernateUtil() {
    }

    public static SessionFactory getSessionFactory() {
        return SESSION_FACTORY;
    }

    public static void shutdown() {
        SESSION_FACTORY.close();
        log.info("Фабрика сеансов Hibernate закрыта");
    }
}
