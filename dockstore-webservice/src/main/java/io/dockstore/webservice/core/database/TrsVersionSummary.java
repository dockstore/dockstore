package io.dockstore.webservice.core.database;

import java.util.Date;
import java.util.List;

/**
 * JPA convenience for returning the fields of a workflow version that a TRS tool listing needs, without loading the version,
 * its metadata (particularly the description, which can be large), and its many associations.
 */
public record TrsVersionSummary(Long entryId, Long versionId, String name, String reference, Date lastModified, Boolean frozen, Boolean hidden,
    Boolean verified, String verifiedSource, List<String> descriptorTypeVersions) {

}
