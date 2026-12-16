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

package io.dockstore.webservice.helpers;

import io.dockstore.webservice.core.SharedString;
import io.dockstore.webservice.jdbi.SharedStringDAO;
import org.hibernate.SessionFactory;

public final class SharedStringHelper {

    private static SharedStringDAO sharedStringDAO;

    private SharedStringHelper() {
    }

    public static void init(SessionFactory sessionFactory) {
        sharedStringDAO = new SharedStringDAO(sessionFactory);
    }

    /**
     * Resolve the specified SharedString to a persistent SharedString with the same value,
     * see {@link SharedStringDAO#resolve}.
     */
    public static SharedString resolve(SharedString sharedString) {
        if (sharedStringDAO == null) {
            throw new IllegalStateException("SharedStringHelper has not been initialized");
        }
        return sharedStringDAO.resolve(sharedString);
    }
}
