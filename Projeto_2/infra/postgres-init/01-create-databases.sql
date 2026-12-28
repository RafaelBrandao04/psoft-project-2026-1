-- Cria as BD dos serviços que ainda não existam (idempotente).
-- Corre na primeira inicialização do volume (docker-entrypoint-initdb.d) e o dev-up.sh volta a aplicá-lo em cada
-- arranque, para um volume antigo ganhar as BD acrescentadas depois. Substitui o "create database" manual dos
-- README dos serviços fornecidos.
SELECT 'CREATE DATABASE books_1' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'books_1')\gexec
SELECT 'CREATE DATABASE books_2' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'books_2')\gexec
SELECT 'CREATE DATABASE users_1' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'users_1')\gexec
SELECT 'CREATE DATABASE readers_1' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'readers_1')\gexec
SELECT 'CREATE DATABASE lendings_1' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'lendings_1')\gexec
