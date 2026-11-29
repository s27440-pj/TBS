INSERT INTO users (username, password, role) VALUES ('admin', 'admin123', 'ADMIN');
INSERT INTO users (username, password, role) VALUES ('pracownik1', 'haslo1', 'EMPLOYEE');
INSERT INTO users (username, password, role) VALUES ('pracownik2', 'haslo2', 'EMPLOYEE');
INSERT INTO users (username, password, role) VALUES ('wolontariusz', 'wolontariusz1', 'VOLUNTEER');

INSERT INTO rabbits (name, breed, health_notes) VALUES ('Tuptuś', 'Baran miniaturowy', 'Zdrowy, zaszczepiony');
INSERT INTO rabbits (name, breed, health_notes) VALUES ('Łatka', 'Karzełek teddy', 'Dieta bezziarnowa, kontrola zębów');
INSERT INTO rabbits (name, breed, health_notes) VALUES ('Borys', 'Belgijski olbrzym', 'W trakcie leczenia kataru');

INSERT INTO suggestions (rabbit_id, author_id, content) VALUES (1, 2, 'Tuptuś zjadł dzisiaj całą porcję siana.');