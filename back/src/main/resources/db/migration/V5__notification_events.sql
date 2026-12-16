CREATE TABLE notification_events (

                                     event_key VARCHAR(100) NOT NULL,

                                     event_type VARCHAR(30) NOT NULL,

                                     concert_id INT NOT NULL,

                                     ticket_sale_id INT NULL,

                                     due_at DATETIME NOT NULL,

                                     processed BOOLEAN NOT NULL DEFAULT FALSE,

                                     PRIMARY KEY (event_key),

                                     INDEX idx_notification_events_due (
        processed,
        due_at
    )

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;