-- J-POP ARCHIVE 조회 테스트 전용 가상 데이터 (26개 테이블)
-- 반드시 새로 생성한 로컬 jpop_archive_query_test DB에서 schema.sql 실행 후 1회 실행.
-- 운영/RDS 금지. 기존 데이터 삭제 없음. 명시 ID는 기존 조회 예시의 매개변수와 일치.
USE jpop_archive_query_test;
START TRANSACTION;
SET @d = CURDATE();
INSERT INTO members (id,email,nickname,password_hash,role,status,email_verified,created_at) VALUES
(1,'member1@example.invalid','테스트회원1','test-only','USER','ACTIVE',1,NOW()-INTERVAL 5 DAY),
(2,'member2@example.invalid','테스트회원2','test-only','USER','ACTIVE',1,NOW()-INTERVAL 4 DAY),
(2401,'member2401@example.invalid','테스트회원2401','test-only','USER','ACTIVE',1,NOW()-INTERVAL 3 DAY),
(13001,'member13001@example.invalid','알림테스트회원','test-only','USER','ACTIVE',1,NOW()-INTERVAL 2 DAY),
(9001,'admin@example.invalid','테스트관리자','test-only','ADMIN','ACTIVE',1,NOW()-INTERVAL 1 DAY);
INSERT INTO email_verification_tokens (member_id,token_hash,expires_at,used,invalidated,created_at) VALUES (1,SHA2('query-fixture',256),NOW()+INTERVAL 10 MINUTE,1,0,NOW());
INSERT INTO artists (artist_id,name,korean_name,aliases,country,begin_date,image_url) VALUES
('A001','Ado','아도',JSON_ARRAY('アド'),'JP','2020','https://example.invalid/a001.png'),
('A02401','YOASOBI','요아소비',JSON_ARRAY('ヨアソビ'),'JP','2019','https://example.invalid/a02401.png'),
('A02501','Test Artist','테스트 아티스트',JSON_ARRAY(),'JP','2021',NULL);
INSERT INTO favorites (member_id,artist_id,created_at) VALUES (1,'A001',NOW()),(2401,'A02401',NOW());
INSERT INTO albums (album_id,name,first_release_date,album_type,artist_credits) VALUES
('AL001','테스트 앨범 1','2025-01-01','ALBUM',JSON_ARRAY(JSON_OBJECT('artist',JSON_OBJECT('id','A001','name','Ado')))),
('AL002','테스트 앨범 2','2025-02-01','ALBUM',JSON_ARRAY(JSON_OBJECT('artist',JSON_OBJECT('id','A02501','name','Test Artist')))),
('AL003','테스트 싱글','2026-01-01','SINGLE',JSON_ARRAY(JSON_OBJECT('artist',JSON_OBJECT('id','A02501','name','Test Artist'))));
INSERT INTO songs (song_id,name,korean_name,duration_ms,first_release_date,artist_credits) VALUES
('S001','Lemon','레몬',240000,'2025-01-01',JSON_ARRAY(JSON_OBJECT('artist',JSON_OBJECT('id','A001','name','Ado')))),
('S002','Lemon Live','레몬 라이브',250000,'2025-01-01',JSON_ARRAY(JSON_OBJECT('artist',JSON_OBJECT('id','A001','name','Ado'))));
INSERT INTO album_releases (release_id,album_id,release_date,release_country) VALUES ('R001','AL001','2025-01-01','JP'),('R002','AL002','2025-02-01','JP');
INSERT INTO album_tracks (track_id,release_id,song_id,title,disc_no,track_position,track_number,duration_ms) VALUES ('T001','R001','S001','Lemon',1,1,'1',240000),('T002','R001',NULL,'미매칭 수록곡',1,2,'2',200000);
INSERT INTO search_assist_names (target_type,original_name,korean_name,search_name,alias_name) VALUES ('ARTIST','YOASOBI','요아소비','요아소비','ヨアソビ');
INSERT INTO concerts (concert_id,name,period_start,period_end,venue_name,status,protected_fields) VALUES
(5,'종료 공연',@d-INTERVAL 10 DAY,@d-INTERVAL 9 DAY,'테스트홀','COMPLETED',JSON_OBJECT()),
(10,'관심 아티스트 공연',@d+INTERVAL 2 DAY,@d+INTERVAL 2 DAY,'테스트홀','SCHEDULED',JSON_OBJECT()),
(11,'다른 아티스트 공연',@d+INTERVAL 3 DAY,@d+INTERVAL 3 DAY,'테스트홀','SCHEDULED',JSON_OBJECT()),
(12,'가장 가까운 비관심 공연',@d+INTERVAL 1 DAY,@d+INTERVAL 1 DAY,'테스트홀','SCHEDULED',JSON_OBJECT()),
(13,'취소 공연',@d+INTERVAL 4 DAY,@d+INTERVAL 4 DAY,'테스트홀','CANCELLED',JSON_OBJECT()),
(14,'미연계 공연',@d+INTERVAL 5 DAY,@d+INTERVAL 5 DAY,'테스트홀','SCHEDULED',JSON_OBJECT()),
(15,'다른 아티스트 종료 공연',@d-INTERVAL 5 DAY,@d-INTERVAL 5 DAY,'테스트홀','COMPLETED',JSON_OBJECT()),
(16,'부분 연계 공연',@d+INTERVAL 6 DAY,@d+INTERVAL 6 DAY,'테스트홀','SCHEDULED',JSON_OBJECT());
INSERT INTO concert_artists (concert_id,artist_id,artist_name,link_status) VALUES
(5,'A001','Ado','LINKED'),(10,'A001','Ado','LINKED'),(11,'A02401','YOASOBI','LINKED'),(12,'A02501','Test Artist','LINKED'),(13,'A001','Ado','LINKED'),(14,NULL,'미등록 아티스트','UNLINKED'),(15,'A02401','YOASOBI','LINKED'),(16,'A001','Ado','LINKED'),(16,NULL,'미등록 게스트','UNLINKED');
INSERT INTO concert_sessions (session_id,concert_id,concert_date,start_time,end_at,status,protected_fields) VALUES
(5,5,@d-INTERVAL 10 DAY,'18:00:00',TIMESTAMP(@d-INTERVAL 10 DAY,'21:00:00'),'COMPLETED',JSON_OBJECT()),
(6,5,@d-INTERVAL 9 DAY,'18:00:00',TIMESTAMP(@d-INTERVAL 9 DAY,'21:00:00'),'COMPLETED',JSON_OBJECT()),
(10,10,@d+INTERVAL 2 DAY,'18:00:00',NULL,'SCHEDULED',JSON_OBJECT()),
(11,11,@d+INTERVAL 3 DAY,'18:00:00',NULL,'SCHEDULED',JSON_OBJECT()),
(12,12,@d+INTERVAL 1 DAY,'18:00:00',NULL,'SCHEDULED',JSON_OBJECT()),
(13,13,@d+INTERVAL 4 DAY,'18:00:00',NULL,'CANCELLED',JSON_OBJECT()),
(14,14,@d+INTERVAL 5 DAY,'18:00:00',NULL,'SCHEDULED',JSON_OBJECT()),
(15,15,@d-INTERVAL 5 DAY,'18:00:00',TIMESTAMP(@d-INTERVAL 5 DAY,'21:00:00'),'COMPLETED',JSON_OBJECT()),
(16,16,@d+INTERVAL 6 DAY,'18:00:00',NULL,'SCHEDULED',JSON_OBJECT());
INSERT INTO concert_sources (concert_id,source_name,external_notice_id,original_url,first_collected_at,last_collected_at) VALUES (5,'TEST','TEST-5','https://example.invalid/concert/5',NOW(),NOW());
INSERT INTO ticket_sales (ticket_sale_id,concert_id,session_id,sale_type,start_at,end_at,vendor,sale_url,status,prices,protected_fields) VALUES
(5,5,5,'GENERAL',NOW()-INTERVAL 20 DAY,NOW()-INTERVAL 15 DAY,'TEST','https://example.invalid/ticket/5','COMPLETED',JSON_ARRAY(JSON_OBJECT('seat','A','price',100000)),JSON_OBJECT()),
(10,10,10,'GENERAL',NOW()+INTERVAL 1 DAY,NULL,'TEST',NULL,'SCHEDULED',JSON_ARRAY(),JSON_OBJECT()),
(11,11,11,'GENERAL',NOW()+INTERVAL 2 DAY,NULL,'TEST',NULL,'SCHEDULED',JSON_ARRAY(),JSON_OBJECT()),
(12,12,12,'GENERAL',NOW()+INTERVAL 1 HOUR,NULL,'TEST',NULL,'SCHEDULED',JSON_ARRAY(),JSON_OBJECT()),
(13,13,13,'GENERAL',NOW()+INTERVAL 3 DAY,NULL,'TEST',NULL,'CANCELLED',JSON_ARRAY(),JSON_OBJECT()),
(14,14,14,'GENERAL',NOW()+INTERVAL 4 DAY,NULL,'TEST',NULL,'SCHEDULED',JSON_ARRAY(),JSON_OBJECT()),
(16,16,NULL,'GENERAL',NOW()+INTERVAL 5 DAY,NULL,'TEST',NULL,'SCHEDULED',JSON_ARRAY(),JSON_OBJECT());
INSERT INTO setlists (setlist_id,session_id,artist_id,version_id,source_url,sections) VALUES ('SL005',5,'A001','V1','https://example.invalid/setlist/5',JSON_ARRAY(JSON_OBJECT('name','Main')));
INSERT INTO setlist_tracks (setlist_track_id,setlist_id,section_order,play_order,original_title,song_id,matching_artist_id) VALUES (51,'SL005',1,1,'Lemon','S001','A001'),(52,'SL005',1,2,'미매칭 연주곡',NULL,NULL);
INSERT INTO reviews (review_id,member_id,review_type,album_id,release_id,song_id,title,body_json,is_public,created_at,updated_at) VALUES
(701,1,'CONCERT',NULL,NULL,NULL,'내 비공개 공연 후기',JSON_OBJECT('type','doc','content',JSON_ARRAY()),0,NOW(),NOW()),
(101,1,'ALBUM','AL001','R001',NULL,'내 공개 앨범 감상',JSON_OBJECT('type','doc','content',JSON_ARRAY()),1,NOW(),NOW()),
(102,1,'SONG',NULL,NULL,'S001','내 비공개 곡 감상',JSON_OBJECT('type','doc','content',JSON_ARRAY()),0,NOW(),NOW()),
(103,2,'SONG',NULL,NULL,'S001','타인 공개 곡 감상',JSON_OBJECT('type','doc','content',JSON_ARRAY()),1,NOW(),NOW()),
(201,2,'ALBUM','AL001','R001',NULL,'타인 공개 앨범 감상',JSON_OBJECT('type','doc','content',JSON_ARRAY()),1,NOW(),NOW()),
(202,2,'ALBUM','AL001','R001',NULL,'타인 비공개 앨범 감상',JSON_OBJECT('type','doc','content',JSON_ARRAY()),0,NOW(),NOW()),
(203,2,'CONCERT',NULL,NULL,NULL,'타인 공개 공연 후기',JSON_OBJECT('type','doc','content',JSON_ARRAY()),1,NOW(),NOW()),
(204,2,'CONCERT',NULL,NULL,NULL,'타인 비공개 공연 후기',JSON_OBJECT('type','doc','content',JSON_ARRAY()),0,NOW(),NOW());
INSERT INTO review_sessions (review_id,session_id) VALUES (701,5),(701,6),(203,5),(204,5);
INSERT INTO review_song_reviews (review_id,block_id,song_id,setlist_track_id,track_id,content) VALUES (701,'block-live','S001',51,NULL,'라이브 감상'),(101,'block-album','S001',NULL,'T001','앨범 곡 감상');
INSERT INTO review_photos (review_id,object_key) VALUES (701,'test/review701/photo.png'),(101,'test/review101/photo.png');
INSERT INTO comments (review_id,member_id,content,created_at,updated_at) VALUES (103,1,'내 댓글',NOW(),NOW()),(103,2,'작성자 댓글',NOW(),NOW());
INSERT INTO review_likes (review_id,member_id,created_at) VALUES (103,1,NOW());
INSERT INTO notifications (member_id,notification_type,content,concert_id,ticket_sale_id,review_id,dedupe_key,is_read,created_at) VALUES
(13001,'TICKET','예매 알림',10,10,NULL,'fixture-ticket',0,NOW()),(13001,'CONCERT','공연 알림',11,NULL,NULL,'fixture-concert',0,NOW()),(13001,'COMMENT','읽은 댓글 알림',NULL,NULL,103,'fixture-comment',1,NOW());
INSERT INTO admin_actions (admin_id,action_type,target_type,target_id,action_summary,created_at) VALUES (9001,'UPDATE','CONCERT','5','테스트 수정',NOW());
INSERT INTO api_call_logs (api_name,called_at,success) VALUES ('MusicBrainz',NOW(),1),('MusicBrainz',NOW(),0),('setlist.fm',NOW(),1),('MusicBrainz',NOW()-INTERVAL 1 DAY,1);
INSERT INTO collection_logs (source_name,collection_target,run_type,started_at,ended_at,collected_count,inserted_count,updated_count,result,error_summary) VALUES ('TEST','CONCERT','AUTO',NOW(),NOW(),2,1,1,'SUCCESS',NULL),('TEST','CONCERT','MANUAL',NOW()-INTERVAL 1 HOUR,NOW(),0,0,0,'FAIL','테스트 실패');
-- 위 INSERT에서 오류가 없는 경우에만 다음 COMMIT을 별도로 실행.
-- COMMIT;
SELECT 'seed 확인' AS status, (SELECT COUNT(*) FROM members) AS members, (SELECT COUNT(*) FROM concerts) AS concerts, (SELECT COUNT(*) FROM reviews) AS reviews;
