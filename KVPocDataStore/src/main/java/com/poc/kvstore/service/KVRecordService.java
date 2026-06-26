package com.poc.kvstore.service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.poc.kvstore.model.KVRecord;
import com.poc.kvstore.model.KVRecordId;
import com.poc.kvstore.repository.KVRecordRepository;

@Service
public class KVRecordService {

	private final KVRecordRepository repository;

	public KVRecordService(KVRecordRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public Optional<KVRecord> get(String primaryKey, String sortKey) {
		return repository.findById(new KVRecordId(primaryKey, sortKey)).filter(record -> !record.isExpired());
	}

	@Transactional(readOnly = true)
	public List<KVRecord> getByPrimaryKey(String primaryKey) {
		return repository.findByIdPrimaryKey(primaryKey).stream().filter(record -> !record.isExpired()).toList();
	}

	@Transactional
	public boolean put(String primaryKey, String sortKey, String value, Long ttlSeconds, Long expectedVersion) {
		LocalDateTime expireAt = ttlSeconds != null ? LocalDateTime.now(ZoneOffset.UTC).plusSeconds(ttlSeconds) : null;

		int affectedRowCount = repository.upsert(primaryKey, sortKey, value, expireAt, expectedVersion);

		return affectedRowCount > 0;
	}

	@Transactional
	public boolean delete(String primaryKey, String sortKey, Long version) {
		return repository.deleteIfVersionMatch(primaryKey, sortKey, version) > 0;
	}

	@Transactional
	public boolean deleteByPrimaryKey(String primaryKey) {
		List<KVRecordId> records = repository.findByIdPrimaryKey(primaryKey).stream().map(kv -> kv.getId()).toList();
		if (records.isEmpty()) {
			return false;
		}
		repository.deleteAllById(records);

		return true;
	}

}
