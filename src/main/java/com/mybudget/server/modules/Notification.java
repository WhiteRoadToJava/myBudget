package com.mybudget.server.modules;

import com.mybudget.server.modules.enums.NotificationType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

// One notification for one user. Only the type and its values are kept, not the text.
// key = user + type + subject + day, unique: the same thing is told once a day at most.
// Deleted by MongoDB 90 days after createdAt (TTL index in MongoIndexInitializer).
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "notifications")
public class Notification {
    @Id
    private String id;
    private String userId;
    private NotificationType type;
    private Map<String, String> params = new HashMap<>();
    // the app page to open, e.g. /user/schedule
    private String link;
    private String key;
    private boolean read;
    private LocalDateTime createdAt;
}