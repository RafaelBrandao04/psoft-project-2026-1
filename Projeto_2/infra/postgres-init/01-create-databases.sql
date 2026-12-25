-- Corre só na primeira inicialização do volume do Postgres (docker-entrypoint-initdb.d).
-- Substitui o "create database" manual descrito nos README dos serviços fornecidos.
CREATE DATABASE books_1;
CREATE DATABASE books_2;
CREATE DATABASE users_1;
CREATE DATABASE readers_1;
