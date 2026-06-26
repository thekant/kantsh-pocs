package com.poc.kvstore.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

/**
 * Composite primary key: (primary_key, sort_key). Embedded directly into
 * KVRecord via @EmbeddedId.
 */
@Embeddable
public class KVRecordId implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String DEFAULT_SORT_KEY = "DEFAULT";

	@Column(name = "primary_key", length = 50, nullable = false)
	private String primaryKey;

	@Column(name = "sort_key", length = 50, nullable = false)
	private String sortKey = DEFAULT_SORT_KEY;

	public KVRecordId() {
	}

	public KVRecordId(String primaryKey, String sortKey) {
		this.primaryKey = primaryKey;
		this.sortKey = (sortKey == null || sortKey.trim().isEmpty()) ? DEFAULT_SORT_KEY : sortKey;
	}

	public String getPrimaryKey() {
		return primaryKey;
	}

	public void setPrimaryKey(String primaryKey) {
		this.primaryKey = primaryKey;
	}

	public String getSortKey() {
		return sortKey;
	}

	public void setSortKey(String sortKey) {
		this.sortKey = sortKey;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (!(o instanceof KVRecordId that))
			return false;
		return Objects.equals(primaryKey, that.primaryKey) && Objects.equals(sortKey, that.sortKey);
	}

	@Override
	public int hashCode() {
		return Objects.hash(primaryKey, sortKey);
	}
}
