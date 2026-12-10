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
import io.dockstore.webservice.core.database.VersionFileType;
import io.dropwizard.hibernate.AbstractDAO;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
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
     * @return a map from version id to the types of the version's source files; a version with no source files is absent
     */
    public Map<Long, List<FileType>> findFileTypesByEntryIds(Collection<Long> entryIds) {
        if (entryIds.isEmpty()) {
            return Map.of();
        }
        final List<VersionFileType> rows = currentSession().createNamedQuery("io.dockstore.webservice.core.SourceFile.findFileTypesByEntryIds", VersionFileType.class)
            .setParameterList("entryIds", entryIds).list();
        // Mimic Version.getSourceFiles(), which is sorted by absolute path and retains only one of the source files that share an absolute path.
        // The rows are ordered by source file id, so the oldest of the source files that share an absolute path is retained.
        final Map<Long, SortedMap<String, FileType>> versionIdToPathToType = new HashMap<>();
        for (VersionFileType row : rows) {
            versionIdToPathToType.computeIfAbsent(row.versionId(), id -> new TreeMap<>()).putIfAbsent(row.absolutePath(), row.type());
        }
        final Map<Long, List<FileType>> versionIdToFileTypes = new HashMap<>();
        versionIdToPathToType.forEach((versionId, pathToType) -> versionIdToFileTypes.put(versionId, new ArrayList<>(pathToType.values())));
        return versionIdToFileTypes;
    }
}
