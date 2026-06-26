package com.poc.kvstore.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.poc.kvstore.model.KVRecord;
import com.poc.kvstore.service.KVRecordService;

import tools.jackson.databind.ObjectMapper;

/**
 * REST controller exposing the KV store operations.
 *
 * GET /api/kv/{primaryKey} → all records for a primary key GET
 * /api/kv/{primaryKey}/{sortKey} → single record PUT /api/kv → upsert a record
 * (body: JSON) DELETE /api/kv/{primaryKey}/{sortKey} → delete a record
 */
@RestController
@RequestMapping("/api/kv")
public class KVRecordController {

	private final KVRecordService service;
	private final ObjectMapper mapper = new ObjectMapper();

	public KVRecordController(KVRecordService service) {
		this.service = service;
	}

	@GetMapping("/{primaryKey}")
	public ResponseEntity<List<KVRecord>> getByPrimaryKey(@PathVariable String primaryKey) {
		List<KVRecord> records = service.getByPrimaryKey(primaryKey);
		return records.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(records);
	}

	@GetMapping("/{primaryKey}/{sortKey}")
	public ResponseEntity<KVRecord> get(@PathVariable String primaryKey, @PathVariable String sortKey) {
		return service.get(primaryKey, sortKey).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
	}

	/**
	 * Request body (JSON): { "primaryKey": "user#123", "sortKey": "profile",
	 * "value": { ...any valid JSON object or array... }, "ttlSeconds": 3600 //
	 * optional — omit or set null for no expiry }
	 */
	@PutMapping
	public ResponseEntity<Void> put(@RequestBody Map<String, Object> body) {
		String primaryKey = (String) body.get("primaryKey");
		String sortKey = (String) body.get("sortKey");
		Object valueObj = body.get("value");
		Long ttl = body.get("ttlSeconds") != null ? Long.parseLong(body.get("ttlSeconds").toString()) : null;
		//handle nil version
		Long expectedVersion = body.get("version") != null ? Long.parseLong(body.get("version").toString()) : -1L;

		if (primaryKey == null || valueObj == null) {
			return ResponseEntity.badRequest().build();
		}

		String valueJson = valueObj instanceof String ? (String) valueObj : mapper.writeValueAsString(valueObj);

		return service.put(primaryKey, sortKey, valueJson, ttl, expectedVersion) 
				? ResponseEntity.accepted().build()
				: ResponseEntity.status(HttpStatus.CONFLICT).build();
	}

	@DeleteMapping("/{primaryKey}/{sortKey}")
	public ResponseEntity<Void> delete(@PathVariable String primaryKey, @PathVariable String sortKey,
			@RequestParam Long version) {

		return service.delete(primaryKey, sortKey, version) ? ResponseEntity.noContent().build()
				: ResponseEntity.status(HttpStatus.CONFLICT).build();
	}

	@DeleteMapping("/{primaryKey}")
	public ResponseEntity<Void> delete(@PathVariable String primaryKey) {

		return service.deleteByPrimaryKey(primaryKey) ? ResponseEntity.noContent().build()
				: ResponseEntity.notFound().build();
	}
}
