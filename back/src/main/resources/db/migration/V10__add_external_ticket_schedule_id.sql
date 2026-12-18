ALTER TABLE ticket_sales ADD COLUMN external_schedule_id VARCHAR(100);

ALTER TABLE ticket_sales
    ADD CONSTRAINT uq_ticket_sale_source_schedule
        UNIQUE (concert_id, vendor, external_schedule_id);