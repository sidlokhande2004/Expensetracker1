# **Expense Tracker**
Single-page expense tracker. Backend: Java 17 + Spring Boot 3.3 (REST API). 
Storage: a JSON file. 
Frontend: one static HTML page served by Spring Boot.

## **Requirements**
* JDK 17 or newer
* Maven 3.8+

## **Run**

mvn spring-boot:run
# or
mvn clean package && java -jar target/expense-tracker-1.0.0.jar

Open http://localhost:8080

## **Manual verification steps**

Add Lunch / 100 / Food, Bus / 50 / Travel, Dinner / 150 / Food (any valid dates). 
All = ₹300.00, Food = ₹250.00.
Delete Lunch → Food = ₹150.00; click All → ₹200.00.
Enter amount -10 → error is shown, total stays ₹200.00.
Refresh the page, and also stop/restart the app – the records are still there.

## **Out of scope**

Authentication, editing, budgets, charts, deployment.