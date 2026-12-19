package org.project.spiti_valley.chat;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.JpaRepository;
public interface ChatMessageRepository extends JpaRepository<ChatMessage,Long>{ Page<ChatMessage> findByTripId(Long tripId, Pageable pageable); }
