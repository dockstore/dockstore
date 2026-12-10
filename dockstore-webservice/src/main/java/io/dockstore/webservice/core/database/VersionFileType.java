package io.dockstore.webservice.core.database;

import io.dockstore.common.DescriptorLanguage.FileType;

/**
 * JPA convenience for returning the type of a version's source file, without loading the source file.
 * @param versionId id of the version
 * @param absolutePath absolute path of the source file
 * @param type type of the source file
 */
public record VersionFileType(Long versionId, String absolutePath, FileType type) {

}
