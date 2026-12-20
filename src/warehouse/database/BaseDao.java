package warehouse.database;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.hibernate.Session;
import org.hibernate.Transaction;
import warehouse.validation.DatabaseValidator;

import java.util.List;
import java.util.function.Consumer;

public class BaseDao<T> {
    /** INFO фиксирует успешные изменения БД; DEBUG — запросы и транзакции; WARN/ERROR — ошибки. */
    private static final Logger log = LogManager.getLogger(BaseDao.class);


    private final Class<T> entityClass;

    public BaseDao(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    public void save(T entity) {
        executeInTransaction("Добавление", session -> { DatabaseValidator.validate(session, entity, false); session.persist(entity); });
    }

    public void update(T entity) {
        executeInTransaction("Изменение", session -> { DatabaseValidator.validate(session, entity, true); session.merge(entity); });
    }

    public void deleteById(int id) {
        executeInTransaction("Удаление ID=" + id, session -> {
            T entity = session.find(entityClass, id);

            if (entity == null) {
                log.warn("Удаление невозможно: {} ID={} не найден", entityClass.getSimpleName(), id);
                throw new IllegalArgumentException(
                        entityClass.getSimpleName() +
                                " с ID " + id + " не найден"
                );
            }

            session.remove(entity);
        });
    }

    public T findById(int id) {
        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            T entity = session.find(entityClass, id);
            log.debug("Поиск {} ID={}: найдено={}", entityClass.getSimpleName(), id, entity != null);
            return entity;
        }
    }

    public List<T> findAll() {
        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            List<T> result = session.createQuery(
                    "from " + entityClass.getSimpleName() + " order by id",
                    entityClass
            ).getResultList();
            log.debug("Загрузка {}: {} записей", entityClass.getSimpleName(), result.size());
            return result;
        }
    }

    /** Фиксирует начало, успешное подтверждение и откат транзакции. */
    private void executeInTransaction(String operation, Consumer<Session> action) {
        log.debug("Начало транзакции: {} / {}", operation, entityClass.getSimpleName());
        try (Session session =
                     HibernateUtil.getSessionFactory().openSession()) {

            Transaction transaction = session.beginTransaction();

            try {
                action.accept(session);
                transaction.commit();
                log.info("{}: {} — транзакция подтверждена", operation, entityClass.getSimpleName());
            } catch (RuntimeException exception) {
                if (transaction.isActive()) {
                    transaction.rollback();
                    log.debug("Транзакция отменена: {} / {}", operation, entityClass.getSimpleName());
                }

                throw exception;
            }
        } catch (RuntimeException exception) {
            log.error("Ошибка транзакции: " + operation + " / " + entityClass.getSimpleName(), exception);
            throw exception;
        }
    }
}