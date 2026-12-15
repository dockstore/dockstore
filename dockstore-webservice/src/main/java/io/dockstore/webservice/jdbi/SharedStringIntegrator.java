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

import io.dockstore.webservice.core.SharedStringHolder;
import java.util.Map;
import org.hibernate.FlushMode;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.spi.BootstrapContext;
import org.hibernate.engine.spi.EntityEntry;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.engine.spi.Status;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.AutoFlushEvent;
import org.hibernate.event.spi.AutoFlushEventListener;
import org.hibernate.event.spi.EventSource;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.FlushEvent;
import org.hibernate.event.spi.FlushEventListener;
import org.hibernate.event.spi.PersistContext;
import org.hibernate.event.spi.PersistEvent;
import org.hibernate.event.spi.PersistEventListener;
import org.hibernate.event.spi.SaveOrUpdateEvent;
import org.hibernate.event.spi.SaveOrUpdateEventListener;
import org.hibernate.integrator.spi.Integrator;
import org.hibernate.service.spi.SessionFactoryServiceRegistry;

/**
 * Registers Hibernate listeners that replace the transient SharedStrings referenced by a
 * {@link SharedStringHolder} with persistent SharedStrings, reusing an existing SharedString where possible.
 * The replacement happens before the holder is saved, and for holders that are already persistent, before
 * the session is flushed.
 *
 * <p>Hibernate discovers this class via META-INF/services/org.hibernate.integrator.spi.Integrator
 */
// Dropwizard's AbstractDAO.persist() calls Session.saveOrUpdate(), so we must listen for the deprecated save/update events.
@SuppressWarnings("deprecation")
public class SharedStringIntegrator implements Integrator {

    @Override
    public void integrate(Metadata metadata, BootstrapContext bootstrapContext, SessionFactoryImplementor sessionFactory) {
        EventListenerRegistry registry = sessionFactory.getServiceRegistry().requireService(EventListenerRegistry.class);
        Listener listener = new Listener();
        registry.prependListeners(EventType.PERSIST, listener);
        registry.prependListeners(EventType.PERSIST_ONFLUSH, listener);
        registry.prependListeners(EventType.SAVE, listener);
        registry.prependListeners(EventType.UPDATE, listener);
        registry.prependListeners(EventType.SAVE_UPDATE, listener);
        registry.prependListeners(EventType.FLUSH, listener);
        registry.prependListeners(EventType.AUTO_FLUSH, listener);
    }

    @Override
    public void disintegrate(SessionFactoryImplementor sessionFactory, SessionFactoryServiceRegistry serviceRegistry) {
        // Nothing to clean up.
    }

    private static class Listener implements PersistEventListener, SaveOrUpdateEventListener, FlushEventListener, AutoFlushEventListener {

        @Override
        public void onPersist(PersistEvent event) {
            resolve(event.getSession(), event.getObject());
        }

        @Override
        public void onPersist(PersistEvent event, PersistContext createdAlready) {
            resolve(event.getSession(), event.getObject());
        }

        @Override
        public void onSaveOrUpdate(SaveOrUpdateEvent event) {
            resolve(event.getSession(), event.getObject());
        }

        @Override
        public void onFlush(FlushEvent event) {
            resolveManaged(event.getSession());
        }

        @Override
        public void onAutoFlush(AutoFlushEvent event) {
            // Hibernate fires this event before every query, even one that will not flush, such as the
            // FlushMode.MANUAL query in SharedStringDAO.  Resolving in response to that query would recurse forever.
            if (!event.getSession().getHibernateFlushMode().lessThan(FlushMode.AUTO)) {
                resolveManaged(event.getSession());
            }
        }

        private static void resolveManaged(EventSource session) {
            for (Map.Entry<Object, EntityEntry> entry: session.getPersistenceContextInternal().reentrantSafeEntityEntries()) {
                if (entry.getValue().getStatus() == Status.MANAGED) {
                    resolve(session, entry.getKey());
                }
            }
        }

        private static void resolve(EventSource session, Object entity) {
            if (entity instanceof SharedStringHolder holder) {
                holder.resolveSharedStrings(sharedString -> SharedStringDAO.resolve(session, sharedString));
            }
        }
    }
}
