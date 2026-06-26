package com.poc.kvstore.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.poc.kvstore.model.KVRecord;
import com.poc.kvstore.model.KVRecordId;

@Repository
public interface KVRecordRepository extends JpaRepository<KVRecord, KVRecordId> {

    // All records for a given primary key (across all sort keys)
    List<KVRecord> findByIdPrimaryKey(String primaryKey);
    
//    @Query(value = "INSERT INTO kv_records (primary_key, sort_key, value, expire_at, version)\n"
//    		+ "VALUES (:pk, :sk, CAST(:value AS jsonb), :expireAt, 1)\n"
//    		+ "ON CONFLICT (primary_key, sort_key)\n"
//    		+ "DO UPDATE SET \n"
//    		+ "    value = CASE WHEN kv_records.version = :expectedVersion THEN CAST(:value AS jsonb) ELSE kv_records.value END,\n"
//    		+ "    expire_at = CASE WHEN kv_records.version = :expectedVersion THEN :expireAt ELSE kv_records.expire_at END,\n"
//    		+ "    version = CASE WHEN kv_records.version = :expectedVersion THEN kv_records.version + 1 ELSE kv_records.version END\n"
//    		+ "RETURNING version", nativeQuery = true)
//    Long upsert(@Param("pk") String pk,
//                @Param("sk") String sk,
//                @Param("value") String value,
//                @Param("expireAt") LocalDateTime expireAt,
//                @Param("expectedVersion") Long expectedVersion);
    
    
    @Query(value = """
            INSERT INTO kv_records (primary_key, sort_key, value, expire_at, version)
            VALUES (:pk, :sk, CAST(:value AS jsonb), :expireAt, 1)
            ON CONFLICT (primary_key, sort_key)
            DO UPDATE SET
                value     = CAST(:value AS jsonb),
                expire_at = :expireAt,
                version   = kv_records.version + 1
            WHERE kv_records.version = :expectedVersion
            """, nativeQuery = true)
    @Modifying
    Integer upsert(@Param("pk") String pk,
                   @Param("sk") String sk,
                   @Param("value") String value,
                   @Param("expireAt") LocalDateTime expireAt,
                   @Param("expectedVersion") Long expectedVersion);

    
    @Modifying
    @Query(value = """
            DELETE FROM kv_records 
            WHERE primary_key = :pk 
            AND sort_key = :sk 
            AND version = :version
            """, nativeQuery = true)
    int deleteIfVersionMatch(@Param("pk") String pk, 
                             @Param("sk") String sk, 
                             @Param("version") Long version);
}
