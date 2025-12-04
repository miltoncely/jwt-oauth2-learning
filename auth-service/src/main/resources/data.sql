-- Admin user with both ADMIN and USER roles
INSERT INTO users (username, password, roles) VALUES ('admin', '{noop}123456', 'ADMIN');

-- Regular user with only USER role
INSERT INTO users (username, password, roles) VALUES ('user1', '{noop}password', 'USER');
INSERT INTO users (username, password, roles) VALUES ('user2', '{noop}password', 'USER');

