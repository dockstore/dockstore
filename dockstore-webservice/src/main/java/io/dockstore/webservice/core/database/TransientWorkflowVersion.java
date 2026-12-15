package io.dockstore.webservice.core.database;

import io.dockstore.webservice.core.WorkflowVersion;

/**
 * A lightweight, read-only stand-in for a workflow version, which contains only the information that a TRS tool listing needs.
 * This class is intentionally not a JPA entity (it has no @Entity annotation and is not registered with Hibernate), so
 * that an attempt to persist an instance, either directly or via a cascade, fails, rather than overwriting the full version
 * in the database with partial information.
 */
public class TransientWorkflowVersion extends WorkflowVersion {

    public TransientWorkflowVersion(TrsVersionSummary summary) {
        super(summary);
    }
}
