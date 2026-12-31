# ProcurePro – Enterprise Procurement Management System

An intelligent procurement management system that streamlines purchase requests, approval workflows, supplier evaluation, purchase orders, inventory management, and delivery tracking.

## Overview

ProcurePro is a web-based Enterprise Procurement and Purchase Request Management System developed as part of the Infosys Springboard Virtual Internship Program.

The application automates procurement operations through role-based access, multi-level approvals, intelligent supplier selection, and purchase order management. It provides a centralized platform for monitoring procurement activities, managing suppliers, tracking inventory, and generating reports.

## Features

### 1. User and Role Management
- Secure user authentication.
- Role-based access control.
- Four user roles: Admin, Employee, Department Manager, and Procurement Manager.
- User management and account status control.

### 2. Purchase Request Management
- Create and submit purchase requests.
- Validate request information.
- View and track request status.
- Maintain purchase request history.

### 3. Approval Workflow
- Department-level purchase request approvals.
- Procurement-level processing.
- Approve or reject requests.
- Role-based approval permissions.

### 4. Supplier Management
- Add and manage suppliers.
- Maintain supplier product catalogues.
- Manage active and inactive suppliers.
- Evaluate supplier performance.

### 5. Automated Supplier Evaluation
Suppliers are evaluated using a weighted scoring mechanism.

| Parameter | Weight |
|---|---:|
| Price | 35% |
| Quality | 25% |
| Delivery Performance | 20% |
| Reliability | 20% |

The system identifies suitable suppliers based on their evaluation scores and eligibility. If automatic assignment is unsuccessful, the Procurement Manager can handle the process manually.

### 6. Purchase Order Management
- Automatic purchase order generation following successful supplier assignment.
- Supplier and purchase request association.
- Purchase order status management.
- Purchase order history and tracking.
- Manual intervention when required.

### 7. Delivery Tracking
Monitor purchase order progress through the following stages:

- Generated
- Placed
- Acknowledged
- Shipped
- Delivered

### 8. Inventory Management
- Maintain product stock information.
- Allocate available stock.
- Update inventory quantities after successful allocation.
- Monitor stock availability.

### 9. Notifications
- In-application notifications.
- Approval and rejection updates.
- Procurement activity notifications.
- Notifications for issues requiring manual intervention.

### 10. Analytics and Reports
- Procurement performance monitoring.
- Purchase request statistics.
- Approval and rejection summaries.
- Supplier and purchase order insights.
- Dashboard visualizations.
- PDF and Excel report exports.

### 11. Support Management
- Users can submit support queries.
- Administrators can review and respond to queries.
- Track support requests and responses.

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React.js, JavaScript, HTML, CSS |
| Backend | Java, Spring Boot |
| Database | MySQL |
| ORM | Hibernate, Spring Data JPA |
| Security | Spring Security, BCrypt |
| API | RESTful APIs |
| Build Tool | Maven |
| Frontend Tooling | Node.js, npm, Vite |
| API Testing | Postman |
| IDE | IntelliJ IDEA / Eclipse / STS |

## System Architecture

The application follows a layered architecture:

1. **Presentation Layer** – React-based user interface and dashboards.
2. **Controller Layer** – Handles REST API requests.
3. **Service Layer** – Implements business logic and procurement workflows.
4. **Repository Layer** – Performs database operations using Spring Data JPA.
5. **Database Layer** – Stores application data in MySQL.

## Procurement Workflow

```text
Employee
   |
   v
Create Purchase Request
   |
   v
Department Manager Approval
   |
   +---- Rejected
   |        |
   |        v
   |     Request Rejected
   |
   v
Request Approved
   |
   v
Supplier Evaluation
   |
   v
Automatic Supplier Selection
   |
   +---- Assignment Successful
   |          |
   |          v
   |     Generate Purchase Order
   |
   +---- Assignment Failed
              |
              v
      Procurement Manager
        Manual Intervention
   |
   v
Delivery Tracking
   |
   v
Inventory Update
   |
   v
Analytics and Reporting
```

## Installation and Setup

### Prerequisites

- Java JDK
- Maven
- Node.js and npm
- MySQL Server
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/srija-velivela/smart-procurement-purchase-request-system.git
```

```bash
cd smart-procurement-purchase-request-system
```

### 2. Configure the Database

Create a MySQL database:

```sql
CREATE DATABASE db_procurement;
```

Configure the database credentials in the backend `application.properties` file:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/db_procurement
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD

spring.jpa.hibernate.ddl-auto=update
```

### 3. Start the Backend

Navigate to the backend directory:

```bash
cd purchase-request-app
```

Build the application:

```bash
mvn clean install
```

Run the Spring Boot application:

```bash
mvn spring-boot:run
```

### 4. Start the Frontend

Open another terminal and navigate to the frontend directory.

Install dependencies:

```bash
npm install
```

Start the development server:

```bash
npm run dev
```

Open the local URL displayed in the terminal to access the application.

## Future Enhancements

- Comprehensive audit trail and activity history.
- Enhanced procurement automation.
- ERP system integration.
- Production deployment and scalability improvements.

## Project Information

| Detail | Description |
|---|---|
| Project | ProcurePro |
| Domain | Enterprise Procurement Management |
| Program | Infosys Springboard Virtual Internship |
| Repository | [GitHub](https://github.com/srija-velivela/smart-procurement-purchase-request-system) |

---

**ProcurePro – Simplifying and Automating Enterprise Procurement.**
