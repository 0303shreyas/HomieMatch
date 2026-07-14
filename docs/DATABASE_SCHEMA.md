# Database Schema

HomieMatch AI uses PostgreSQL. Tables are created/updated automatically by
Hibernate (`spring.jpa.hibernate.ddl-auto=update`) from the JPA entities in
`backend/src/main/java/com/homiematch/entity`, so there are no hand-written
migration scripts to run — just create an empty database and start the app.

## Entity-relationship diagram

```mermaid
erDiagram
    USERS ||--o| TENANT_PROFILES : "has (if TENANT)"
    USERS ||--o| OWNER_PROFILES  : "has (if OWNER)"
    USERS ||--o{ REFRESH_TOKENS  : "issues"
    USERS ||--o{ LISTINGS        : "owns (OWNER)"
    USERS ||--o{ INTERESTS       : "sends (TENANT)"
    USERS ||--o{ INTERESTS       : "receives (OWNER)"
    USERS ||--o{ CHAT_MESSAGES   : "sends"
    USERS ||--o{ NOTIFICATIONS   : "receives"
    USERS ||--o{ SAVED_LISTINGS  : "saves (TENANT)"
    USERS ||--o{ RECENTLY_VIEWED : "views (TENANT)"
    USERS ||--o{ COMPATIBILITY_SCORES : "scored against (TENANT)"
    USERS ||--o{ ACTIVITY_LOGS   : "performs"

    LISTINGS ||--o{ LISTING_IMAGES : "has"
    LISTINGS ||--o{ INTERESTS : "receives"
    LISTINGS ||--o{ COMPATIBILITY_SCORES : "scored for"
    LISTINGS ||--o{ SAVED_LISTINGS : "saved as"
    LISTINGS ||--o{ RECENTLY_VIEWED : "viewed as"

    INTERESTS ||--o{ CHAT_MESSAGES : "conversation thread"

    USERS {
        uuid id PK
        string fullName
        string email UK
        string passwordHash
        string phoneNumber
        string role
        boolean enabled
        boolean deleted
        timestamp createdAt
        timestamp updatedAt
    }
    TENANT_PROFILES {
        uuid id PK
        uuid user_id FK
        string occupation
        string bio
        string preferredLocation
        numeric budgetMin
        numeric budgetMax
        date preferredMoveInDate
    }
    OWNER_PROFILES {
        uuid id PK
        uuid user_id FK
        string bio
    }
    LISTINGS {
        uuid id PK
        uuid owner_id FK
        string title
        string description
        numeric monthlyRent
        numeric securityDeposit
        string city
        string area
        string fullAddress
        date availableFrom
        string roomType
        string furnishingStatus
        string preferredTenantGender
        int maxOccupancy
        string status
        long viewCount
        boolean deleted
        timestamp createdAt
        timestamp updatedAt
    }
    LISTING_IMAGES {
        uuid id PK
        uuid listing_id FK
        string imageUrl
        int sortOrder
    }
    COMPATIBILITY_SCORES {
        uuid id PK
        uuid tenant_id FK
        uuid listing_id FK
        int score
        string explanation
        string matchCategory
        string engineUsed
        timestamp tenantProfileVersion
        timestamp listingVersion
    }
    INTERESTS {
        uuid id PK
        uuid tenant_id FK
        uuid listing_id FK
        uuid owner_id FK
        string status
        int compatibilityScoreSnapshot
        timestamp createdAt
    }
    CHAT_MESSAGES {
        uuid id PK
        uuid interest_id FK
        uuid sender_id FK
        string content
        timestamp sentAt
        timestamp readAt
    }
    NOTIFICATIONS {
        uuid id PK
        uuid recipient_id FK
        string type
        string title
        string message
        boolean isRead
        timestamp createdAt
    }
    EMAIL_LOGS {
        uuid id PK
        string recipientEmail
        string subject
        string status
        timestamp sentAt
    }
    ACTIVITY_LOGS {
        uuid id PK
        uuid actor_id FK
        string eventType
        string description
        timestamp createdAt
    }
    SAVED_LISTINGS {
        uuid id PK
        uuid tenant_id FK
        uuid listing_id FK
        timestamp savedAt
    }
    RECENTLY_VIEWED {
        uuid id PK
        uuid tenant_id FK
        uuid listing_id FK
        timestamp viewedAt
    }
```

## Notes on key design decisions

- **`compatibility_scores` is a cache, not a transient calculation.** It's
  keyed uniquely on `(tenant_id, listing_id)` and stores `tenantProfileVersion`
  / `listingVersion` snapshots (the source rows' `updatedAt` at the time of
  scoring). A score is only regenerated when either source has changed since,
  which is exactly the assignment's "store the score and explanation... not
  recomputed on every request" requirement.
- **Chat is keyed by `interest_id`, not a separate conversation table.** Since
  chat only unlocks after an `Interest` reaches `ACCEPTED`, the interest *is*
  the conversation - one fewer join, and "who can talk to whom" is enforced
  by the same row that already encodes the tenant/owner/listing relationship.
- **Soft deletes** on `users` and `listings` (`deleted` boolean) let admins
  remove/restore without losing referential integrity for existing chat
  history, interests, or activity logs.
- **`refresh_tokens`** stores only a SHA-256 hash of the opaque refresh token,
  never the raw value, so a database leak alone can't be used to mint new
  sessions.
