# CartCraft

CartCraft is a Java desktop e-commerce application built with Swing, JDBC, and MySQL. It provides a complete shopping workflow with secure user authentication, role-based dashboards, cart and checkout management, and admin analytics for inventory and orders.

## Overview

The application is split into two main experiences:

- Customer flow for browsing products, managing a cart, and checking out.
- Admin flow for managing products, reviewing orders, and viewing analytics.

CartCraft also includes a console-based fallback for terminal use when the GUI is not available.

## Features

- Secure login and registration with BCrypt password hashing.
- Role-based access for CUSTOMER and ADMIN accounts.
- Product browsing with live search.
- Cart management with add, view, clear, and checkout actions.
- Checkout support for UPI, Card, and Cash on Delivery.
- Invoice generation and order persistence in MySQL.
- Admin dashboard for product CRUD, low-stock alerts, order viewing, and analytics.
- Built-in sales analytics with revenue charts and top-selling product insights.
- Automatic database initialization on application startup.

## Tech Stack

- Java
- Swing / AWT
- JDBC
- MySQL
- BCrypt for password hashing

## Project Structure

- src/com/cartcraft/app/ - GUI application entry point.
- src/com/cartcraft/ui/ - Login, registration, customer, admin, payment, and analytics screens.
- src/com/cartcraft/dao/ - Database access objects.
- src/com/cartcraft/db/ - Database connection and schema initialization.
- src/com/cartcraft/model/ - Domain models.
- src/com/cartcraft/security/ - Password hashing utilities.
- src/com/cartcraft/session/ - Session management.
- sql/schema.sql - Database schema and seed data.
- lib/ - Third-party libraries, including the MySQL JDBC driver.

## Prerequisites

- JDK 25 or compatible JDK
- MySQL Server running locally
- A database named db_cartcraft
- MySQL JDBC driver in the lib folder

The current database connection is configured for:

- Host: localhost
- Port: 3306
- Database: db_cartcraft
- Username: root


If your local MySQL credentials are different, update src/com/cartcraft/db/DBConnection.java.

## Database Setup

1. Start MySQL.
2. Create the database if it does not already exist.
3. Run sql/schema.sql against db_cartcraft, or let the application initialize the schema automatically on first launch.

The schema creates the users, products, cart, orders, and order_items tables and seeds sample products.

## Running the Application

### Option 1: Run the GUI application

Compile the sources into bin and launch CartCraftApp as the main class.

Example on Windows:

```powershell
javac -cp "lib/mysql-connector-j-9.6.0.jar" -d bin (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp "bin;lib/mysql-connector-j-9.6.0.jar" com.cartcraft.app.CartCraftApp
```

### Option 2: Run the console fallback

```powershell
java -cp "bin;lib/mysql-connector-j-9.6.0.jar" com.cartcraft.Main
```

## Default Access

The schema file includes a sample admin account for initial testing:

- Email: bs@gmail.com
- Password: 123456

If you prefer, you can also create a new ADMIN account through the registration screen.

## Screenshots

Add screenshots here for the login screen, customer dashboard, admin dashboard, and analytics view.

## Notes

- The application starts in GUI mode through CartCraftApp.
- DBInitializer creates missing tables automatically at startup.
- CartCraft uses a modern Swing interface with custom styling and maximized windows.

## License

No license has been specified yet.
