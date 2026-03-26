package com.cinebook.repository;

import com.cinebook.model.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** Lấy lịch sử chat theo phòng */
    List<ChatMessage> findByRoomIdOrderBySentAtAsc(String roomId);

    /** Lấy 50 tin nhắn gần nhất theo phòng */
    List<ChatMessage> findTop50ByRoomIdOrderBySentAtDesc(String roomId);

    /** Lấy danh sách phòng chat duy nhất (cho staff xem) */
    @Query("SELECT DISTINCT c.roomId FROM ChatMessage c ORDER BY c.roomId")
    List<String> findDistinctRoomIds();
}
