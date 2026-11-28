
# Online Notice and Resource System (ORS)

A Java Full Stack web application designed to centralize college notices, department announcements, and academic resources.

The Online Notice and Resource System (ORS) provides a common platform for students and faculty to access college updates and share academic information through a department-based portal.

## Features

- User login and registration
- Student and faculty access
- Department-wise notice and resource management
- Upload notices and academic resources
- Faculty review and approval of student submissions
- Published notices and resources
- Department-based navigation
- File attachment support
- College announcements and placement-related updates

## Technology Stack

### Frontend
- HTML5
- CSS3
- JavaScript (ES6)
- Bootstrap 5

### Backend
- Java 17+
- Spring Boot 3.x
- Spring Web
- Spring Data JPA
- Spring Security

### Database
- MySQL 8

### Tools
- Apache Maven
- Git and GitHub
- Postman
- JUnit 5
- Mockito

## Project Structure

```text
ors/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/ors/
│   │   └── resources/
│   │       ├── static/
│   │       │   ├── css/
│   │       │   ├── js/
│   │       │   ├── index.html
│   │       │   ├── login.html
│   │       │   ├── register.html
│   │       │   ├── dashboard.html
│   │       │   ├── departments.html
│   │       │   ├── department.html
│   │       │   └── placements.html
│   │       ├── templates/
│   │       └── application.properties
│   └── test/
├── uploads/
├── pom.xml
└── README.md
```

## Getting Started

### Prerequisites

Make sure the following are installed:

- Java JDK 17 or later
- MySQL 8
- Git
- Visual Studio Code or another Java IDE

### 1. Clone the Repository

```bash
git clone https://github.com/YOUR-USERNAME/online-notice-resource-system.git
```

Navigate to the project directory:

```bash
cd online-notice-resource-system
```

### 2. Configure the Database

Create a MySQL database:

```sql
CREATE DATABASE ors_db;
```

Update your database configuration in:

```text
src/main/resources/application.properties
```

Configure your own database username and password.

**Important:** Do not commit database passwords or other sensitive credentials to GitHub.

### 3. Run the Application

On Windows, run:

```powershell
.\mvnw.cmd spring-boot:run
```

Or build the project:

```powershell
.\mvnw.cmd clean package
```

### 4. Open the Application

Once the application starts, open:

```text
http://localhost:8080
```

## Application Workflow

1. Open the ORS portal.
2. Register or log in.
3. Access the dashboard.
4. Select a department.
5. View published notices and resources.
6. Upload a notice or resource.
7. Faculty members can review and approve student submissions.

## File Uploads

The application supports uploading notices and academic resources.

Uploaded files are stored locally during development. The storage structure can be extended in the future to support cloud storage solutions.

## Future Enhancements

- Email notifications for new notices
- Search and filtering of notices
- Advanced faculty and administrator dashboard
- Cloud-based file storage
- Mobile-friendly enhancements
- Improved analytics and reporting

## Author

**Ankit Kumar Mishra**

Computer Science and Engineering

## License

This project is developed for academic and educational purposes.
