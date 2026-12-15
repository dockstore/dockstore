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
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

public class SharedStringDAO extends AbstractDAO<SharedString> {

    /**
     * For each Session, the SharedStrings that were found or created in it, by hash.  A lookup query does
     * not see the SharedStrings that the Session has created but not yet flushed, and this lets us reuse them.
     */
    private static final Map<Session, Map<String, SharedString>> SESSION_TO_HASH_TO_SHARED_STRING = Collections.synchronizedMap(new WeakHashMap<>());

    public SharedStringDAO(SessionFactory sessionFactory) {
        super(sessionFactory);
    }

    public SharedString findById(Long id) {
        return get(id);
    }

    /**
     * Find a persistent SharedString with the specified content.
     */
    public Optional<SharedString> findByContent(String content) {
        return findByContent(currentSession(), content);
    }

    private static Optional<SharedString> findByContent(Session session, String content) {
        // This method can be called while the session is saving or flushing, so the query must not trigger a flush.
        return session.createNamedQuery("io.dockstore.webservice.core.SharedString.findByContent", SharedString.class)
            .setParameter("sha256", SharedString.sha256(content))
            .setParameter("content", content)
            .setMaxResults(1)
            .setHibernateFlushMode(FlushMode.MANUAL)
            .uniqueResultOptional();
    }

    /**
     * Find a persistent SharedString with the specified content, creating it if none exists.
     */
    public SharedString findOrCreate(String content) {
        return findOrCreate(currentSession(), content);
    }

    public static SharedString findOrCreate(Session session, String content) {
        String sha256 = SharedString.sha256(content);
        Map<String, SharedString> hashToSharedString = SESSION_TO_HASH_TO_SHARED_STRING.computeIfAbsent(session, s -> new HashMap<>());
        SharedString known = hashToSharedString.get(sha256);
        // Confirm that the Session still contains the SharedString, because the Session may have been cleared.
        if (known != null && known.getContent().equals(content) && session.contains(known)) {
            return known;
        }
        SharedString sharedString = findByContent(session, content).orElseGet(() -> {
            SharedString created = new SharedString(content);
            session.persist(created);
            return created;
        });
        hashToSharedString.put(sha256, sharedString);
        return sharedString;
    }

    /**
     * Find the persistent equivalent of the specified SharedString, creating it if none exists.
     * @return the specified SharedString if it is null or already persistent in the session,
     *     otherwise a persistent SharedString with the same content
     */
    public static SharedString resolve(Session session, SharedString sharedString) {
        if (sharedString == null || session.contains(sharedString)) {
            return sharedString;
        }
        return findOrCreate(session, sharedString.getContent());
    }
}
