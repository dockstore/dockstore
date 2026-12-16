/*
 *    Copyright 2026 OICR and UCSC
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package io.dockstore.webservice.jdbi;

import io.dockstore.webservice.core.SharedString;
import io.dropwizard.hibernate.AbstractDAO;
import java.util.Optional;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.StatelessSession;

public class SharedStringDAO extends AbstractDAO<SharedString> {

    public SharedStringDAO(SessionFactory sessionFactory) {
        super(sessionFactory);
    }

    public SharedString findById(Long id) {
        return get(id);
    }

    private static Optional<SharedString> findByValue(StatelessSession statelessSession, String value) {
        return statelessSession.createNamedQuery("io.dockstore.webservice.core.SharedString.findByValue", SharedString.class)
            .setParameter("sha256", SharedString.sha256(value))
            .setParameter("value", value)
            .setMaxResults(1)
            .uniqueResultOptional();
    }

    /**
     * Find a persistent SharedString with the specified value, creating it if none exists.
     * The lookup and insert run immediately on the current session's connection, without flushing the session,
     * so the returned SharedString exists in the current transaction, even if the session is subsequently cleared.
     * The returned SharedString is detached, and can be referenced by an entity that is saved in the current
     * transaction, or in a later transaction, if the current transaction commits.
     */
    private SharedString findOrCreate(String value) {
        Session session = currentSession();
        return session.doReturningWork(connection -> {
            try (StatelessSession statelessSession = session.getSessionFactory().withStatelessOptions().connection(connection).openStatelessSession()) {
                return findByValue(statelessSession, value).orElseGet(() -> {
                    SharedString created = new SharedString(value);
                    statelessSession.insert(created);
                    return created;
                });
            }
        });
    }

    /**
     * Resolve the specified SharedString to a persistent SharedString with the same value.
     * @return the specified SharedString if it is null or already persistent, otherwise a persistent
     *     SharedString with the same value, which is created if none exists
     */
    public SharedString resolve(SharedString sharedString) {
        if (sharedString == null || sharedString.getId() != 0) {
            return sharedString;
        }
        return findOrCreate(sharedString.getValue());
    }
}
