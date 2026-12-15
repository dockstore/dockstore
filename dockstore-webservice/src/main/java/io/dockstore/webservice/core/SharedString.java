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

package io.dockstore.webservice.core;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.google.common.hash.Hashing;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Immutable;

/**
 * An immutable string that is stored in its own table, so that many entities can reference the same row
 * instead of each storing its own copy.
 *
 * <p>A SharedString created via the constructor or {@link #of} is transient.  When an entity that references
 * it is saved, the transient SharedString is automatically replaced with an existing SharedString that has
 * the same content, if there is one, see {@link io.dockstore.webservice.jdbi.SharedStringIntegrator}.
 * The replacement is best-effort: the database may contain multiple SharedStrings with the same content.
 */
@Entity
@Table(name = "sharedstring", indexes = @Index(name = "sharedstring_sha256_index", columnList = "sha256"))
@NamedQuery(name = "io.dockstore.webservice.core.SharedString.findByContent", query = "SELECT s FROM SharedString s WHERE s.sha256 = :sha256 AND s.content = :content ORDER BY s.id")
@Immutable
@BatchSize(size = SharedString.BATCH_SIZE)
public class SharedString {

    public static final int BATCH_SIZE = 25;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sharedstring_id_seq")
    @SequenceGenerator(name = "sharedstring_id_seq", sequenceName = "sharedstring_id_seq", allocationSize = 1)
    private long id;

    @Column(nullable = false, updatable = false, columnDefinition = "TEXT")
    private String sha256;

    @Column(nullable = false, updatable = false, columnDefinition = "TEXT")
    private String content;

    protected SharedString() {
        // Required by Hibernate.
    }

    public SharedString(String content) {
        this.content = Objects.requireNonNull(content);
        this.sha256 = sha256(content);
    }

    /**
     * Create a transient SharedString with the specified content.
     * @return the new SharedString, or null if the content is null
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static SharedString of(String content) {
        return content == null ? null : new SharedString(content);
    }

    /**
     * Get the content of the specified SharedString.
     * @return the content, or null if the SharedString is null
     */
    public static String contentOf(SharedString sharedString) {
        return sharedString == null ? null : sharedString.getContent();
    }

    /**
     * Calculate the lowercase hex SHA-256 digest of the UTF-8 representation of the specified string.
     */
    public static String sha256(String content) {
        return Hashing.sha256().hashString(content, StandardCharsets.UTF_8).toString();
    }

    public long getId() {
        return id;
    }

    public String getSha256() {
        return sha256;
    }

    @JsonValue
    public String getContent() {
        return content;
    }

    @Override
    public String toString() {
        return content;
    }
}
