package com.poc.kvstore.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.Version;

/**
 * JPA entity for the kv_records table.
 *
 * Composite PK : (primary_key, sort_key) via @EmbeddedId value : stored as a
 * raw JSONB string in Postgres expire_at : nullable — NULL means the record
 * never expires
 */
@Entity
@Table(name = "kv_records")
public class KVRecord {

	@EmbeddedId
	private KVRecordId id;

	/**
	 * Stored as JSONB in Postgres; treated as a plain String in Java. Use
	 * columnDefinition so Hibernate doesn't try to map it as TEXT.
	 */
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "value", nullable = false, columnDefinition = "jsonb")
	private String value;

	@Column(name = "expire_at", nullable = true)
	private LocalDateTime expireAt;

	@Version
	@Column(name = "version", nullable = false)
	private Long version = 0L;

	public KVRecord() {
	}

	public KVRecord(KVRecordId id, String value, LocalDateTime expireAt) {
		this.id = id;
		this.value = value;
		this.expireAt = expireAt;
	}

	public String getPrimaryKey() {
		return id != null ? id.getPrimaryKey() : null;
	}

	public String getSortKey() {
		return id != null ? id.getSortKey() : null;
	}

	public KVRecordId getId() {
		return id;
	}

	public void setId(KVRecordId id) {
		this.id = id;
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
	}

	public LocalDateTime getExpireAt() {
		return expireAt;
	}

	public void setExpireAt(LocalDateTime expireAt) {
		this.expireAt = expireAt;
	}

	public boolean isExpired() {
		return expireAt != null && LocalDateTime.now(ZoneOffset.UTC).isAfter(expireAt);
	}

	public Long getVersion() {
		return version;
	}

	public void setVersion(Long version) {
		this.version = version;
	}

	@Override
	public String toString() {
		return "KVRecord{" + "primaryKey='" + getPrimaryKey() + '\'' + ", sortKey='" + getSortKey() + '\'' + ", value='"
				+ value + '\'' + ", expireAt=" + expireAt + '}';
	}
}
