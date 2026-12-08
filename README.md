
<div align="center">

# ⚡ EventFlow

### Event Management & Digital Ticketing Platform

A modern, full-stack event management platform that connects event organizers and attendees through seamless event discovery, online booking, QR-based digital tickets, and event management tools.

**Discover Events. Book Experiences. Manage Everything.**

<br>

[![GitHub](https://img.shields.io/badge/GitHub-Repository-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Sunilgowda2003/EventFlow)

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-Backend-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-Security-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white)
![Hibernate](https://img.shields.io/badge/Hibernate-ORM-59666C?style=for-the-badge&logo=hibernate&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Build%20Tool-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)

![MySQL](https://img.shields.io/badge/MySQL-Database-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![HTML5](https://img.shields.io/badge/HTML5-Structure-E34F26?style=for-the-badge&logo=html5&logoColor=white)
![CSS3](https://img.shields.io/badge/CSS3-Styling-1572B6?style=for-the-badge&logo=css3&logoColor=white)
![JavaScript](https://img.shields.io/badge/JavaScript-Logic-F7DF1E?style=for-the-badge&logo=javascript&logoColor=black)

![JWT](https://img.shields.io/badge/JWT-Authentication-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)
![WebSocket](https://img.shields.io/badge/WebSocket-Real--Time-010101?style=for-the-badge)
![Swagger](https://img.shields.io/badge/Swagger-API%20Documentation-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)
![Git](https://img.shields.io/badge/Git-Version%20Control-F05032?style=for-the-badge&logo=git&logoColor=white)
![GitHub](https://img.shields.io/badge/GitHub-Hosting-181717?style=for-the-badge&logo=github&logoColor=white)

<br>

**Developed by [Sunil J S](https://github.com/Sunilgowda2003)**

</div>

---


## 📌 About the Project

**EventFlow** is a full-stack Event Management System developed to simplify the process of discovering, organizing, booking, and managing events.

The platform provides separate experiences for attendees and organizers. Attendees can explore events, book tickets, receive QR-based digital passes, manage their bookings, and submit event reviews. Organizers can create and publish events, manage venues, monitor bookings, generate promotional codes, and manage attendee check-ins.

The application combines a responsive frontend with a Spring Boot REST API and a MySQL database to provide a structured event management experience.

### 🎯 Project Objectives

- Simplify event discovery and ticket booking.
- Provide secure authentication and role-based access.
- Generate digital tickets with QR codes.
- Help organizers manage events and attendees.
- Improve event administration through dashboards and analytics.
- Provide a convenient booking and check-in experience.

---

## ✨ Key Features

### 👤 Attendee Features

- Secure attendee registration and login.
- Browse and discover published events.
- Search and filter events by category.
- View detailed event information.
- Book event tickets and select ticket tiers.
- Apply promotional codes during booking.
- View booking confirmation and payment information.
- Generate QR-based digital boarding passes.
- Download tickets as PDF documents.
- Print digital tickets.
- Add event details to personal calendars.
- View and manage personal bookings.
- Cancel eligible bookings.
- Join event waitlists.
- Submit ratings and reviews for eligible events.
- Receive notifications and booking updates.
- Switch between light and dark themes.

### 🛠️ Organizer / Admin Features

- Secure organizer authentication.
- Organizer dashboard with event analytics.
- Create, update, publish, and manage events.
- Manage published events.
- Register and manage event venues.
- Configure ticket tiers and seat availability.
- View event bookings and attendee information.
- Generate and manage promotional codes.
- Track booking and revenue statistics.
- Manage attendee check-ins using QR codes.
- Monitor event attendance.
- View notifications and activity information.
- Export attendee information where supported.

### 🎟️ Digital Ticketing

- Automatically generated booking references.
- QR-code-based ticket verification.
- Digital boarding pass generation.
- PDF ticket downloads.
- Print-friendly ticket layouts.
- Booking status visibility.
- Ticket validation during check-in.
- Protection against unauthorized booking access.

### 🔐 Security Features

- JWT-based authentication.
- Role-based authorization.
- Password hashing using BCrypt.
- Public registration restricted to the attendee role.
- Protected organizer endpoints.
- Booking ownership validation.
- Authorization checks for booking operations.
- Cancelled ticket download restrictions.
- Input validation and error handling.

### 🤖 Additional Features

- AI-assisted event discovery and recommendations.
- WebSocket-based real-time communication support.
- Promotional offers and discount codes.
- Attendee reviews and ratings.
- Waitlist management.
- Dashboard analytics and reporting.

---

## 🖥️ Application Screenshots

The following screenshots demonstrate the attendee and organizer interfaces of EventFlow.

## 👨‍💼 Admin / Organizer Screenshots

\<table>   \<tr>     \<th colspan="2">Dashboard and Event Management\</th>   \</tr>   \<tr>     \<td width="50%" align="center">       \<strong>Admin Dashboard\</strong>\<br>\<br>       \<img src="Screenshots/admin/admin%20dashboard.png" width="100%" alt="Admin Dashboard">     \</td>     \<td width="50%" align="center">       \<strong>Add New Event\</strong>\<br>\<br>       \<img src="Screenshots/admin/add%20event.png" width="100%" alt="Add Event">     \</td>   \</tr>   \<tr>     \<td align="center">       \<strong>Published Events\</strong>\<br>\<br>       \<img src="Screenshots/admin/published%20events.png" width="100%" alt="Published Events">     \</td>     \<td align="center">       \<strong>Event Details\</strong>\<br>\<br>       \<img src="Screenshots/admin/event%20details.png" width="100%" alt="Event Details">     \</td>   \</tr> \</table>

\<table>   \<tr>     \<th colspan="2">Ticket and Attendee Management\</th>   \</tr>   \<tr>     \<td width="50%" align="center">       \<strong>Admin Tickets\</strong>\<br>\<br>       \<img src="Screenshots/admin/admin%20tickets.png" width="100%" alt="Admin Tickets">     \</td>     \<td width="50%" align="center">       \<strong>Booking Pass\</strong>\<br>\<br>       \<img src="Screenshots/admin/book%20pass.png" width="100%" alt="Booking Pass">     \</td>   \</tr>   \<tr>     \<td align="center">       \<strong>QR Check-In\</strong>\<br>\<br>       \<img src="Screenshots/admin/QR%20checkin.png" width="100%" alt="QR Check-in">     \</td>     \<td align="center">       \<strong>Notifications\</strong>\<br>\<br>       \<img src="Screenshots/admin/notification.png" width="100%" alt="Notifications">     \</td>   \</tr> \</table>

\<table>   \<tr>     \<th colspan="2">Promotions, Venues and Authentication\</th>   \</tr>   \<tr>     \<td width="50%" align="center">       \<strong>Promo Code Management\</strong>\<br>\<br>       \<img src="Screenshots/admin/promocode.png" width="100%" alt="Promo Code">     \</td>     \<td width="50%" align="center">       \<strong>Venue Registration\</strong>\<br>\<br>       \<img src="Screenshots/admin/venue%20register.png" width="100%" alt="Venue Registration">     \</td>   \</tr>   \<tr>     \<td align="center">       \<strong>Login\</strong>\<br>\<br>       \<img src="Screenshots/admin/login.png" width="100%" alt="Login">     \</td>     \<td align="center">       \<strong>Registration\</strong>\<br>\<br>       \<img src="Screenshots/admin/register.png" width="100%" alt="Registration">     \</td>   \</tr> \</table>

## 🙋 Attendee / User Screenshots

\<table>   \<tr>     \<th colspan="2">Event Discovery Dashboard\</th>   \</tr>   \<tr>     \<td width="50%" align="center">       \<strong>Dark Mode Dashboard\</strong>\<br>\<br>       \<img src="Screenshots/user/dark%20user%20dashboard.png" width="100%" alt="User Dashboard Dark Mode">     \</td>     \<td width="50%" align="center">       \<strong>Light Mode Dashboard\</strong>\<br>\<br>       \<img src="Screenshots/user/user%20dashboard.png" width="100%" alt="User Dashboard Light Mode">     \</td>   \</tr> \</table>

\<table>   \<tr>     \<th colspan="2">Digital Tickets and Booking\</th>   \</tr>   \<tr>     \<td width="50%" align="center">       \<strong>Booking Confirmation with QR Pass\</strong>\<br>\<br>       \<img src="Screenshots/user/ticket%20pass.png" width="100%" alt="Ticket Confirmation">     \</td>     \<td width="50%" align="center">       \<strong>My Digital Tickets\</strong>\<br>\<br>       \<img src="Screenshots/user/user%20digital%20ticket.png" width="100%" alt="Digital Tickets">     \</td>   \</tr>   \<tr>     \<td align="center">       \<strong>Digital Ticket PDF\</strong>\<br>\<br>       \<img src="Screenshots/user/ticket%20pdf.png" width="100%" alt="Ticket PDF">     \</td>     \<td align="center">       \<strong>Ticket Print Preview\</strong>\<br>\<br>       \<img src="Screenshots/user/ticket%20print.png" width="100%" alt="Ticket Print Preview">     \</td>   \</tr> \</table>

\<table>   \<tr>     \<th>Event Details and Attendee Reviews\</th>   \</tr>   \<tr>     \<td align="center">       \<img src="Screenshots/user/users%20ratings.png" width="90%" alt="Attendee Ratings and Reviews">     \</td>   \</tr> \</table>

---

## 🧰 Technology Stack

### Backend

| Technology      | Purpose                         |
| --------------- | ------------------------------- |
| Java 21         | Backend programming language    |
| Spring Boot     | Backend application framework   |
| Spring Security | Application security            |
| Spring Data JPA | Database persistence            |
| Hibernate       | ORM                             |
| JWT             | Token-based authentication      |
| BCrypt          | Password hashing                |
| Maven           | Dependency and build management |
| WebSocket       | Real-time communication support |
| REST APIs       | Frontend-backend communication  |

### Frontend

| Technology | Purpose                        |
| ---------- | ------------------------------ |
| HTML5      | Application structure          |
| CSS3       | Styling and responsive layouts |
| JavaScript | Application functionality      |
| Fetch API  | REST API integration           |

### Database and Integrations

| Technology        | Purpose                         |
| ----------------- | ------------------------------- |
| MySQL             | Relational database             |
| QR Code           | Digital ticket verification     |
| PDF Generation    | Digital ticket downloads        |
| Gemini AI         | AI-assisted event functionality |
| Swagger / OpenAPI | API documentation               |

### Development Tools

- Visual Studio Code
- Eclipse / Spring Tool Suite
- MySQL Workbench
- Postman
- Git
- GitHub
- Maven

---

## 🏗️ Project Architecture

EventFlow follows a frontend-backend architecture.

```text
                 EVENTFLOW APPLICATION
                          |
             +------------+------------+
             |                         |
        FRONTEND                    BACKEND
             |                         |
       HTML / CSS / JS           Spring Boot
             |                         |
         Fetch API                REST APIs
             |                         |
             +------------+------------+
                          |
                    SERVICE LAYER
                          |
              +-----------+-----------+
              |                       |
         Repository Layer        Security Layer
              |                       |
              +-----------+-----------+
                          |
                      MySQL DB
```

### Application Flow

1. The attendee or organizer accesses the frontend.
2. The frontend communicates with backend REST APIs.
3. Spring Security validates authentication and authorization.
4. The service layer processes business logic.
5. Spring Data JPA communicates with the MySQL database.
6. The application returns the appropriate response to the frontend.
7. Booking and ticket services generate digital ticket information and QR codes.

---

## 📂 Project Structure

```text
EMS/
│
├── .vscode/
│   └── launch.json
│
├── ems-backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── .../
│   │   │   │       ├── config/
│   │   │   │       ├── controller/
│   │   │   │       ├── dto/
│   │   │   │       ├── entity/
│   │   │   │       ├── exception/
│   │   │   │       ├── repository/
│   │   │   │       ├── security/
│   │   │   │       └── service/
│   │   │   │
│   │   │   └── resources/
│   │   │       └── application.properties
│   │   │
│   │   └── test/
│   │
│   ├── pom.xml
│   └── ...
│
├── ems-frontend/
│   ├── css/
│   ├── js/
│   ├── images/
│   ├── index.html
│   └── ...
│
├── Screenshots/
│   ├── admin/
│   └── user/
│
├── .gitignore
├── LICENSE
└── README.md
```

*Note: The package and frontend subfolder names above illustrate the logical organization. Adjust them if your actual source folders use different names.*

---

## ⚙️ Installation and Setup

Follow these steps to run EventFlow locally.

### 1. Prerequisites

Install the following software:

- Java JDK 21
- Apache Maven
- MySQL Server
- MySQL Workbench (optional)
- Visual Studio Code or Spring Tool Suite
- Git

Verify your installations:

```bash
java -version
mvn -version
mysql --version
git --version
```

### 2. Clone the Repository

```bash
git clone https://github.com/Sunilgowda2003/EventFlow.git
```

Navigate to the project directory:

```bash
cd EventFlow
```

### 3. Configure the Database

Open MySQL Workbench or the MySQL command-line client.

Create the database:

```sql
CREATE DATABASE ems_db;
```

Configure the database connection in your backend configuration.

Example configuration:

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/ems_db}
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD}
```

Set the actual database username and password through environment variables.

Ensure that your application's JPA schema configuration is appropriate for your database before starting the backend.

### 4. Configure Environment Variables

Configure the required environment variables for your local environment.

Example:

```env
DB_URL=jdbc:mysql://localhost:3306/ems_db
DB_USERNAME=root
DB_PASSWORD=your_database_password
JWT_SECRET=your_secure_jwt_secret
GEMINI_API_KEY=your_gemini_api_key
```

Use the variable names expected by your actual application configuration. Do not commit real passwords, API keys, or JWT secrets to GitHub.

### 5. Run the Backend

Open a terminal and navigate to the backend directory:

```bash
cd ems-backend
```

Build the application:

```bash
mvn clean install
```

Start the Spring Boot application:

```bash
mvn spring-boot:run
```

The backend will run on the configured application port.

Default Spring Boot port:

```text
http://localhost:8080
```

### 6. Run the Frontend

Open another terminal and navigate to the frontend directory:

```bash
cd ems-frontend
```

Open the frontend's main HTML file using Visual Studio Code Live Server or your configured local static web server.

Make sure the frontend API base URL points to the running backend.

### 7. Access the Application

Open the frontend URL provided by your local development server.

Register an account to explore the attendee experience. Organizer access should use an authorized organizer account configured for your application.

---

## 🔐 Authentication and Authorization

EventFlow uses JWT-based authentication to protect application endpoints.

### Authentication Flow

1. Users register or log in.
2. The backend validates the submitted credentials.
3. Passwords are securely stored using BCrypt hashing.
4. The backend issues a JWT after successful authentication.
5. The frontend uses the token when making protected API requests.
6. Spring Security validates the token and the user's permissions.

### Role Management

The application separates attendee and organizer functionality.

- Attendees can discover events and manage their own bookings.
- Organizers can manage events and access organizer functionality.
- Public registration does not allow users to assign themselves privileged roles.

---

## 🎫 Booking and Ticket Workflow

```text
        Discover Events
               |
          Select Event
               |
       Choose Ticket Tier
               |
        Apply Promo Code
               |
        Booking Process
               |
      Payment Simulation
               |
       Booking Confirmation
               |
       Generate QR Ticket
               |
        Download PDF
               |
         Event Check-In
```

**Payment note:** The project demonstrates a simulated payment and booking workflow. It should not be considered a production-ready payment gateway integration.

---

## 📡 API Documentation

The backend exposes REST APIs for communication between the frontend and backend.

Swagger / OpenAPI documentation is included in the project.

When the backend is running, check the configured Swagger UI endpoint. The common Springdoc Swagger UI path is:

```text
http://localhost:8080/swagger-ui/index.html
```

The actual endpoint depends on the backend configuration.

---

## 🧪 Security and Functional Validation

The following application behaviors were tested during development:

| Test Case                                        | Result                 |
| ------------------------------------------------ | ---------------------- |
| Public registration with an attempted admin role | Attendee role enforced |
| Unauthorized access to another user's booking    | Forbidden response     |
| Booking owner cancellation                       | Successful             |
| Downloading a cancelled ticket PDF               | Rejected               |
| Active booking ticket PDF download               | Successful             |
| Frontend JavaScript syntax validation            | Passed                 |
| Dashboard and booking interactions               | Verified               |
| Attendee details and CSV export                  | Verified               |

These checks cover selected application scenarios and do not represent a complete security audit or exhaustive regression test.

---

## 🚀 Future Enhancements

- Integrate a production payment gateway.
- Deploy the application to a cloud platform.
- Add automated backend and frontend testing.
- Introduce email and SMS ticket notifications.
- Improve organizer reporting and analytics.
- Add advanced event recommendation capabilities.
- Implement additional monitoring and audit logging.
- Introduce automated CI/CD deployment pipelines.

---

## 👨‍💻 Developer

**Developed by Sunil J S**

Full-Stack Developer | Java | Spring Boot | MySQL | JavaScript

This project demonstrates practical implementation of:

- Java and Spring Boot backend development.
- REST API development and integration.
- MySQL database management.
- JWT authentication and authorization.
- Frontend development using HTML, CSS, and JavaScript.
- Digital ticket generation and QR-code validation.
- Full-stack application testing and debugging.

**GitHub:** [Sunilgowda2003](https://github.com/Sunilgowda2003)

**Project Repository:** [EventFlow](https://github.com/Sunilgowda2003/EventFlow)

---

## 📄 License

This project is licensed under the **MIT License**.

See the [LICENSE](LICENSE) file for the complete license text.

---

\<div align="center">

### ⚡ EventFlow

**Discover Events. Book Experiences. Manage Everything.**

Made with ❤️ using Java, Spring Boot, MySQL, HTML, CSS and JavaScript.

**Developed by [Sunil J S](https://github.com/Sunilgowda2003)**

\</div>
