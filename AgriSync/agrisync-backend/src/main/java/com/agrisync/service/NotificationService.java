package com.agrisync.service;

import com.agrisync.dto.Dto.NotificationDto;
import com.agrisync.entity.Notification;
import com.agrisync.entity.User;
import com.agrisync.exception.ForbiddenException;
import com.agrisync.exception.ResourceNotFoundException;
import com.agrisync.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void notify(User user, String title, String message, String eventType, String refType, Long refId) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setEventType(eventType);
        n.setReferenceType(refType);
        n.setReferenceId(refId);
        repository.save(n);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> listForUser(Long userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(n -> new NotificationDto(n.getId(), n.getTitle(), n.getMessage(), n.getEventType(),
                        n.getReferenceType(), n.getReferenceId(), n.isRead(), n.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return repository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationDto markRead(Long id, Long currentUserId) {
        Notification n = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!n.getUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("Cannot update another user's notification.");
        }
        n.setRead(true);
        n.setReadAt(Instant.now());
        repository.save(n);
        return new NotificationDto(n.getId(), n.getTitle(), n.getMessage(), n.getEventType(),
                n.getReferenceType(), n.getReferenceId(), n.isRead(), n.getCreatedAt());
    }

    @Transactional
    public void markAllRead(Long userId) {
        Instant now = Instant.now();
        List<Notification> items = repository.findByUserIdOrderByCreatedAtDesc(userId);
        for (Notification n : items) {
            if (!n.isRead()) {
                n.setRead(true);
                n.setReadAt(now);
            }
        }
        repository.saveAll(items);
    }
}
