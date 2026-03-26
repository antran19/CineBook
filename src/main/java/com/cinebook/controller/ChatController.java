package com.cinebook.controller;

import com.cinebook.model.entity.ChatMessage;
import com.cinebook.repository.ChatMessageRepository;
import com.cinebook.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * ChatController — Trang chat hỗ trợ cho User và Staff
 */
@Controller
@Slf4j
public class ChatController {

    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;

    public ChatController(ChatMessageRepository chatMessageRepository, UserRepository userRepository) {
        this.chatMessageRepository = chatMessageRepository;
        this.userRepository = userRepository;
    }

    /**
     * Trang chat cho User — popup chat nhỏ ở góc phải
     */
    @GetMapping("/chat/support")
    public String userChatPage(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        var user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        String roomId = "chat_" + user.getId();
        List<ChatMessage> history = chatMessageRepository.findByRoomIdOrderBySentAtAsc(roomId);

        model.addAttribute("roomId", roomId);
        model.addAttribute("user", user);
        model.addAttribute("chatHistory", history);
        return "chat/user-chat";
    }

    /**
     * Trang chat dành cho Staff — danh sách phòng chat + cửa sổ chat
     */
    @GetMapping("/staff/chat")
    public String staffChatPage(Model model) {
        List<String> roomIds = chatMessageRepository.findDistinctRoomIds();
        model.addAttribute("roomIds", roomIds);
        return "chat/staff-chat";
    }

    /**
     * API: Lấy lịch sử chat của 1 phòng
     */
    @GetMapping("/api/chat/history/{roomId}")
    @ResponseBody
    public List<Map<String, Object>> getChatHistory(@PathVariable String roomId) {
        List<ChatMessage> messages = chatMessageRepository.findByRoomIdOrderBySentAtAsc(roomId);
        return messages.stream().map(m -> Map.<String, Object>of(
                "senderName", m.getSenderName(),
                "senderRole", m.getSenderRole(),
                "content", m.getContent(),
                "sentAt", m.getSentAt() != null ? m.getSentAt().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) : ""
        )).toList();
    }

    /**
     * API: Lấy thông tin chat của user hiện tại (cho floating widget)
     */
    @GetMapping("/api/chat/me")
    @ResponseBody
    public java.util.Map<String, Object> getChatUserInfo(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return java.util.Map.of("authenticated", false);
        }
        var user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return java.util.Map.of(
                "authenticated", true,
                "roomId", "chat_" + user.getId(),
                "senderName", user.getFullName(),
                "senderRole", user.getRole().name(),
                "userId", user.getId()
        );
    }
}
