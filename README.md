# Online Game Tournament Management System (OGTMS)

## Description
Online Game Tournament Management System (OGTMS) is a desktop application designed to manage game tournaments efficiently. The system provides a unified platform for both administrators and players. Administrators can manage users, tournaments, and post results, while players can register, join available tournaments, and view their outcomes.

## Features

### Player Dashboard
* **Home:** Welcome screen.
* **Tournaments:** View available tournaments that haven't been concluded, and join them.
* **Results:** View detailed results (winner and score) of the tournaments you have participated in.
* **Profile Management:** Update your username, email, and password.

### Admin Dashboard
* **Admin Home:** View quick statistics such as Total Users, Total Tournaments, and Total Joined Players.
* **Manage Users:** View a list of all registered users, with the ability to remove users from the system.
* **Tournaments:** View all tournaments, add new tournaments, and remove existing ones.
* **Results:** View all tournament results, post new results manually, or remove existing data.
* **Profile Management:** Edit the administrator's profile information.

## Technologies Used
* **Frontend UI:** Java Swing (AWT / Swing components)
* **Application Logic:** Java
* **Database:** Oracle Database (using `ojdbc11.jar` Oracle JDBC Connection)
* **IDE/Build Tool:** NetBeans IDE / Apache Ant

## Prerequisites
To run this project, make sure you have the following software installed:
1. Java Development Kit (JDK 11 or higher recommended).
2. Oracle Database setup locally or remotely.
3. Appropriate JDBC driver (e.g., `ojdbc11.jar`) configured in the project classpath.
4. NetBeans IDE (optional but recommended for easier build and execution).

## How to Run

1. **Database Setup:** 
   * Ensure that your Oracle Database is running.
   * Run the SQL statements corresponding to the tables `USERS`, `TOURNAMENTS`, `PARTICIPATION`, and `RESULTS` before launching the application.
   * Update the credentials in `src/db/DBConnection.java` to match your database login.
2. **Open in NetBeans:**
   * Launch NetBeans IDE.
   * Go to `File` > `Open Project` and select the `OGTMS` directory.
3. **Run the Application:**
   * Right-click on the project in NetBeans and select `Run`.
   * The application starts from `src/ogtms/Mains.java` and opens the login window.

## Project Structure
```text
OGTMS/
│
├── src/                    # Source Code
│   ├── db/                 # Database Connectivity (DBConnection.java)
│   ├── ogtms/              # Main Execution Class (Mains.java)
│   └── ui/                 # Java Swing Interfaces
│       ├── AdminDashboard
│       ├── Dashboard
│       ├── login
│       └── register
│
├── nbproject/              # NetBeans project properties
├── build.xml               # Apache Ant build script
└── ojdbc11.jar             # Oracle JDBC driver
```
