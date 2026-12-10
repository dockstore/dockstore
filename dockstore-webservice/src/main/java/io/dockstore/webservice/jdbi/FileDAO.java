/*
 *    Copyright 2017 OICR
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

import io.dockstore.common.DescriptorLanguage.FileType;
import io.dockstore.webservice.core.SourceFile;
import io.dropwizard.hibernate.AbstractDAO;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.hibernate.SessionFactory;

/**
 * @author xliu
 */
public class FileDAO extends AbstractDAO<SourceFile> {
    public FileDAO(SessionFactory sessionFactory) {
        super(sessionFactory);
    }

    public SourceFile findById(Long id) {
        return get(id);
    }

    public long create(SourceFile file) {
        return persist(file).getId();
    }

    public List<SourceFile> findSourceFilesByVersion(Long versionId) {
        return list(namedTypedQuery("io.dockstore.webservice.core.SourceFile.findSourceFilesForVersion").setParameter("versionId", versionId));
    }

    /**
     * Find the types of the source files of each version of the specified entries, without loading the source files and their content.
     * Like Version.getSourceFiles(), the result is ordered by absolute path and includes only one of the source files that share an absolute path.
     * @return a map from version id to the types of the version's source files; a version with no source files is absent
     */
    public Map<Long, List<FileType>> findFileTypesByEntryIds(Collection<Long> entryIds) {
        final Map<Long, List<FileType>> versionIdToFileTypes = new HashMap<>();
        if (entryIds.isEmpty()) {
            return versionIdToFileTypes;
        }
        final int versionIdIndex = 0;
        final int typeIndex = 1;
        final int absolutePathIndex = 2;
        final int idIndex = 3;
        final List<Object[]> rows = currentSession().createNamedQuery("io.dockstore.webservice.core.SourceFile.findFileTypesByEntryIds", Object[].class)
            .setParameterList("entryIds", entryIds).list();
        // Version.getSourceFiles() is a sorted set, ordered by absolute path, which retains only one of the files that share an absolute path
        final Comparator<Object[]> byAbsolutePath = Comparator.comparing(row -> (String)row[absolutePathIndex], Comparator.nullsFirst(Comparator.naturalOrder()));
        rows.sort(byAbsolutePath.thenComparing(row -> (Long)row[idIndex]));
        final Set<List<Object>> seen = new HashSet<>();
        for (Object[] row : rows) {
            if (seen.add(Arrays.asList(row[versionIdIndex], row[absolutePathIndex]))) {
                versionIdToFileTypes.computeIfAbsent((Long)row[versionIdIndex], id -> new ArrayList<>()).add((FileType)row[typeIndex]);
            }
        }
        return versionIdToFileTypes;
    }
}
