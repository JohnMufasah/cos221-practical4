=========================================================
  Chinook Music Store GUI — COS221 Practical Assignment 4
=========================================================

REQUIREMENTS
------------
- Java 11 or higher (JDK)
- Maven 3.6+  (OR use the included Maven wrapper)
- MySQL / MariaDB running locally with the Chinook database imported
- The database must be named: uXXXXXXXX_chinook (your student number)

-----------------------------------------------------------
STEP 1: SET ENVIRONMENT VARIABLES
-----------------------------------------------------------
The application reads ALL database credentials from environment
variables (Task 5). Set these before running:

  Windows (Command Prompt):
    set CHINOOK_DB_PROTO=jdbc:mysql
    set CHINOOK_DB_HOST=localhost
    set CHINOOK_DB_PORT=3306
    set CHINOOK_DB_NAME=u25098022_chinook
    set CHINOOK_DB_USERNAME=root
    set CHINOOK_DB_PASSWORD=Ymnm_21=8

  macOS / Linux (Terminal):
    export CHINOOK_DB_PROTO=jdbc:mysql
    export CHINOOK_DB_HOST=localhost
    export CHINOOK_DB_PORT=3306
    export CHINOOK_DB_NAME=uXXXXXXXX_chinook
    export CHINOOK_DB_USERNAME=root
    export CHINOOK_DB_PASSWORD=your_password_here

Replace uXXXXXXXX with your actual student number.
Replace your_password_here with your actual MySQL/MariaDB root password.

-----------------------------------------------------------
STEP 2: BUILD THE PROJECT
-----------------------------------------------------------
Navigate to the project root (where pom.xml is located), then run:

    mvn clean package

This downloads the MySQL Connector/J automatically and creates:
    target/chinook-gui-1.0-SNAPSHOT-jar-with-dependencies.jar

-----------------------------------------------------------
STEP 3: RUN THE APPLICATION
-----------------------------------------------------------
    java -jar target/chinook-gui-1.0-SNAPSHOT-jar-with-dependencies.jar

The GUI will launch with 5 tabs:
  1. Employees    — View and filter employees
  2. Tracks       — Browse and add new tracks
  3. Reports      — Genre revenue report
  4. Notifications — Customer CRUD + inactive customers
  5. Recommendations — Customer insights and track recommendations

-----------------------------------------------------------
TROUBLESHOOTING
-----------------------------------------------------------
- "No suitable driver" → Make sure you built with mvn package first
- "Access denied" → Check CHINOOK_DB_USERNAME and CHINOOK_DB_PASSWORD
- "Unknown database" → Check CHINOOK_DB_NAME matches your imported DB name
- "Connection refused" → Make sure MySQL/MariaDB is running on the correct port

-----------------------------------------------------------
ADVANCED SQL USED (Task 6.2)
-----------------------------------------------------------
1. Self-JOIN on Employee table to resolve supervisor names:
   SELECT e.*, CONCAT(m.FirstName,' ',m.LastName) AS Supervisor
   FROM Employee e LEFT JOIN Employee m ON e.ReportsTo = m.EmployeeId

2. Multi-table aggregation for Genre Revenue Report:
   SUM(il.UnitPrice * il.Quantity) with GROUP BY across 3 JOINs

3. LEFT JOIN with HAVING for inactive customers:
   HAVING LastPurchase IS NULL OR LastPurchase < DATE_SUB(NOW(), INTERVAL 2 YEAR)

4. Subquery exclusion for recommendations:
   WHERE t.TrackId NOT IN (SELECT il.TrackId FROM Invoice i
   JOIN InvoiceLine il ... WHERE i.CustomerId = ?)

5. Multi-level aggregation for favourite genre:
   GROUP BY genre, ORDER BY track count DESC, LIMIT 1
=========================================================
