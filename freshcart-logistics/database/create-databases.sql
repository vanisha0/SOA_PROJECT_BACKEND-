-- Run in pgAdmin > Query Tool (connected to the default "postgres" database).
-- IMPORTANT: run ONE statement at a time (select the line, press F5), because
-- CREATE DATABASE cannot run inside a multi-statement transaction.
-- Or create each database with: right-click Databases > Create > Database...
-- Tables are created automatically by Hibernate (ddl-auto: update) when each service starts.

CREATE DATABASE freshcart_user;
CREATE DATABASE freshcart_product;
CREATE DATABASE freshcart_inventory;
CREATE DATABASE freshcart_cart;
CREATE DATABASE freshcart_order;
CREATE DATABASE freshcart_notification;
