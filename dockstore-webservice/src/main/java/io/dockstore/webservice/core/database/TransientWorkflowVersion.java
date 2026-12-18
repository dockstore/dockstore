package io.dockstore.webservice.core.database;

import io.dockstore.webservice.core.WorkflowVersion;

/**
 * A lightweight, read-only stand-in for a workflow version, which contains only the information that a TRS tool listing needs.
 * This class is intentionally not a JPA entity (it has no @Entity annotation and is not registered with Hibernate), so
 * that an attempt to persist an instance, either directly or via a cascade, fails, rather than overwriting the full version
 * in the database with partial information.
 *
 * <p>Why this class exists: the code that consumes these versions operates on WorkflowVersion, so the simplest approach
 * would be to create a detached WorkflowVersion and pass it along. However, a detached WorkflowVersion is still an entity,
 * and if someone later accidentally attached it to a managed object (for example, by adding it to a managed workflow's
 * versions), it could be silently persisted. Subclassing WorkflowVersion keeps this class compatible with the consuming
 * code, and not being an entity guarantees that it can never be persisted.
 *
 * <p>This class is a safeguard, not an essential part of the design: it could be removed and replaced with a detached
 * WorkflowVersion, at the cost of losing that guarantee.
 */
public class TransientWorkflowVersion extends WorkflowVersion {

    public TransientWorkflowVersion(TrsVersionSummary summary) {
        super(summary);
    }
}
