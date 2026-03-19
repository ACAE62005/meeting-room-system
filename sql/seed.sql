-- =====================
-- Users
-- =====================

INSERT INTO user (id, username, password, role, create_time) VALUES
(1, 'admin', '123456', 'ADMIN', NOW()),
(2, 'alice', '123456', 'USER', NOW()),
(3, 'bob', '123456', 'USER', NOW()),
(4, 'charlie', '123456', 'USER', NOW()),
(5, 'david', '123456', 'USER', NOW()),
(6, 'emma', '123456', 'USER', NOW()),
(7, 'frank', '123456', 'USER', NOW()),
(8, 'grace', '123456', 'USER', NOW()),
(9, 'henry', '123456', 'USER', NOW()),
(10, 'irene', '123456', 'USER', NOW());


-- =====================
-- Meeting Rooms
-- =====================

INSERT INTO meeting_room (id, name, capacity, location, status) VALUES
(1, 'Conference Room A', 10, 'Floor 1', 'AVAILABLE'),
(2, 'Conference Room B', 15, 'Floor 1', 'AVAILABLE'),
(3, 'Conference Room C', 20, 'Floor 2', 'AVAILABLE'),
(4, 'Conference Room D', 8, 'Floor 2', 'AVAILABLE'),
(5, 'Training Room', 30, 'Floor 3', 'AVAILABLE'),
(6, 'Board Room', 12, 'Floor 3', 'AVAILABLE'),
(7, 'Meeting Room 101', 6, 'Floor 1', 'AVAILABLE'),
(8, 'Meeting Room 102', 6, 'Floor 1', 'AVAILABLE'),
(9, 'Meeting Room 201', 12, 'Floor 2', 'AVAILABLE'),
(10, 'Meeting Room 202', 16, 'Floor 2', 'AVAILABLE'),
(11, 'Huddle Room Alpha', 4, 'Floor 1 - East Wing', 'AVAILABLE'),
(12, 'Focus Booth Beta', 2, 'Floor 1 - West Wing', 'AVAILABLE'),
(13, 'Innovation Lab', 24, 'Floor 4', 'AVAILABLE'),
(14, 'Townhall Space', 60, 'Floor 5', 'AVAILABLE'),
(15, 'Ops War Room', 14, 'Floor 2', 'UNAVAILABLE'),
(16, 'Executive Suite', 18, 'Floor 6', 'MAINTENANCE'),
(17, '行政楼 301', 12, '行政楼 3 层', 'AVAILABLE'),
(18, '行政楼 302', 18, '行政楼 3 层', 'AVAILABLE'),
(19, '图书馆研讨室 A', 8, '图书馆 2 层', 'AVAILABLE'),
(20, '图书馆研讨室 B', 16, '图书馆 2 层', 'AVAILABLE'),
(21, '信息楼 507', 24, '信息楼 5 层', 'AVAILABLE'),
(22, '创新中心路演室', 40, '创新中心 1 层', 'AVAILABLE'),
(23, '教师发展培训室', 30, '综合楼 4 层', 'AVAILABLE'),
(24, '学术交流厅', 80, '学术报告中心', 'AVAILABLE');


-- =====================
-- Equipment
-- =====================

INSERT INTO equipment (room_id, equipment_name) VALUES
(1, 'Projector'),
(1, 'Whiteboard'),
(2, 'Projector'),
(2, 'Video Conference'),
(3, 'TV Screen'),
(3, 'Whiteboard'),
(4, 'Projector'),
(5, 'Projector'),
(5, 'Video Conference'),
(5, 'Whiteboard'),
(6, 'TV Screen'),
(6, 'Video Conference'),
(7, 'Whiteboard'),
(8, 'Whiteboard'),
(9, 'Projector'),
(9, 'TV Screen'),
(10, 'Projector'),
(10, 'Video Conference'),
(11, 'Whiteboard'),
(11, 'TV Screen'),
(12, 'Monitor'),
(13, 'Projector'),
(13, 'Video Conference'),
(13, 'Whiteboard'),
(14, 'Projector'),
(14, 'Microphone'),
(14, 'Speakerphone'),
(15, 'Video Conference'),
(15, 'TV Screen'),
(16, 'Projector'),
(16, 'Whiteboard'),
(17, 'Projector'),
(17, 'Whiteboard'),
(18, 'Projector'),
(18, 'Video Conference'),
(18, 'Whiteboard'),
(19, 'Whiteboard'),
(19, 'Monitor'),
(20, 'Projector'),
(20, 'TV Screen'),
(20, 'Whiteboard'),
(21, 'Projector'),
(21, 'Video Conference'),
(21, 'Monitor'),
(22, 'Projector'),
(22, 'Microphone'),
(22, 'Speakerphone'),
(22, 'TV Screen'),
(23, 'Projector'),
(23, 'Video Conference'),
(23, 'Whiteboard'),
(24, 'Projector'),
(24, 'Microphone'),
(24, 'Speakerphone'),
(24, 'TV Screen');


-- =====================
-- Time Slots
-- =====================

INSERT INTO time_slot (id, room_id, start_time, end_time, status) VALUES
(1, 1, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),
(2, 1, '2026-03-10 10:00:00', '2026-03-10 11:00:00', 'FREE'),
(3, 1, '2026-03-10 11:00:00', '2026-03-10 12:00:00', 'FREE'),

