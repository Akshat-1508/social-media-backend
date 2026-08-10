CREATE DATABASE IF NOT EXISTS auth_service_db;
CREATE DATABASE IF NOT EXISTS user_service_db;
CREATE DATABASE IF NOT EXISTS post_service_db;
CREATE DATABASE IF NOT EXISTS engagement_service_db;
CREATE DATABASE IF NOT EXISTS feed_service_db;
CREATE DATABASE IF NOT EXISTS notification_service_db;

GRANT ALL PRIVILEGES ON auth_service_db.* TO 'social_app'@'%';
GRANT ALL PRIVILEGES ON user_service_db.* TO 'social_app'@'%';
GRANT ALL PRIVILEGES ON post_service_db.* TO 'social_app'@'%';
GRANT ALL PRIVILEGES ON engagement_service_db.* TO 'social_app'@'%';
GRANT ALL PRIVILEGES ON feed_service_db.* TO 'social_app'@'%';
GRANT ALL PRIVILEGES ON notification_service_db.* TO 'social_app'@'%';
FLUSH PRIVILEGES;