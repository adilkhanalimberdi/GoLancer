INSERT INTO users (name, email, password, role, preferred_language, is_active) VALUES
('Admin', 'admin@admin.com', 'admin', 'ADMIN', 'EN', true),

('Emily Watson', 'emily.w@client.com', '$2a$10$encoded_hash_here', 'CLIENT', 'EN', true),
('Игорь Кузнецов', 'igor.k@client.ru', '$2a$10$encoded_hash_here', 'CLIENT', 'RU', true),

('Michael Green', 'michael.g@freelancer.com', '$2a$10$encoded_hash_here', 'FREELANCER', 'EN', true),
('Елена Смирнова', 'elena.s@freelancer.ru', '$2a$10$encoded_hash_here', 'FREELANCER', 'RU', true);


INSERT INTO freelance_offers (
    title,
    description,
    freelancer_id,
    hourly_rate,
    status,
    language
) VALUES
(
    'Full-Stack Web Development',
    'Building dynamic web applications using React, Spring MVC, PostgreSQL and AWS.',
    (SELECT id FROM users WHERE email = 'michael.g@freelancer.com'),
    55.00,
    'ACTIVE',
    'EN'
),(
    'Разработка мобильных приложений на Flutter',
    'Создание кроссплатформенных приложений для iOS и Android с интеграцией API и платежных систем.',
    (SELECT id FROM users WHERE email = 'elena.s@freelancer.ru'),
    30.00,
    'ACTIVE',
    'RU'
);


INSERT INTO client_jobs (
    title,
    description,
    client_id,
    job_type,
    experience_level,
    budget,
    status,
    language
) VALUES
(
    'React Dashboard UI Implementation',
    'Need a frontend developer to build an admin dashboard using React and Tailwind CSS.',
    (SELECT id FROM users WHERE email = 'emily.w@client.com'),
    'FIXED_PRICE',
    'INTERMEDIATE',
    6000.00,
    'OPEN',
    'EN'
),(
    'Интеграция службы доставки в интернет-магазин',
    'Требуется backend-разработчик для подключения API СДЭК к существующему интернет-магазину.',
    (SELECT id FROM users WHERE email = 'igor.k@client.ru'),
    'FIXED_PRICE',
    'EXPERT',
    45000.00,
    'OPEN',
    'RU'
);


INSERT INTO job_applications (
    job_id,
    freelancer_id,
    cover_letter,
    purposed_price,
    status
) VALUES
(
    (SELECT id FROM client_jobs WHERE title = 'React Dashboard UI Implementation'),
    (SELECT id FROM users WHERE email = 'michael.g@freelancer.com'),
    'Hi Emily, I have built multiple React dashboards and admin panels. I can complete this project efficiently.',
    5500.00,
    'ACCEPTED'
),(
    (SELECT id FROM client_jobs WHERE title = 'Интеграция службы доставки в интернет-магазин'),
    (SELECT id FROM users WHERE email = 'elena.s@freelancer.ru'),
    'Здравствуйте, уже выполняла интеграцию СДЭК и Boxberry. Готова выполнить задачу.',
    45000.00,
    'ACCEPTED'
);


INSERT INTO offer_orders (
    offer_id,
    client_id,
    estimated_hours,
    status
) VALUES
(
    (SELECT id FROM freelance_offers
    WHERE title = 'Full-Stack Web Development'),
    (SELECT id FROM users
    WHERE email = 'igor.k@client.ru'),
    20,
    'ACCEPTED'
),(
    (SELECT id FROM freelance_offers
    WHERE title = 'Разработка мобильных приложений на Flutter'),
    (SELECT id FROM users
    WHERE email = 'emily.w@client.com'),
    40,
    'PENDING'
);


INSERT INTO contracts (
    application_id,
    order_id,
    agreed_price,
    status
) VALUES
(
    (SELECT id
    FROM job_applications
    WHERE cover_letter LIKE '%СДЭК%'),
    NULL,
    45000.00,
    'IN_PROGRESS'
),(
    NULL,
    (SELECT id
    FROM offer_orders
    WHERE estimated_hours = 20),
    1100.00,
    'IN_PROGRESS'
);