(4, 2, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),
(5, 2, '2026-03-10 10:00:00', '2026-03-10 11:00:00', 'FREE'),

(6, 3, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),
(7, 3, '2026-03-10 10:00:00', '2026-03-10 11:00:00', 'FREE'),

(8, 4, '2026-03-10 13:00:00', '2026-03-10 14:00:00', 'FREE'),
(9, 4, '2026-03-10 14:00:00', '2026-03-10 15:00:00', 'FREE'),

(10, 5, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),
(11, 5, '2026-03-10 10:00:00', '2026-03-10 11:00:00', 'FREE'),

(12, 6, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),
(13, 6, '2026-03-10 10:00:00', '2026-03-10 11:00:00', 'FREE'),

(14, 7, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),
(15, 8, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),
(16, 9, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),
(17, 10, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),

(18, 11, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'FREE'),
(19, 11, '2026-03-10 10:00:00', '2026-03-10 11:00:00', 'FREE'),
(20, 12, '2026-03-10 09:00:00', '2026-03-10 09:30:00', 'FREE'),
(21, 12, '2026-03-10 09:30:00', '2026-03-10 10:00:00', 'FREE'),
(22, 13, '2026-03-10 13:00:00', '2026-03-10 14:00:00', 'BOOKED'),
(23, 13, '2026-03-10 14:00:00', '2026-03-10 15:00:00', 'FREE'),
(24, 14, '2026-03-10 15:00:00', '2026-03-10 16:00:00', 'BOOKED'),
(25, 14, '2026-03-10 16:00:00', '2026-03-10 17:00:00', 'FREE'),
(26, 15, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'LOCKED'),
(27, 15, '2026-03-10 10:00:00', '2026-03-10 11:00:00', 'LOCKED'),
(28, 16, '2026-03-10 09:00:00', '2026-03-10 10:00:00', 'LOCKED'),
(29, 16, '2026-03-10 10:00:00', '2026-03-10 11:00:00', 'LOCKED'),

(30, 17, '2026-03-19 09:00:00', '2026-03-19 10:00:00', 'FREE'),
(31, 17, '2026-03-19 10:00:00', '2026-03-19 11:00:00', 'FREE'),
(32, 17, '2026-03-19 14:00:00', '2026-03-19 15:00:00', 'FREE'),
(33, 18, '2026-03-19 09:00:00', '2026-03-19 10:30:00', 'FREE'),
(34, 18, '2026-03-19 15:00:00', '2026-03-19 16:30:00', 'BOOKED'),
(35, 18, '2026-03-19 16:30:00', '2026-03-19 18:00:00', 'FREE'),
(36, 19, '2026-03-19 08:30:00', '2026-03-19 09:30:00', 'FREE'),
(37, 19, '2026-03-19 10:00:00', '2026-03-19 11:00:00', 'FREE'),
(38, 19, '2026-03-19 15:00:00', '2026-03-19 16:00:00', 'FREE'),
(39, 20, '2026-03-19 09:00:00', '2026-03-19 10:00:00', 'FREE'),
(40, 20, '2026-03-19 10:30:00', '2026-03-19 11:30:00', 'FREE'),
(41, 20, '2026-03-19 14:00:00', '2026-03-19 15:30:00', 'FREE'),
(42, 21, '2026-03-19 09:00:00', '2026-03-19 10:30:00', 'FREE'),
(43, 21, '2026-03-19 13:30:00', '2026-03-19 15:00:00', 'FREE'),
(44, 21, '2026-03-19 15:30:00', '2026-03-19 17:00:00', 'FREE'),
(45, 22, '2026-03-19 09:00:00', '2026-03-19 11:00:00', 'FREE'),
(46, 22, '2026-03-19 14:00:00', '2026-03-19 16:00:00', 'FREE'),
(47, 22, '2026-03-20 09:00:00', '2026-03-20 11:00:00', 'FREE'),
(48, 23, '2026-03-19 08:00:00', '2026-03-19 10:00:00', 'BOOKED'),
(49, 23, '2026-03-19 10:30:00', '2026-03-19 12:00:00', 'FREE'),
(50, 23, '2026-03-19 15:00:00', '2026-03-19 17:00:00', 'FREE'),
(51, 24, '2026-03-19 09:00:00', '2026-03-19 11:00:00', 'FREE'),
(52, 24, '2026-03-19 13:00:00', '2026-03-19 15:00:00', 'FREE'),
(53, 24, '2026-03-20 09:00:00', '2026-03-20 12:00:00', 'FREE');


-- =====================
-- Reservations
-- =====================

INSERT INTO reservation (user_id, room_id, time_slot_id, status, create_time) VALUES
(2, 1, 1, 'CONFIRMED', NOW()),
(3, 2, 4, 'CONFIRMED', NOW()),
(4, 3, 6, 'CONFIRMED', NOW()),
(5, 5, 10, 'CONFIRMED', NOW()),
(6, 6, 12, 'CONFIRMED', NOW()),
(7, 7, 14, 'CONFIRMED', NOW()),
(8, 8, 15, 'CONFIRMED', NOW()),
(9, 9, 16, 'CONFIRMED', NOW()),
(10, 10, 17, 'CONFIRMED', NOW()),
(2, 13, 22, 'CONFIRMED', NOW()),
(3, 14, 24, 'PENDING', NOW()),
(4, 18, 34, 'CONFIRMED', NOW()),
(5, 23, 48, 'CONFIRMED', NOW());
