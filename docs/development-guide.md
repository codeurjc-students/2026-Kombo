# Development guide

[← Back to README](../README.md)

- [Introduction](#introduction)
- [Technologies](#technologies)
- [Tools](#tools)
- [Architecture](#architecture)
  - [Domain model](#domain-model)
  - [Deployment](#deployment)
  - [Security](#security)
  - [Server architecture](#server-architecture)
  - [Client](#client)
  - [REST API](#rest-api)
- [Quality control](#quality-control)
  - [Automated tests](#automated-tests)
  - [Static code analysis](#static-code-analysis)
- [Development process](#development-process)
  - [Task management](#task-management)
  - [Git](#git)
  - [Continuous integration](#continuous-integration)
  - [Continuous delivery](#continuous-delivery)
  - [Versioning](#versioning)
- [Running and editing the code](#running-and-editing-the-code)
  - [Cloning the repository](#cloning-the-repository)
  - [Configuration (environment variables)](#configuration-environment-variables)
  - [HTTPS certificate](#https-certificate)
  - [Running the application](#running-the-application)
  - [Running with Docker](#running-with-docker)
  - [Using the tools](#using-the-tools)
  - [Running the tests](#running-the-tests)

## Introduction

Kombo is a web application with a SPA (Single Page Application) architecture. In a SPA, the browser loads a single HTML page once and, from then on, the JavaScript code changes the content of the page and requests the data from the server through a REST API, without reloading the page. The application has three parts: the client (a SPA developed with React that runs in the browser), the server (a REST API developed with Spring Boot that contains the business logic and returns the data in JSON format) and the database (MySQL).

| | |
| :--- | :--- |
| **Type** | Web SPA with REST API |
| **Technologies** | Java, Spring Boot, MySQL, JavaScript, React |
| **Tools** | Visual Studio Code, Maven, Node.js and npm, Vite, Git, GitHub, Docker, Postman |
| **Quality control** | Unit, integration and system tests of server and client (JUnit, Mockito, Testcontainers, Rest Assured, Selenium, Vitest and Testing Library), test coverage (JaCoCo and Vitest), static code analysis (SonarQube Cloud) and continuous integration (GitHub Actions) |
| **Deployment** | Docker image (client and server in one Spring Boot jar, over HTTPS) published in DockerHub, run with Docker Compose together with MySQL |
| **Development process** | Iterative and incremental, Git with GitHub Flow, task management with GitHub Issues and GitHub Projects, continuous integration with GitHub Actions |

## Technologies

- **Java 21**: programming language of the server. https://www.java.com
- **Spring Boot 4.1**: framework used to develop the server. It provides the REST API (Spring Web MVC) and the access to the database (Spring Data JPA, with Hibernate). https://spring.io/projects/spring-boot
- **Spring Security 7**: authentication (BCrypt passwords, `UserDetailsService`) and access rules by role and owner. https://spring.io/projects/spring-security
- **JJWT**: creates and validates the JSON Web Token (JWT) of the session. https://github.com/jwtk/jjwt
- **Bean Validation (Hibernate Validator)**: validates the data received by the REST API (`@Valid` and annotations such as `@NotBlank` in the DTOs). https://beanvalidation.org
- **MapStruct**: generates the code that converts the entities into the DTOs returned by the REST API (`*Mapper` interfaces). https://mapstruct.org
- **OpenPDF**: generates the PDF ticket of the orders in the server (complementary technology). Version 3, because version 4 needs Java 25. https://github.com/LibrePDF/OpenPDF
- **Spring Mail**: sends the welcome email of the new users through an SMTP server (complementary technology). https://docs.spring.io/spring-boot/reference/io/email.html
- **Mailpit**: test SMTP server for development, the tests and the Compose files. It does not deliver the emails: it shows them in a web page. https://mailpit.axllent.org
- **springdoc-openapi**: generates the OpenAPI documentation of the REST API from the controllers and offers it with Swagger UI. https://springdoc.org
- **MySQL 8.4**: relational database where the server stores the data. https://www.mysql.com
- **React 19**: JavaScript library used to develop the client. https://react.dev
- **React Router 8**: navigation between the pages of the client (SPA) and protected routes. https://reactrouter.com
- **Recharts 3**: charts of the sales (bars with axes, legend and tooltip), as React components. https://recharts.org
- **React Bootstrap 2 and Bootstrap 5.3**: responsive components of the client (navigation bar, forms, tables, alerts). https://react-bootstrap.netlify.app

## Tools

- **Visual Studio Code**: code editor, with the *Extension Pack for Java* and *Spring Boot Extension Pack* extensions. https://code.visualstudio.com
- **Maven**: dependency management and build of the server. It is used through the Maven Wrapper (`mvnw`) included in the repository. https://maven.apache.org
- **Node.js and npm**: runtime and package manager of the client. https://nodejs.org
- **Vite**: creates, runs and builds the client. In development, it forwards the requests to `/api` to the server. https://vite.dev
- **Git and GitHub**: version control and code repository. https://github.com
- **Docker and Docker Compose**: build the image of the application and run it with its database; also run the database during development and the databases of the integration tests. https://www.docker.com
- **Postman**: used to make requests to the REST API. https://www.postman.com
- **keytool**: tool of the JDK that generates the self-signed certificate (keystore) used for HTTPS. https://docs.oracle.com/en/java/javase/21/docs/specs/man/keytool.html
- **Redocly CLI**: generates the HTML documentation of the REST API from the OpenAPI specification. https://redocly.com/docs/cli
- **ESLint**: checks the JavaScript code of the client. https://eslint.org
- **SonarQube Cloud**: static code analysis service that detects bugs, vulnerabilities, code smells and duplicated code, and shows the test coverage. https://sonarcloud.io

## Architecture

### Domain model

The persistent entities of the server are in the package `es.urjc.kombo.model`. The [analysis](analysis.md) describes each attribute.

```mermaid
classDiagram
    class User {
        Long id
        String name
        String surname
        String email
        String phone
        String password
        Role role
        List~String~ addresses
    }
    class Image {
        Long id
        Blob data
        String contentType
        String text
    }
    class Ingredient {
        Long id
        String name
        String unit
        int stock
        int alertLimit
        BigDecimal unitCost
    }
    class Product {
        Long id
        String name
        BigDecimal price
        String description
        String category
        boolean active
        Map~Ingredient, Integer~ ingredients
        List~IngredientGroup~ ingredientGroups
    }
    class IngredientGroup {
        Long id
        String name
        int includedUnits
        int maxUnits
        BigDecimal extraPrice
        int quantity
        List~Ingredient~ options
        Ingredient defaultIngredient
    }
    class CategoryExtra {
        Long id
        String category
        Ingredient ingredient
        int quantity
        BigDecimal price
        int maxUnits
    }
    class IngredientChange {
        Long id
        Kind kind
        String ingredientName
        int units
        Long groupId
        String groupName
    }
    class Combo {
        List~ChoiceGroup~ choiceGroups
    }
    class ChoiceGroup {
        Long id
        String name
        int numberOfChoices
        boolean allDrinks
        List~Product~ options
        Product defaultProduct
    }
    class Order {
        Long id
        Integer orderNumber
        DeliveryType deliveryType
        String deliveryAddress
        OrderStatus status
        PaymentMethod paymentMethod
        boolean paid
        String customerName
        String customerEmail
        String customerPhone
        LocalDateTime createdAt
        LocalDateTime deliveredAt
        BigDecimal deliveryCost
        BigDecimal total
        BigDecimal cancellationFee
    }
    class OrderLine {
        Long id
        String productName
        int quantity
        BigDecimal unitPrice
        Size size
        BigDecimal sizeSupplement
        BigDecimal customizationSupplement
    }
    class OrderLineChoice {
        Long id
        Long groupId
        String groupName
        String productName
        BigDecimal customizationSupplement
    }
    class Settings {
        Long id
        BigDecimal deliveryCost
        Integer cancellationFeePercent
        BigDecimal mediumSupplement
        BigDecimal largeSupplement
    }

    Product <|-- Combo
    User "1" --> "0..1" Image
    Product "1" --> "0..1" Image
    Product "*" --> "*" Ingredient : quantity
    Combo "1" *-- "*" ChoiceGroup
    ChoiceGroup "*" --> "*" Product : options
    ChoiceGroup "*" --> "1" Product : default
    Order "*" --> "0..1" User
    Order "1" *-- "*" OrderLine
    OrderLine "*" --> "1" Product
    OrderLine "1" *-- "*" OrderLineChoice
    OrderLineChoice "*" --> "1" Product
    Product "1" *-- "*" IngredientGroup
    IngredientGroup "*" --> "*" Ingredient : options
    IngredientGroup "*" --> "1" Ingredient : default
    CategoryExtra "*" --> "1" Ingredient
    OrderLine "1" *-- "*" IngredientChange
    OrderLineChoice "1" *-- "*" IngredientChange
    IngredientChange "*" --> "1" Ingredient
```

- **Combo extends Product** (single table inheritance), so a combo can be used wherever a product is expected. `getIngredientUsage()` returns the quantity of each ingredient used when one unit is sold; a combo overrides it to add up the ingredients of the default product of each of its groups.
- **Kombos and choice groups.** A kombo is a list of `ChoiceGroup` (slots): in each one the customer chooses `numberOfChoices` products among its options (at least 1 active product that is not a kombo, chosen by the administrator; with a single option the group works as a fixed product) or, with `allDrinks`, among every active drink of each moment (no list is stored, so new drinks are offered too). Its default product is one of the options and is chosen when the customer does not change it. `ChoiceGroupService.optionsOf` is the only place that resolves the options. A kombo has at least one group and at least 2 units: the choices of all its groups. There are no fixed products outside the groups.
- **Sizes.** `Product.Size` is `SMALL`, `MEDIUM` or `LARGE`. The kombos, drinks and sides have sizes (`Product.SIZED_CATEGORIES`, deduced from the category, so no column was added and the product forms did not change). The price of a product is the price of its small size; the medium and large sizes add a supplement from `Settings` (0,50 € and 1,00 € by default), the same for every product. A kombo pays it once, never once for each product it includes. A product with sizes that arrives without a size (old carts and orders) is small.
- **Customization.** The customer can remove any ingredient of the products of `Product.CUSTOMIZABLE_CATEGORIES` (the burgers) and add the extras of their category (`CategoryExtra`: ingredient, price of each unit and most units, set by the administrator with `PUT /api/v1/admin/extras/{category}`). Any product that is not a kombo can also have groups of ingredients (`IngredientGroup`, for example the syrup of an ice cream): `includedUnits` units are included in the price, each unit above them adds `extraPrice` (`IngredientGroup.supplementFor`), up to `maxUnits` in total; without changes the product gets the included units of the default ingredient. A line (and each product chosen in a kombo) sends its `customization` (`removedIngredientIds` and `added`, with `groupId` null for an extra), and `CustomizationService.resolve` checks it against the product at that moment (strict for the orders, repaired with warnings for the quotes) and returns the `IngredientChange` list and its supplement. The changes are copied into the order (names of the ingredient and the group) and are part of the key of the line in the cart. `quantity` (what each unit uses of its ingredient) is stored for the inventory.
- **Prices.** `PricingService` is the only place where the price of a line is calculated (current price + supplement of the size + supplement of the changes of the customer, also the ones of the products of a kombo); the price sent by a client is ignored. The checkout (`OrderService`) uses it in strict mode (a wrong size or choice is a 400) and `POST /api/v1/quotes` in repair mode, for the cart, the customization screen and *Repetir pedido*: a product that is no longer on the menu is left out and a choice that is no longer valid is replaced by the default one, with a warning for the customer. The quote also gives each line its identity in the cart (`OrderLine.getKey()`: product + size + chosen products sorted; the quote returns its lines as `OrderLineDTO`, without id), so two equal kombos with different choices are two lines.
- **OrderLine** stores the name and the unit price of the product at the time of the purchase, so past orders and the cash register closing do not change if a product changes. It keeps the reference to the product for the ingredients used (inventory). It also stores the size and the supplement paid (both empty in the lines of the products without sizes and of the old orders) and, for a kombo, the chosen products (`OrderLineChoice`), which copy the id and name of the slot instead of referencing it, so the administrator can change or delete the slots without changing the past orders.
- **Expenses.** Each ingredient has the cost of one unit (`Ingredient.unitCost`, 4 decimals because a gram costs less than a cent), set by the administrator in the inventory. When an order is placed, each line keeps the cost of the ingredients of one unit (`OrderLine.unitCost`, calculated by `IngredientService.unitCostOf` with the changes of the customer), so a later change of the costs does not change the past expenses. The ingredients and orders created before the costs existed count as 0.
- **Sales.** `SalesService` returns the sales of a period for the charts of the administrator. The queries of `OrderRepository` filter, add up, group (by day or by hour) and sort in the database: only the orders that are paid and not cancelled count, by the date they were placed. Income is the total paid (with the delivery cost), expenses are the cost of the ingredients of those orders (not salaries, rent or taxes) and profit is the difference; the fee kept from a cancelled order and the food it used are left out. A kombo counts as one product, not as the products chosen in it.
- **Recommendations.** `ProductService.findRecommended` returns a page of the active products that are not in the cart, the best-selling ones at the current hour first. `ProductRepository.findRecommended` sorts them in the database by the units sold in that hour of the day, then by the units sold at any hour and then by name, with the sales of the last 30 days (`RECOMMENDATION_DAYS`). It uses the same condition as the sales charts (`OrderRepository.SOLD_ORDERS`: paid and not cancelled orders). It only sorts, never filters by sales, so there are always recommendations while a product of the menu is not in the cart. A kombo counts as one product, as in the charts.
- **Order number**: `1000 + id`, given just after the order is saved (`Order.assignOrderNumber()`), so it is unique without a counter; the column has a unique constraint.
- **Settings** has a single row with the delivery cost of home deliveries and the cancellation fee, which the administrator can change. Home deliveries with a subtotal of 25 € or more (`Settings.FREE_DELIVERY_THRESHOLD`) do not pay the delivery cost; the server always calculates it, never the client. The cancellation fee is the percentage of the total (80 % by default) that the restaurant keeps when a customer cancels a paid order that is already ready (`Settings.cancellationFeeFor`).
- **Cancelled orders** keep in `cancellationFee` the money the restaurant keeps: the fee above, or 0 when the order was in preparation, was not paid yet or was cancelled by an employee or the administrator. The rest of a paid order is given back (simulated payment), and the client shows it as *Tarjeta - Devuelto* or *Efectivo - Devuelto*. This value will be used by the cash register closing.
- The enumerations are declared inside the entity that uses them (`User.Role`, `Order.DeliveryType`, `Order.OrderStatus` and `Order.PaymentMethod`) and are stored as text.
- Images are stored in the database. They are loaded lazily, only when they are needed.

### Deployment

During development, each part of the application runs as an independent process:

```mermaid
flowchart LR
    B["Browser"] -- "HTTP :5173" --> V["Vite development server<br/>(client)"]
    V -- "HTTPS :443 (REST API, JSON)" --> S["Spring Boot<br/>(server)"]
    S -- "JDBC :3306" --> D[("MySQL<br/>(Docker container)")]
    S -- "SMTP :1025" --> M["Mailpit<br/>(Docker container)"]
```

- The browser loads the client from the Vite development server (port 5173).
- The client calls the REST API with requests to `/api`, which Vite forwards to the server over HTTPS (port 443). The data is exchanged in JSON format.
- The server only accepts HTTPS, with a self-signed certificate (see [HTTPS certificate](#https-certificate)).
- The server accesses the MySQL database (port 3306) with JDBC. The database runs in a Docker container.
- The server sends the welcome email with SMTP. By default it goes to Mailpit (port 1025, in a Docker container), which shows it at http://localhost:8025; a real SMTP server is set with the `KOMBO_MAIL_*` variables.


With Docker, the client and the server are packaged in a single image (see [Running with Docker](#running-with-docker)):

```mermaid
flowchart LR
    B["Browser"] -- "HTTPS :443" --> A["Container app<br/>Spring Boot: REST API + React client"]
    A -- "JDBC :3306" --> D[("Container db<br/>MySQL")]
    A -- "SMTP :1025" --> M["Container mail<br/>Mailpit"]
```

- The image is published in DockerHub: [`deliaml10/kombo`](https://hub.docker.com/r/deliaml10/kombo), and the Compose file of the application as an OCI artifact in [`deliaml10/kombo-compose`](https://hub.docker.com/r/deliaml10/kombo-compose). [Execution](execution.md) explains how to run it.
- The image is built in three stages (`docker/Dockerfile`): the React client is built with Node.js, its static files are copied into the Spring Boot jar, and the final image only contains the Java runtime (JRE) and the jar.
- The server returns the client for `/` and for the client routes (`SpaConfig` returns `index.html` for any path that is not a file or `/api`), so the client and the REST API share the same origin and the session cookie works without CORS.
- The container uses the time zone of Madrid (`TZ`), because the orders keep the local time and the charts group them by hour.
- Inside the container the server listens on port 8443 (a non-root user cannot use ports below 1024) and Docker Compose publishes it as port 443.

### Security

Users log in with their email and password. Passwords are stored encoded with BCrypt. Authentication is stateless: there is no HTTP session in the server.

1. The client sends `POST /api/v1/auth/login` with `{ "email", "password" }`.
2. The server checks them (`KomboUserDetailsService` loads the user, Spring Security compares the BCrypt hash) and answers with the user data and a JSON Web Token (JWT) signed with `KOMBO_JWT_SECRET`, in a cookie called `kombo_token`. The cookie is `HttpOnly` (JavaScript cannot read it, which protects it from XSS), `Secure` (only sent over HTTPS) and `SameSite=Strict` (not sent in requests started from other sites, which protects from CSRF). It expires after `KOMBO_JWT_EXPIRATION` (2 hours by default).
3. The browser sends the cookie in every request. `JwtAuthenticationFilter` validates the token and loads the user, with its role.
4. `POST /api/v1/auth/logout` deletes the cookie.

**Roles.** Every user has one role: `CUSTOMER`, `EMPLOYEE` or `ADMIN`. Customers and employees are stored in the database (the sample data creates `customer@kombo.com` and `employee@kombo.com`). There is only one administrator: `AdminInitializer` creates it when the application starts, with the email `KOMBO_ADMIN_EMAIL` and the BCrypt hash of the password `KOMBO_ADMIN_PASSWORD_HASH` (the plain password is never in the code or the configuration). Changing the variable and restarting changes the password; for the same reason, a password changed by the administrator in the profile settings goes back to the one of `KOMBO_ADMIN_PASSWORD_HASH` when the application restarts.

**Endpoints and access rules** (`SecurityConfig`, and `@PreAuthorize` and `OrderService` for the rules of each endpoint). Each user reads and changes their own account with the `/users/me` paths; the `/users/{id}` paths are only for the administrator, who can see and change the account of any user:

| Endpoint | Anonymous | Customer | Employee | Administrator |
| :--- | :---: | :---: | :---: | :---: |
| `POST /api/v1/auth/login`, `POST /api/v1/auth/logout` | ✓ | ✓ | ✓ | ✓ |
| `GET /api/v1/auth/me` (logged in user) | 401 | ✓ | ✓ | ✓ |
| `GET /api/v1/products/**` (menu, detail, picture and `/recommendations` of the cart, without the products of `exclude`) | ✓ | ✓ | ✓ | ✓ |
| `POST /api/v1/users` (sign up) | ✓ | ✓ | ✓ | ✓ |
| `PUT /api/v1/users/me`, `PUT /api/v1/users/me/password`, `PUT /api/v1/users/me/addresses`, `PUT`, `GET` and `DELETE /api/v1/users/me/image`, `GET /api/v1/users/me/orders` | 401 | ✓ | ✓ | ✓ |
| `DELETE /api/v1/users/me` (delete the account) | 401 | ✓ | ✓ | 403 |
| `GET /api/v1/users` and every `/api/v1/users/{id}` path (`GET`, `PUT` and `DELETE` of the user, addresses, picture and order history) | 401 | 403 | 403 | ✓ (403 to delete the administrator) |
| `POST /api/v1/admin/users` (create a customer or an employee) | 401 | 403 | 403 | ✓ (400 for the role `ADMIN`) |
| `/api/v1/admin/products` (`GET` also the deactivated ones, `POST`; `GET`, `PUT` and `PATCH` of `/{id}`; `PUT` and `GET` of `/{id}/image`), `/api/v1/admin/combos` (`POST`, `PUT /{id}`) | 401 | 403 | 403 | ✓ |
| `/api/v1/admin/ingredients` (inventory management: `GET` and `POST`; `GET`, `PUT`, `PATCH` with the stock and `DELETE` of `/{id}`) | 401 | 403 | 403 | ✓ (409 to delete an ingredient in use) |
| `GET /api/v1/admin/sales` (sales from `from` to `to`, the last 7 days by default, with `groupBy=DAY` or `HOUR`) | 401 | 403 | 403 | ✓ (400 if `from` is after `to`) |
| `GET /api/v1/ingredients` (inventory read by the employees and by the list of the administrator; the ones that need stock first, `?lowStock=true` only those) | 401 | 403 | ✓ | ✓ |
| `GET /api/v1/settings` | ✓ | ✓ | ✓ | ✓ |
| `PUT /api/v1/settings` (delivery cost, cancellation fee and size supplements) | 401 | 403 | 403 | ✓ |
| `POST /api/v1/quotes` (prices of a cart) | ✓ | ✓ | ✓ | ✓ |
| `POST /api/v1/orders` (checkout and counter orders; 409 without enough stock of an ingredient) | ✓ | ✓ | ✓ | 403 |
| `GET /api/v1/orders/{id}` | 401 | Only their own (403) | ✓ | ✓ |
| `GET /api/v1/orders/{id}/ticket` (PDF ticket) | Only with the code of the order (`?code=`, 401 otherwise) | Only their own (403), or with the code | ✓ | ✓ |
| `GET /api/v1/orders` and `PATCH /api/v1/orders/{id}` (order dashboard) | 401 | 403 | ✓ | ✓ |
| `PATCH /api/v1/orders/{id}` with `{ "status": "CANCELLED" }` (cancellation by the customer) | 401 | ✓ (only their orders in preparation or ready; 403 for other changes) | ✓ | ✓ |

Errors 401 (not logged in, invalid or expired token, wrong credentials) and 403 (role not allowed or data of another user) have the same `ProblemDetail` format as the rest of the errors of the REST API.

### Server architecture

The server is a Spring Boot application divided in layers (package `es.urjc.kombo`), from left to right in the diagram. A solid arrow means that a class uses another one: each layer only uses the next one (a controller never uses a repository), and a repository reads and saves its entity. Dotted arrows are the relations between entities; `OrderLine`, `OrderLineChoice`, `ChoiceGroup`, `IngredientGroup`, `IngredientChange` and `Image` have no repository, because they are saved in cascade with their order, kombo, product or user.

```mermaid
flowchart LR
    subgraph C["Controllers (controller)"]
        direction TB
        AuthController
        ProductController
        AdminProductController
        AdminIngredientController
        AdminSalesController
        UserController
        AdminUserController
        OrderController
        QuoteController
        SettingsController
    end
    subgraph S["Services (service)"]
        direction TB
        ProductService
        IngredientService
        SalesService
        UserService
        OrderService
        PricingService
        ChoiceGroupService
        SettingsService
        ImageService
        CustomizationService
    end
    subgraph R["Repositories (repository)"]
        direction TB
        ProductRepository
        ComboRepository
        IngredientRepository
        UserRepository
        OrderRepository
        SettingsRepository
        CategoryExtraRepository
    end
    subgraph M["Entities (model)"]
        direction TB
        Product
        Combo
        Ingredient
        User
        Image
        Order
        OrderLine
        ChoiceGroup
        OrderLineChoice
        Settings
        IngredientGroup
        CategoryExtra
        IngredientChange
    end

    AuthController --> UserService
    ProductController --> ProductService
    AdminProductController --> ProductService
    AdminIngredientController --> IngredientService
    AdminSalesController --> SalesService
    UserController --> UserService
    UserController --> OrderService
    AdminUserController --> UserService
    OrderController --> OrderService
    QuoteController --> PricingService
    SettingsController --> SettingsService
    AdminExtraController --> CustomizationService

    ProductService --> ProductRepository
    ProductService --> ComboRepository
    ProductService --> IngredientRepository
    ProductService --> ImageService
    ProductService --> ChoiceGroupService
    ProductService --> CustomizationService
    IngredientService --> IngredientRepository
    SalesService --> OrderRepository
    UserService --> UserRepository
    UserService --> OrderRepository
    UserService --> ImageService
    OrderService --> OrderRepository
    OrderService --> UserRepository
    OrderService --> PricingService
    OrderService --> SettingsService
    PricingService --> ProductRepository
    PricingService --> ChoiceGroupService
    PricingService --> SettingsService
    PricingService --> CustomizationService
    ChoiceGroupService --> ProductRepository
    ChoiceGroupService --> CustomizationService
    CustomizationService --> CategoryExtraRepository
    CustomizationService --> IngredientRepository
    SettingsService --> SettingsRepository

    ProductRepository --> Product
    ComboRepository --> Combo
    IngredientRepository --> Ingredient
    UserRepository --> User
    OrderRepository --> Order
    SettingsRepository --> Settings
    CategoryExtraRepository --> CategoryExtra

    Combo -. extends .-> Product
    Order -. lines .-> OrderLine
    Combo -. slots .-> ChoiceGroup
    OrderLine -. choices .-> OrderLineChoice
    Product -. groups .-> IngredientGroup
    OrderLine -. changes .-> IngredientChange
    Product -. picture .-> Image
    User -. picture .-> Image
```

| Layer | Package | Responsibility |
| :--- | :--- | :--- |
| Controllers | `controller` | Receive the HTTP requests of the REST API, check the role with `@PreAuthorize`, validate the bodies (`@Valid`) and return DTOs with the right status code. `GlobalExceptionHandler` turns the exceptions into `ProblemDetail` errors (400, 401, 403, 404, 409 and 413) |
| Services | `service` | Business logic and rules: prices, delivery cost, order statuses and cancellation, ownership of the orders, kombos, images, users. They are transactional and return DTOs |
| Repositories | `repository` | Spring Data JPA interfaces that read and save the entities; the filters and the order are done in the database with their queries |
| Entities | `model` | Persistent classes (see [Domain model](#domain-model)) |
| DTOs and mappers | `dto` | Records of the REST API and MapStruct mappers that convert the entities into them |
| Security | `security` | Spring Security configuration, the JWT cookie (`JwtService`, `JwtAuthenticationFilter`) and the users of the session (`KomboUserDetailsService`) |
| Configuration | `config` | Administrator from the configuration (`AdminInitializer`), sample data (`SampleDataLoader`), OpenAPI and the forwarding of the client routes (`SpaConfig`) |

### Client

The client is a React SPA. Its code is in `frontend/src`.

**Client architecture.** The pages show the data and react to the user; they use components, hooks and contexts for the shared parts and the services for every call to the REST API. Only the services use `httpClient.js`, so no page or component calls `fetch` directly.

```mermaid
classDiagram
    direction LR
    namespace pages {
        class HomePage
        class ProductDetailPage
        class CartPage
        class CheckoutPage
        class ProfilePage
        class OrderDetailPage
        class OrdersDashboardPage
        class AdminProductsPage
        class ProductFormPage
        class ComboFormPage
        class UsersPage
        class AdminSettingsPage
    }
    namespace components_hooks_context {
        class ProductList
        class CartRecommendations
        class CancelOrderButton
        class SearchableSelect
        class AccountForms
        class usePagedList
        class useSettings
        class useRepeatOrder
        class AuthContext
        class CartContext
    }
    namespace services {
        class productService
        class orderService
        class userService
        class authService
        class settingsService
        class httpClient
    }
    HomePage --> ProductList
    ProductList --> productService
    ProductDetailPage --> productService
    ProductDetailPage --> CartContext
    CartPage --> CartContext
    CartPage --> CartRecommendations
    CartRecommendations --> CartContext
    CartRecommendations --> productService
    CheckoutPage --> orderService
    CheckoutPage --> AuthContext
    ProfilePage --> orderService
    ProfilePage --> CancelOrderButton
    ProfilePage --> useRepeatOrder
    OrderDetailPage --> orderService
    OrderDetailPage --> CancelOrderButton
    CancelOrderButton --> orderService
    CancelOrderButton --> useSettings
    OrdersDashboardPage --> orderService
    OrdersDashboardPage --> usePagedList
    AdminProductsPage --> productService
    ProductFormPage --> SearchableSelect
    ProductFormPage --> productService
    ComboFormPage --> SearchableSelect
    ComboFormPage --> productService
    UsersPage --> userService
    AdminSettingsPage --> useSettings
    AdminSettingsPage --> settingsService
    useSettings --> settingsService
    AuthContext --> authService
    AccountForms --> userService
    productService --> httpClient
    orderService --> httpClient
    userService --> httpClient
    authService --> httpClient
    settingsService --> httpClient
```

The diagram shows the main pages and their dependencies; the table below lists every folder.


| Folder or file | Content |
| :--- | :--- |
| `main.jsx`, `App.jsx`, `routes.jsx` | Entry point, router (`createBrowserRouter`) and the routes of the application |
| `theme.css` | Design tokens: the palette, the typefaces and the Bootstrap variables, defined in a single place |
| `context/` | `AuthContext` and `AuthProvider`: session state (`user`, `loading`, `login`, `signUp`, `logout`, `refreshUser`) shared by every page; `CartContext`, `CartProvider` and `cartReducer`: the cart, kept in `sessionStorage` (emptied when the browser is closed, the user logs out or another user logs in) |
| `services/` | `httpClient.js` (common HTTP client: `credentials: 'include'`, JSON or `FormData` for file uploads, and `ApiError` with the status, the `detail` and the whole ProblemDetail) and one service per resource: `authService`, `productService`, `salesService`, `userService`, `orderService` and `settingsService` |
| `hooks/` | `usePagedList` (pages of a paginated resource, with loading, error, retry, the *Más resultados* button and a refresh without the loading state), `useDebouncedValue` (a value once it stops changing, for the search of the menu), `useRepeatOrder` (adds the products of an order to the cart), `useSettings` (delivery cost and cancellation fee), `useSaveProduct` (saves a product or kombo and then its picture) and `useNow` (current time updated every few seconds, for the waiting time of the orders) |
| `components/` | `Layout` (navigation bar, content, footer and confirmation messages), `AppNavbar`, `ProtectedRoute`, `ProductList`, `ProductCard`, `CartRecommendations` (*Te puede interesar* section of the cart, with the cards of the menu), `OrderSummary`, `UserAvatar` (profile picture or initial), `AccountForms` (personal data, picture and addresses, shared by the profile settings and the user management), `DeleteUserModal`, `ProductFormFields` and `ProductPhotoField` (shared by the forms of products and kombos), `SearchableSelect` (drop-down list that filters its options while the user writes, used to choose the ingredients of a product and the products of a kombo), `ProductCustomizer` (window to choose the products, the size and the changes of a product before adding it to the cart) and `IngredientChoices` (its parts to remove ingredients, add extras and choose the ingredients of the groups), `IngredientGroupFields` (a group of ingredients in the product form), `CategoryExtrasForm` (the extras of a category in the settings page), `CancelOrderButton` (*Cancelar pedido* button of a customer, with a confirmation window that says how much is given back), `StatusPage`, `LoadingState` and `ErrorState`, and `PeriodPicker` and `SalesCharts` (period and charts of the *Datos* page) |
| `pages/` | One component per page (see the table below) |
| `utils/` | Formats (prices, dates, minutes, order status and text to search), delivery cost, payment text and cancellation fee, the validation of the checkout, of the profile settings and of the products, kombos and extras, the data of the sales charts (`sales.js`: periods, hours and days without sales, and colours) and the customization of a product (`customization.js`: default changes, what the server receives and the text of the changes) |

**Lists.** Paginated lists show a few items and a *Más resultados* button that loads the next ones: 10 at a time in the menu, the order dashboard and the users, 12 in the products page of the administrator and 4 in *Mis pedidos*.

**Session.** The JWT is in an httpOnly cookie that JavaScript cannot read, so when the application starts `AuthProvider` asks `GET /api/v1/auth/me` who the user is. `ProtectedRoute` only shows its pages to logged in users with an allowed role: anonymous users are sent to the log in page (and back to the page they wanted after logging in) and other roles see a 403 page. The server checks the same rules; the client only avoids showing pages that would fail.

**Pages and navigation by role:**

| Route | Page | Anonymous | Customer | Employee | Administrator |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `/` | Menu with category filter (`HomePage`) | ✓ | ✓ | ✓ | ✓ |
| `/products/{id}` | Product or kombo detail (`ProductDetailPage`) | ✓ | ✓ | ✓ | ✓ |
| `/login` | Sign up and log in (`LoginPage`) | ✓ | | | |
| `/cart` | Cart (`CartPage`), with the recommendations (*Te puede interesar*) below the products, also when it is empty | ✓ | ✓ | ✓ | ✓ (without checkout) |
| `/checkout` | Checkout (`CheckoutPage`); *Pedido en mostrador* for employees | ✓ | ✓ | ✓ | |
| `/order-confirmation` | Confirmation with the order number and *Descargar ticket (PDF)*, which opens the ticket with the code of the order (`OrderConfirmationPage`) | ✓ | ✓ | ✓ | |
| `/profile` | *Mis pedidos*: profile of the customer with their last orders, which can be cancelled while they are in preparation or ready (`ProfilePage`); employees and the administrator are sent to `/profile/settings` | | ✓ | ✓ | ✓ |
| `/profile/settings` | *Mi perfil*, opened from the menu of the user in the navigation bar of every role: settings of the account (`ProfileSettingsPage`): personal data and picture, password, addresses (customers) and deletion of the account (not the administrator) | | ✓ | ✓ | ✓ |
| `/orders/{id}` | Order detail (`OrderDetailPage`): customers only their own, which they can cancel while it is in preparation or ready; every user opens its PDF ticket | | ✓ | ✓ | ✓ |
| `/orders` | Order dashboard (`OrdersDashboardPage`) | | | ✓ | ✓ |
| `/inventory` | Inventory, read only (`InventoryPage`): stock left and status of each ingredient (*Correcto*, *Stock bajo* in orange, *Agotado* in red), the ones that ran out first and then the low ones, with a switch to see only those, read again every 30 seconds | | | ✓ | ✓ |
| `/admin/users` | Users (`UsersPage`): list with *Editar* and *Borrar* for customers and employees | | | | ✓ |
| `/admin/users/new` | New user (`NewUserPage`): customer or employee with their first password | | | | ✓ |
| `/admin/users/:id` | Edit a user (`UserEditPage`): personal data, picture, addresses of customers and deletion | | | | ✓ |
| `/admin/sales` | *Datos* (`SalesPage`; its charts are downloaded only when it is opened, because their library is big): income, expenses and profit, and four charts, by hour and by day, of the chosen period: a preset until today, a week of the calendar or from a day to another | | | | ✓ |
| `/admin/settings` | Delivery cost and cancellation fee (`AdminSettingsPage`) | | | | ✓ |
| `/admin/ingredients` | Inventory management (`AdminIngredientsPage`): list with the stock left in a box that can be saved, *Modificar* and *Eliminar*, *Añadir ingrediente* at the top, low stock in orange and the ingredients that ran out in red, shown first, with the same switch as the employees to see only those | | | | ✓ |
| `/admin/ingredients/new`, `/admin/ingredients/:id` | New ingredient or change of an ingredient (`IngredientFormPage`): name, unit, stock, alert limit and cost of one unit | | | | ✓ |
| `/admin/products` | Products and kombos (`AdminProductsPage`): cards with the picture, the ingredients or the products of the kombo, *Modificar* and *Desactivar* or *Activar*; the deactivated ones in grey. A product in active kombos opens a window to remove it from each kombo (with a new price) or deactivate the kombo, and then deactivate the product | | | | ✓ |
| `/admin/products/new`, `/admin/products/:id` | New product or change of a product (`ProductFormPage`): data, category, ingredients with their quantities and picture | | | | ✓ |
| `/admin/combos/new`, `/admin/combos/:id` | New kombo or change of a kombo (`ComboFormPage`): data, price written by the administrator (with the sum of its products as a reference), active products with their units and picture | | | | ✓ |
| Any other | 404 page | ✓ | ✓ | ✓ | ✓ |

The navigation bar only shows the links of the role of the user; the pages of the administrator are in an *Administración* menu. The picture and the name of the user open a menu with their email, role, *Mi perfil* and *Cerrar sesión*. On phones and tablets the tables of the administrator (inventory and users) are shown as cards.

**Design.** The look comes from the Kombo logo: its oranges (`#f39a2b`, `#ea5d2f` and `#e5412a`) are the main colours, combined with a cool navy ink for text, a teal accent for roles and a warm off-white background. They are defined once in `theme.css`, together with the logo gradient. The logo (with transparent background) and the favicon are in `frontend/public` (`logo-horizontal.png`, `logo-icon.png`, `logo-vertical.png`, `favicon.ico`, `favicon.png` and `apple-touch-icon.png`). The headings use *Montserrat*, close to the letters of the logo, and the body text *DM Sans* (installed with npm, so they work without Internet). Buttons and orange text use a darker orange (`#cf4517`), because white text on the bright orange of the logo does not reach the WCAG AA contrast. The home page opens with an orange banner with the logo; each product card shows the picture (or the Kombo icon if it has none), its category, the name, a short description and the price in orange. Every page gives feedback: loading states (spinners and skeletons), errors with a *Retry* button, hover and keyboard focus states, and confirmation messages (for example, after logging in or out). The layout is responsive: the product grid adapts its columns, the navigation bar collapses into a menu on mobile and tables scroll horizontally. The 404, 403 and error pages use the same layout and style.

### REST API

The documentation of the REST API, generated with OpenAPI, can be seen here: [REST API documentation](https://raw.githack.com/codeurjc-students/2026-Kombo/main/docs/api/api-docs.html).

## Quality control

### Automated tests

The server and the client have unit, integration and system tests. The system tests of the REST API use HTTPS, with a temporary self-signed certificate and Rest Assured configured with `relaxedHTTPSValidation`. Every feature has the six types of tests required by the guide: server unit, server-database integration, REST API system, client unit, client-REST API integration and UI system (Selenium):

| Type | Part | Tool | Test | What it checks |
| :--- | :--- | :--- | :--- | :------------- |
| Unit | Server | JUnit and Mockito | `ProductServiceTest` | The service returns the pages of products, filters by category and by a text of the name (a blank filter is the whole menu), returns the detail of a product and of a combo (its products and the ingredients of all of them), returns the product image and fails when a product or its image does not exist, with the database mocked; management: a product is created and changed with its ingredients (an unknown or repeated ingredient is rejected) and a kombo is not changed as a product; a kombo has the category *Combos* and only active products that are not kombos, each once, with at least 2 units; a product in an active kombo is not deactivated (with the names of the kombos) and a kombo is not activated while a group has its default product deactivated or no active option (a deactivated option that is not the default does not block it); the picture of a product can have more than 1 MB; the management also finds the deactivated products; a product removed from its kombo with a new price can then be deactivated; a product is created with its groups of ingredients, and the detail says what the customer can customize (removable ingredients and extras of the burgers, groups; a drink only with groups); the recommendations are asked for the current hour and the last 30 days, without the sort of the request |
| Unit | Server | JUnit and Mockito | `CustomizationServiceTest`, `PricingServiceTest` | The administrator replaces the extras of a customizable category (not of the drinks; ingredients that exist, each once); a group of ingredients needs its default among its options and enough units, and only pays the units above the included ones; the changes of the customer: a burger without an ingredient and with extras pays them, a wrong change is a 400 in an order and is left out with a warning in a quote, a group gets its default without changes, pays the units above the included ones and cannot have more than its most units or other ingredients, and a drink cannot be customized; the changes are added to the price and to the key of the line, also in the products of a kombo |
| Unit | Server | JUnit and Mockito | `UserServiceTest` | The sign up saves a customer with the encoded password, removes the spaces around the name and the email, stores empty optional fields as null and rejects an email that is already registered; the personal data changes but not the email (404 for an unknown user); the password changes only with the right current password; the addresses are replaced without blanks or repetitions; the picture is stored, read (404 without picture) and deleted; deleting an account keeps the orders without the customer, and the account of the administrator cannot be deleted, with the database mocked; the administrator creates an employee or a customer with the encoded password and a registered email is rejected |
| Unit | Server | JUnit | `ImageServiceTest` | A picture keeps its content and takes its type from its first bytes (JPEG, PNG, GIF and WebP), not from the type sent by the browser; an SVG or another file that is not a picture, an empty file is rejected, and each kind of picture has its own limit (1 MB for profile pictures and 10 MB for products and kombos, 413); the content is read back |
| Integration | Server | JUnit and Testcontainers | `ProductServiceIT` | The service returns the active products, searches them by name (also inside a category), the combos in their category, the pages, the detail of products and combos and the images stored in a real MySQL database (without sample data); management in a real MySQL database: a product is stored with its ingredients and changed, a kombo is stored with its products and they are replaced, a product is deactivated only when no active kombo includes it (and leaves the menu), and the list of the administrator filters by active and kombo; a kombo whose deactivated option is not the default is activated again and does not offer that option; the kombo keeps the new price and only its other products after the product is removed, and the product is deactivated; a product keeps its groups of ingredients in a real MySQL database and its changes replace them; the extras of a category are offered in its products and not in the drinks; the recommendations are sorted by the sales at this hour (not the ones of another hour, cancelled, not paid or older than 30 days), then by the sales of the whole day, and the next ones take the place of the ones in the cart |
| Integration | Server | JUnit and Testcontainers | `UserServiceIT` | The sign up stores the customer with a BCrypt password in a real MySQL database and rejects a repeated email without saving it; the new personal data, the new password (encoded), the list of addresses and the profile picture are stored in the database, and the picture is deleted; deleting an account deletes the user and keeps their orders without the customer data; an employee created by the administrator is stored with their role and a BCrypt password |
| Integration | Server | JUnit and Testcontainers | `SampleDataLoaderIT` | The sample data (products, combos, ingredients, users of each role with encoded passwords and orders) is loaded once, with finished orders every day of the last two months |
| Integration | Server | JUnit and Testcontainers | `SampleDataDisabledIT` | With `kombo.sample-data.enabled=false` no sample data is loaded, and the only user is the administrator created from the configuration |
| System | Server | JUnit and Rest Assured (HTTPS) | `AdminProductApiIT` | The administrator creates a product with an ingredient (201, `Location`) shown in the menu; wrong fields and an unknown ingredient return 400; a kombo is created and changed (and not as a product, 400); a kombo with another kombo or less than 2 units returns 400; a product in an active kombo returns 409 with the ids and names of the kombos, leaves the menu when it is deactivated (the administrator still sees it) and the kombo is not activated while it includes it (409); a kombo with a deactivated option that is not its default is activated again, but not when the default is deactivated (409 with only the default); a picture of 2 MB is accepted for a product and one of more than 10 MB returns 413, while a profile picture of 2 MB returns 413; the ingredients are read; anonymous users get 401 and employees 403. The products created are deleted after each test; a product removed from its kombo with `PUT` and a new price (400 if fewer than 2 units are left) can then be deactivated |
| System | Server | JUnit and Rest Assured | `ProductApiIT` | The REST API returns the pages of sample products, the category filter, the search by name (ignoring upper case and accents, also inside a category), a page of a category, the product detail, the detail of a combo with its products and ingredients, the product image and the 400 and 404 errors; the recommendations are 4 by default, without the excluded products (the next ones take their place) or the deactivated ones, and a wrong id is a 400 |
| System | Server | JUnit and Rest Assured (HTTPS) | `UserApiIT` | Every new account (sign up or created by the administrator) receives one welcome email, read from a real SMTP server (Mailpit in Testcontainers), and a repeated email none. Sign up: 201 with the `Location` header and without the password, the new customer can log in, 409 with a registered email, 400 with the invalid fields named in the detail, and the role cannot be chosen. Account: the personal data changes but not the email (400 with invalid fields, 401 without session); the password changes and the old one stops working (400 with a wrong current password); addresses added and deleted (400 for a blank one); the picture is uploaded, read (`no-cache`) and deleted (400 for a file that is not a picture, 413 for more than 1 MB); the account is deleted with the cookie and cannot log in again; the administrator changes the data, addresses and picture of any user and deletes any account but their own (403), and a customer gets 403 for the `/users/{id}` paths; the administrator creates an employee (201, `Location`, without the password) who can log in, gets 400 for the role `ADMIN` and 409 for a registered email, and anonymous users (401) and employees (403) cannot create users |
| Unit | Server | JUnit and Mockito | `IngredientServiceTest` | What an order uses of each ingredient (recipe for each unit, without the removed ingredients, with the extras and the ingredients chosen in the groups, also in the products of a kombo), an order takes it from the stock or takes nothing without enough stock, the products without stock leave the menu and come back with stock (also the kombos), the inventory of the employees keeps the order of the database with the status of the stock, and an ingredient in use is not deleted; the cost of a line is the one of its ingredients with the changes of the customer |
| Unit | Server | JUnit | `JwtServiceTest` | The JWT is created and validated, tokens with another key, expired or malformed are rejected, and the cookie is `HttpOnly`, `Secure` and `SameSite=Strict` |
| Unit | Server | JUnit and Mockito | `OrderServiceTest` | Dashboard: the orders of some statuses (or all) and from a date; the status only moves forward until the order is delivered or cancelled, a cash order is delivered only when it is paid and is marked as paid only once (never as not paid, never when cancelled), an update needs a change and an order that exists. Counter orders of an employee without email or phone, which customers and anonymous users must give. A customer can only read their own orders; employees and the administrator can read any order. Placing an order copies the current name and price of each product, gives the number `1000 + id`, adds the delivery cost only to home deliveries below 25 €, marks card payments as paid, saves the order in the history of a customer (not of an employee), and rejects a home delivery without address and a product that is not on the menu, with the database mocked; a new delivery address is saved in the profile of the customer only once, and the history of a user is read page by page (404 for an unknown user); the phone is required only for home deliveries, whoever places the order; a customer cancels their order in preparation without a fee, or a paid ready order paying the percentage of the settings (nothing if it is not paid), only their own orders and only with that change (403), and not a finished order (409); the restaurant cancels without a fee |
| Unit | Server | JUnit and Mockito | `EmailServiceTest` | The welcome email has its subject, sender and recipient and greets the user by their name, in plain text and HTML (a name cannot add HTML), with the text of their role, and an error of the SMTP server does not reach the sign up |
| Unit | Server | JUnit, Mockito and OpenPDF | `TicketServiceTest` | The PDF ticket (its text read back from the PDF) has the restaurant, the order number, the delivery, the customer, the products with their size, choices and changes, the subtotal, the delivery cost (*Gratis* when it is free), the total and the payment, also of a cancelled order; the employees and the administrator get any ticket, a customer only theirs, and without session only the code of the order opens it |
| Unit | Server | JUnit and Mockito | `SalesServiceTest` | The profit is the income without the cost of the ingredients (rounded to cents), the period includes both days, the report by day and by hour uses its own queries, the last 7 days without dates and a period that ends before it starts is rejected |
| Unit | Server | JUnit and Mockito | `SettingsServiceTest` | The settings are created with the default delivery cost (2,50 €), the administrator changes it, and only home deliveries below the free delivery threshold pay it; the cancellation fee is 80 % by default (also when the database has no value), changed by the administrator and rounded to cents |
| Integration | Server | JUnit and Testcontainers | `IngredientServiceIT` | In a real MySQL database: an order takes what it uses with the changes of the customer and a cancelled one gives nothing back, the products without stock leave the menu until there is stock again (not the ones deactivated by hand), an order without enough stock is rejected, an ingredient in use is not deleted and the past orders keep its name, and the inventory of the employees shows first the ingredients that ran out, then the low ones and then the rest (each group by name), or only the first two groups with the filter |
| Integration | Server | JUnit and Testcontainers | `SalesServiceIT` | In a real MySQL database: the paid orders are added up by day and by hour, without the cancelled ones, the ones that are not paid and the ones out of the period; the expenses, the best-selling products sorted with their units, a period without sales, and an order keeps the cost of its ingredients when the inventory changes |
| Integration | Server | JUnit and Testcontainers | `OrderServiceIT` | A placed order is stored in a real MySQL database with its lines, a unique number and the price and name of the product at the time of the purchase, which do not change when the product changes; a customer finds only their orders, the newest first, and keeps the new delivery address in a real MySQL database; the dashboard finds the orders of the statuses oldest first and only the finished orders of today, and the changes of status and payment are stored; the fee of a ready order cancelled by its customer is stored The PDF ticket of an order stored in the database is made with its lines and opened with the code given at the checkout. |
| System | Server | JUnit and Rest Assured (HTTPS) | `OrderDashboardApiIT` | Employees read the pending orders oldest first and the finished ones; a cash order is prepared, not delivered before it is paid (409), charged and delivered, and is the most recent finished order of today (none from tomorrow, 400 for a wrong date); a cancelled order cannot change (409), an empty or wrong change returns 400 and an unknown order 404; anonymous users get 401 and customers 403; an employee places a counter order with only the name of the customer, and an anonymous user still needs an email |
| System | Server | JUnit and Rest Assured (HTTPS) | `OrderApiIT` | Whole checkout through HTTP: a customer places a home delivery (201, `Location`, prices and delivery cost from the server) and finds it with `GET /orders/{id}` and in their history; an anonymous order paid by card; 400 without address or with invalid fields; 403 for the administrator; only the administrator changes the delivery cost, which is used by the next orders; `GET /users/me/orders` returns the history of the logged in customer (newest first, 401 without session) and the new address is in their profile; another customer gets 403 for the order and an empty history; the phone is optional except for home deliveries (400); a customer cancels their order in preparation (fee 0, 409 the second time) and a paid ready one with the fee of the settings; 403 for another order or another change and 401 without a session; the administrator changes the cancellation fee (400 above 100); an order keeps the changes of the customer (removed ingredient and 2 bacon) with the price of the extras, and a change that the product does not allow (water, too many units) returns 400 `GET /orders/{id}/ticket` answers a PDF (`application/pdf`, `ticket-<number>.pdf`) to the code of an anonymous order, to the employees and to the customer of the order, and 401 without session or with a wrong code, 403 to another customer and 404 for an order that does not exist. |
| System | Server | JUnit and Rest Assured (HTTPS) | `AdminExtraApiIT`, `QuoteApiIT` | The administrator reads the extras of the burgers, replaces them and the customer sees them in the detail of a burger; a category without extras (the desserts), an ingredient that does not exist and a wrong number of units return 400; anonymous users get 401 and customers 403; a quote prices the syrup of the ice cream (1 included), gives the default syrup without changes and adds the extra of the burger of a kombo to its price |
| Unit | Server | JUnit and Mockito | `AdminInitializerTest` | The administrator is created or updated with the BCrypt hash of the configuration, and a plain password is rejected |
| System | Server | JUnit and Rest Assured (HTTPS) | `AdminIngredientApiIT` | The administrator creates, changes, writes the stock of and deletes an ingredient (201, `Location`, 204) and finds it with the filter of `GET /api/v1/ingredients` when it is low, wrong data is a 400 and an ingredient in use a 409 with its products, an order takes its ingredients from the stock, a product without stock leaves the menu and comes back, employees read `GET /api/v1/ingredients` with the ingredients that need stock first and filter them with `lowStock`, but cannot change it (403), customers get 403 and anonymous users 401 |
| System | Server | JUnit and Rest Assured (HTTPS) | `AdminSalesApiIT` | The sample data has sales every day of the last two months, the hours of a day add up its summary, a paid order counts until it is cancelled (and a cash order not paid does not), 400 with wrong dates or grouping, and only the administrator sees the sales (401 and 403) |
| System | Server | JUnit and Rest Assured (HTTPS) | `AuthApiIT` | Log in (cookie `HttpOnly`, `Secure` and `SameSite=Strict`), wrong credentials (401), `me` with and without session, invalid token (401) and log out |
| System | Server | JUnit and Rest Assured (HTTPS) | `SpaForwardingIT` | The server returns the client (`index.html`) for `/` and for the client routes, and keeps the 404 of unknown REST API endpoints and missing files |
| System | Server | JUnit and Rest Assured (HTTPS) | `AccessRulesApiIT` | 401 without login, 403 with a role that is not allowed, 403 for the `/users/{id}` paths to every user but the administrator (also with their own id), 403 for the order of another customer, and access of the owner (with `/auth/me` and `/users/me/orders`), employees and administrator |
| Unit | Client | Vitest and Testing Library | `ProductList.test.jsx`, `ProductCard.test.jsx` | The *Añadir* button of a card adds the product or opens the window to choose its size and products, and then becomes a counter of the units in the cart (all its sizes) with *+* and *−*, back to *Añadir* without units; the menu shows the products and their prices, filters by category (with the buttons and with the *Categorías* menu of small screens) and goes back to the whole menu with *Todo*, searches while the user writes (also inside a category) and shows a message when nothing matches, loads more pages, links each card to its detail page, shows errors with *Retry*, the empty state and the image fallback, with the service mocked and a virtual DOM; the customization window removes an ingredient of a burger and adds extras up to their most units, chooses the syrup of an ice cream starting with the default one, and customizes the burger chosen in a kombo |
| Unit | Client | Vitest and Testing Library | `AdminProductsPage.test.jsx`, `ProductFormPage.test.jsx`, `ComboFormPage.test.jsx`, `productValidation.test.js` | The products page shows every product and kombo with their ingredients or products, the deactivated ones in grey, deactivates and activates them; a product in active kombos opens a window with those kombos and a link to change each one (it closes when one is opened and opens again with the next try), and a kombo with a deactivated product and other errors are explained in the card of the product; the product form creates a product with its ingredients and a picture of 2 MB, starts with the data of a product, shows the wrong fields and a picture of more than 10 MB without calling the server, shows the errors of the server, keeps the product when the picture fails and sends a kombo to its own form; the kombo form offers only active products that are not kombos, shows the sum of their prices, creates and changes a kombo and asks for at least 2 units; the validation of each field; the window of a product in active kombos loads them, removes the product from a kombo with a new price (a wrong price cannot be saved), also when it is the only option of a group (the group is removed) or the default product (the first option left takes its place), offers *Desactivar kombo* only to a kombo that would keep fewer than 2 products and, when no kombo is left, deactivates the product; loading and saving errors; the product form adds a group of ingredients, checks it (options, default, units) and sends it, and starts with the groups of the product |
| Unit | Client | Vitest and Testing Library | `SearchableSelect.test.jsx` | The list opens with every option, filters them while the user writes without taking into account upper case or accents, chooses an option with the mouse or the keyboard, closes with Escape and shows the chosen option again when the user leaves without choosing |
| Unit | Client | Vitest | `httpClient.test.js`, `authService.test.js`, `productService.test.js`, `userService.test.js` | The HTTP client sends the cookie (`credentials: 'include'`), JSON and `FormData` (multipart) and turns errors into `ApiError`; each service calls its endpoints (also the account, addresses, picture and deletion of the user) |
| Unit | Client | Vitest and Testing Library | `ProfileSettingsPage.test.jsx`, `profileValidation.test.js` | The settings show the name, email and tabs of each role (no addresses for employees, no deletion for the administrator); the personal data is saved on its own (the email cannot be changed, *Volver a mis pedidos* saves nothing, wrong fields and server errors are shown); the password changes and the wrong current password is marked; a picture is uploaded or removed and a file that is not a picture or is too big is rejected; addresses are added (not empty or repeated) and deleted; the account is deleted only after the confirmation, which closes the session; the validation of each field |
| Unit | Client | Vitest and Testing Library | `OrdersDashboardPage.test.jsx`, `format.test.js` | The dashboard shows the pending orders oldest first with the minutes they have been waiting (red after 10, and they keep counting) and the finished ones of today with their time, and reads both lists again every 30 seconds without hiding them or closing an open confirmation; it marks an order as ready, charges a cash order (which is delivered only when paid), delivers it and cancels it after the confirmation, reloading the lists; 409 and other errors, empty lists and the counter order button; only for employees and the administrator. The minutes and times are formatted; the changes of a line are written as *sin lechuga, extra de bacon ×2*, also in the products of a kombo Every order of the dashboard has its *Ticket* button. |
| Unit | Client | Vitest and Testing Library | `AdminIngredientsPage.test.jsx`, `IngredientFormPage.test.jsx`, `InventoryPage.test.jsx`, `ingredientService.test.js`, `ingredientValidation.test.js`, `stock.test.js` | The administrator sees low stock in orange and the ingredients that ran out in red, first, filters them with the switch, saves the stock (checked first), the list is read again every 30 seconds, an ingredient in use explains why it cannot be deleted, and an ingredient is added and changed; the employees see the stock and the status of each ingredient read only in the order of the server and filter the ones that need stock with the switch; the service calls the right paths |
| Unit | Client | Vitest and Testing Library | `SalesPage.test.jsx`, `salesService.test.js`, `sales.test.js` | The administrator sees the summary and the four charts (checked with their tables) of the last week, changes to the other presets, to a week of the calendar and to the days between two dates (a wrong period is explained and not asked for), a period without sales, an error with *Reintentar*, and the 403 page for the other roles; the weeks start on Monday, the periods until today (also at the end of a month), the hours and days without sales are 0 and each product has its colour |
| Unit | Client | Vitest and Testing Library | `AuthProvider.test.jsx` | The session is read on startup, and log in, sign up (which logs in afterwards) and log out update it |
| Unit | Client | Vitest | `cartReducer.test.js` | The logic of the cart: add, sum the units of the same product, change the units (0 removes the product, at most 99), remove, empty, count and subtotal without rounding errors; the cart keeps the changes of the customer, also none in a line priced since the customization exists |
| Unit | Client | Vitest and Testing Library | `CartProvider.test.jsx` | The cart adds products, changes their units, removes them and empties, is kept in `sessionStorage` (it survives a reload, not the end of the session: it is emptied when the user logs out or another user logs in, and kept when an anonymous user logs in) and starts empty or skips the items when the stored cart is not valid |
| Unit | Client | Vitest and Testing Library | `CartPage.test.jsx` | The cart page shows the products and only the subtotal (the delivery type is chosen in the checkout) with a note on the delivery cost of home deliveries, changes the units and removes products, the empty cart, the cart when the delivery cost cannot be loaded and the administrator without the checkout button; a recommended product is added with one click (or from its window) to the list and the next one takes its place, an empty cart has recommendations too, and the cart works without the section when it cannot be loaded |
| Unit | Client | Vitest and Testing Library | `CheckoutPage.test.jsx`, `checkoutValidation.test.js`, `orderService.test.js`, `delivery.test.js` | The checkout places a home delivery paid by card (without sending the card data), shows the order number and empties the cart; it shows the wrong fields, starts with the data of the customer, pays in cash, shows the server errors and sends an empty cart back to the cart page; the validation of each field and the simulated card; the order and settings services (also the dashboard filters and the change of an order); an employee places a counter order with only the name of the customer and without card data, and goes to the orders from the confirmation; a customer sees their saved data instead of the form (with *Cambiar*), the form opens when the saved data is not complete, the page waits for the session, and a saved address or a new one (which reads the session again) is chosen; the phone is optional except for home deliveries, also in counter orders; the changes of a line of the cart are sent as its customization The confirmation opens the ticket with the code of the order, and the service builds the URL of the ticket. |
| Unit | Client | Vitest and Testing Library | `AdminSettingsPage.test.jsx` | The administrator changes the delivery cost and the cancellation fee; errors when it cannot be loaded or saved; the page is only for the administrator; the administrator changes the extras of the burgers, and a repeated extra or one without ingredient is not saved |
| Unit | Client | Vitest | `customization.test.js` | The products that can be customized, the default changes, what the server receives (without zeros), the changes of a line sent again and their text |
| Unit | Client | Vitest and Testing Library | `ProductDetailPage.test.jsx` | The detail page shows the picture, price, description and ingredients, the products of a combo with links, adds the product to the cart and updates the counter of the navigation bar, and shows the image fallback, the 404 page and errors with *Reintentar* |
| Unit | Client | Vitest and Testing Library | `AppNavbar.test.jsx`, `ProtectedRoute.test.jsx` | The navigation bar shows the links of each role (the *Administración* menu for the administrator, *Inventario* for employees), opens the menu of the user (role, email, *Mi perfil* and *Cerrar sesión*) and logs out; protected routes redirect anonymous users to the log in page and show 403 to other roles |
| Unit | Client | Vitest and Testing Library | `LoginPage.test.jsx`, `ProfilePage.test.jsx`, `UsersPage.test.jsx`, `StatusPages.test.jsx` | Log in with redirection by role (employees to the order dashboard) and error messages, sign up (logged in and sent to the profile, different passwords, registered email and invalid data), profile and order history, users list with pages, and the 404 and error pages |
| Unit | Client | Vitest and Testing Library | `UsersPage.test.jsx`, `NewUserPage.test.jsx`, `UserEditPage.test.jsx`, `profileValidation.test.js`, `userService.test.js` | The users list has *Editar* and *Borrar* for customers and employees but not for the administrator, and deletes a user only after the confirmation, reading the list again (or shows the error); the new user page creates an employee or a customer (not an administrator) and goes back to the list, shows the wrong fields without calling the server and the errors of the server (409, 400 and others); the edit page changes the personal data, the picture and the addresses of a customer (an employee has no addresses), deletes the user and goes back to the list, and shows the 404 page and an error that can be retried; the validation of a new user and the administrator endpoints of the service |
| Unit | Client | Vitest and Testing Library | `ProfilePage.test.jsx`, `OrderDetailPage.test.jsx` | The profile shows the last 4 orders of the customer with a link to their detail and *Más resultados*; the detail shows the products with the price paid, delivery, payment and totals, 403 for the order of another user, 404 and errors with *Reintentar*; *Repetir pedido* (in the profile and in the detail, only for customers) adds the products to the cart with the current prices; a customer cancels an order in preparation or ready from *Mis pedidos* or its detail after a confirmation that says how much is given back (all, all but the fee of the settings, or nothing if it is not paid), the payment shows *Devuelto*, and a 409 of the server is shown The detail opens the PDF ticket in a new tab, also for the employees. |
| Integration | Client | Vitest and Testing Library | `ProductList.integration.test.jsx` | The component shows the list of products obtained from the real REST API, filters the *Kombos* category, searches by name without taking into account the accents and loads the next products with *Más resultados* |
| Integration | Client | Vitest | `authService.integration.test.js` | Log in with a sample user and 401 with a wrong password, against the real REST API |
| Integration | Client | Vitest and Testing Library | `ProductDetailPage.integration.test.jsx` | The detail page shows the ingredients of a sample product, the products of a sample combo and the 404 page, with the real REST API |
| Integration | Client | Vitest | `userService.integration.test.js` | Against the real REST API: sign up of a new customer who can then log in, and 409 with a registered email; a new customer changes their personal data (not the email) and their password (400 with a wrong one), adds and deletes addresses, uploads, reads and deletes a picture (400 for a file that is not a picture) and deletes their account. It runs in Node.js instead of jsdom, because the `fetch` of Node.js only sends its own `FormData`; the administrator creates an employee, changes their data, uploads and deletes their picture and deletes them (404 afterwards), creates a customer and changes their addresses, and gets 400 for the role `ADMIN`; a customer gets 403 |
| Integration | Client | Vitest | `productService.integration.test.js` | Against the real REST API, the administrator creates a product with an ingredient and a picture of 2 MB, creates and changes a kombo, cannot deactivate its products (409 with the id and name of the kombo) until the kombo is deactivated, and the deactivated product leaves the menu; a customer gets 403. Everything created is left deactivated; a product is removed from its kombo with a new price, as the window of the products page does, and then deactivated; a kombo is activated again with a deactivated option that is not its default, but not when its default is deactivated (409); the administrator changes the extras of the burgers (the desserts have none) and creates a product with a group of ingredients, which the menu offers |
| Integration | Client | Vitest | `ingredientService.integration.test.js` | Against the real REST API, the administrator adds, changes, writes the stock of and deletes an ingredient, an ingredient in use is not deleted (409), an order takes its ingredients from the stock, and an employee reads the inventory with the low ones first and filters them, but cannot use the management (403) |
| Integration | Client | Vitest | `salesService.integration.test.js` | Against the real REST API, the administrator reads the sales of last week by day and of a day by hour, which add up the same, and an employee gets a 403 |
| Integration | Client | Vitest | `orderService.integration.test.js` | Against the real REST API, the sample employee places a counter order with only the name of the customer, finds it pending, cannot deliver it before charging it (409), charges it and delivers it, and finds it as the most recent finished order of today; a customer gets 403 for the dashboard. `test-session.js` keeps the session cookie of a new customer or of a sample user; a new customer places a take away order without a phone and cancels it (409 the second time); a burger without an ingredient and with extras is priced with its changes, a line of the cart sends them again with the same price and key, and an order with a change that the product does not allow returns 400 An anonymous order opens its PDF ticket with its code (and not without it), and the employee opens it with the session. |
| Integration | Client | Vitest and Testing Library | `CartRecommendations.integration.test.jsx` | With the real REST API, the section shows the 4 best-selling products that are not in the cart, and the next one when one of them is added; with an empty cart, the 4 best-selling ones |
| Integration | Client | Vitest and Testing Library | `CheckoutPage.integration.test.jsx` | The checkout places a home delivery paid in cash with the real REST API and shows the number and the total (with the delivery cost) calculated by the server; a new customer orders with their saved data and the new address is kept in their profile |
| Integration | Client | Vitest and Testing Library | `OrderDetailPage.integration.test.jsx` | With the real REST API, the profile of a new customer shows their order and opens its detail; another customer gets 403 for it. The tests keep the session cookie with `test-session.js`, because Node.js has no cookie store |
| System | Client | JUnit and Selenium | `ProductListE2E` | The sample products are shown on the home page of a real browser, 10 at first and the rest after *Más resultados*, the *Kombos* category shows only the 4 kombos, the search shows the products with *pollo* in their name, also inside the *Kombos* category, and the *Añadir* button of a card becomes a counter of the units in the cart, with *+* and *−* (a burger is added from the customization window) |
| System | Client | JUnit and Selenium | `CartRecommendationsE2E` | With a product in the cart, the cart page recommends 4 other products; one of them is added from its window, goes to the list of the cart and another product takes its place; an empty cart has recommendations too, and the first product added starts the list |
| System | Client | JUnit and Selenium | `LoginE2E` | A customer logs in, sees their orders and logs out; a wrong password shows an error; anonymous users are sent to the log in page |
| System | Client | JUnit and Selenium | `ProductDetailE2E` | From the menu, the detail of a product shows its picture and ingredients and adds it to the cart (kept after reloading); the detail of a combo lists its products with links; an unknown product shows the 404 page (a burger is added from the customization window) |
| System | Client | JUnit and Selenium | `CustomizationE2E` | The customer removes the lettuce of a burger and adds bacon, chooses one more syrup for the ice cream and customizes the burger of *Kombo clásico*; the prices of the window and the changes in the cart are the ones of the server; the administrator sees the extras of the burgers in the settings page, and a repeated extra is not saved |
| System | Client | JUnit and Selenium | `SignUpE2E` | A new customer signs up, is logged in on their profile and receives one welcome email (read from Mailpit, `-De2e.mailUrl` to change its address); a registered email and different passwords show an error |
| System | Client | JUnit and Selenium | `CheckoutE2E` | From the menu to the confirmation: products added to the cart, only the subtotal in the cart page, delivery cost (free from 25 €) and total in the checkout, home delivery paid by card, order number and empty cart; the checkout shows the wrong fields; the sample customer orders with their saved data and address The confirmation of an anonymous order has *Descargar ticket (PDF)*, which opens a PDF with the code of the order. |
| System | Client | JUnit and Selenium | `OrderHistoryE2E` | The sample customer sees at most 4 orders in the profile, opens one, sees its detail and repeats it; the *Repetir pedido* button of the profile fills the cart; a new customer without a phone places a take away order, cancels it from *Mis pedidos* after the confirmation and sees it cancelled |
| System | Client | JUnit and Selenium | `ProductManagementE2E` | The administrator creates a product with an ingredient, finds it in the menu, deactivates it and sees it in grey; a product of an active kombo cannot be deactivated: a window lists its kombos (the sample burger can be removed from them with a new price, and in *Kombo a tu gusto* the chicken burger becomes the default) and opens the form of one of them; the administrator creates a product and a kombo with it, removes the product from the kombo in the window with a new price, deactivates the product from the window and sees the new price and products of the kombo |
| System | Client | JUnit and Selenium | `ProfileSettingsE2E` | A new customer changes their personal data (the email is disabled) and sees it in the profile; a wrong phone is shown and not saved; changes the password and logs in with the new one; adds and deletes addresses; uploads a picture and removes it; deletes the account, which cannot log in again |
| System | Client | JUnit and Selenium | `UserManagementE2E` | The administrator creates an employee from the users page, who receives the welcome email, logs in and goes to the order dashboard; the administrator edits the name of an employee and deletes them after the confirmation |
| System | Client | JUnit and Selenium | `InventoryE2E`, `EmployeeInventoryE2E` | The administrator adds, changes and deletes an ingredient, a stock below the alert limit turns the row orange, and a product without stock leaves the menu until the stock is written again; the administrator sees the ingredients that need stock first and filters them; an employee opens *Inventario* from the navigation bar and sees the stock read only, with the ingredients that need stock first (low stock in orange), and the switch leaves only those |
| System | Client | JUnit and Selenium | `SalesE2E` | The administrator opens *Datos* from the *Administración* menu, sees the summary and the four charts with their bars, and changes to a week of the calendar and to a single day between two dates; an employee has no menu and gets the 403 page |
| System | Client | JUnit and Selenium | `OrderDashboardE2E` | The sample employee logs in to the dashboard, places a counter order from the menu with only the name of the customer, finds it pending with its waiting minutes, charges it, marks it as ready and delivers it, and finds it first in *Terminados* with its time; cancels an order after the confirmation; customers get the 403 page |

The Selenium tests share their setup in `E2ETestSupport`: headless Chrome with a fixed window size, clicks without scroll animation, and a screenshot and the HTML of the page of every failed test in `backend/target/e2e-failures` (in CI, the `e2e-failures` artifact of the run).

Statistics (25 November 2026; the screenshots below are from Phase 3):

| | Server | Client | Total |
| :--- | :---: | :---: | :---: |
| Number of tests | 242 (92 unit, 118 integration and REST API system, 32 Selenium) | 283 (252 unit, 31 integration) | 525 |
| Line coverage | 92.8 % (JaCoCo, `./mvnw verify`) | 97.8 % (unit tests, `npm run test:coverage`) | |

![Server tests execution](images/tests-backend.png)

![Server coverage](images/coverage-backend.png)

![Client tests execution](images/tests-frontend.png)

![Client coverage](images/coverage-frontend.png)

### Static code analysis

The code is analysed with [SonarQube Cloud](https://sonarcloud.io/project/overview?id=codeurjc-students_2026-Kombo) on every push, in the basic quality control workflow. The analysis includes the coverage of all the server tests and of the client unit tests (the client integration and system tests need the server running, so they are not included). The configuration is in `sonar-project.properties`.

Results of the `main` branch (25 November 2026):

| Security | Reliability | Maintainability | Security hotspots reviewed | Coverage | Duplications |
| :---: | :---: | :---: | :---: | :---: | :---: |
| A (0 issues) | C (9 issues) | A (21 issues) | 100 % | 95.9 % | 0.0 % |

![SonarQube Cloud analysis](images/sonar-overview.png)

Code size (lines of code, without blank lines and comments, measured by SonarQube Cloud on 25 November 2026):

| Language | Lines of code |
| :--- | :---: |
| Java (server) | 2,884 |
| JavaScript (client) | 4,323 |
| CSS (client) | 893 |
| **Total** | **8,100** |

![SonarQube Cloud code size](images/sonar-size.png)

## Development process

The development follows an iterative and incremental process, which follows the principles of the Agile Manifesto and is supported by some of the good practices of Extreme Programming (XP) and Kanban.

### Task management

The tasks are managed with GitHub Issues and a GitHub Projects board with a Kanban view (*Todo*, *In Progress* and *Done*). Each phase has a milestone, and each issue is closed with the pull request that completes it.

### Git

The code is stored in a Git repository on GitHub. The branching strategy is GitHub Flow:

- `main`: stable branch. No direct commits are made on it: the changes are merged through pull requests, and only if the full quality control passes.
- Feature branches: each task is developed in a branch with a short descriptive name in English (for example, `add-backend-tests`), which is merged into `main` with a pull request.

| Metric | Value (25 November 2026) |
| :--- | :---: |
| Commits in `main` | 140 |
| Branches (in GitHub) | 34 |
| Pull requests merged | 33 |

### Continuous integration

The continuous integration is done with two GitHub Actions workflows:

- **Basic quality control** (`.github/workflows/ci-basics.yml`): runs on every commit to a feature branch (and also on `main`, so that SonarQube Cloud analyses the main branch). It builds the server and runs its unit tests, builds the client, checks it with ESLint and runs its unit tests, and analyses the code with SonarQube Cloud.
- **Full quality control** (`.github/workflows/ci-full.yml`): runs when a pull request to `main` is opened or updated. It runs the unit, integration and system tests of the server and the client. The client integration tests and the Selenium tests run against the application started with `docker compose` (`docker/docker-compose-dev.yml --build`, the same image that is published, built from the code of the pull request) at https://localhost, with a `.env` file of test-only values. The `main` branch is protected so that the pull request cannot be merged if this workflow fails.

### Continuous delivery

The Docker image is published in DockerHub (`deliaml10/kombo`) by the **Continuous delivery** workflow (`.github/workflows/cd.yml`). The workflow only decides the tags; the build and the push are done by the reusable workflow `.github/workflows/docker-publish.yml` (`workflow_call`), so the logic is not duplicated:

| Trigger | Image tags | Other |
| :--- | :--- | :--- |
| Push to `main` (merged pull request) | `dev` | `docker/docker-compose.yml` published as an OCI artifact in `deliaml10/kombo-compose:dev`, pointing to the image `dev` |
| Published GitHub release (for example `0.1.0`, `v0.1.0` or `0.1`) | `0.1.0`, `0.1` and `latest` (`0.1` is the tag used by `docker/docker-compose.yml`) | Compose OCI artifacts `deliaml10/kombo-compose:0.1.0`, `deliaml10/kombo-compose:0.1` and `deliaml10/kombo-compose:latest`, all pointing to the image `0.1.0` |
| Manual run (*Actions → Continuous delivery → Run workflow*, choosing a branch and, optionally, a commit of that branch in the *commit* field; empty = its last commit) | `<branch>-<yyyymmddhhmm>-<commit>` (UTC), for example `add-login-page-202611091352-3f2a9c1` (`/` in the branch name becomes `-`) | Compose OCI artifact `deliaml10/kombo-compose:<same tag>`, pointing to that image. A commit that is not in the branch stops the run with an error |

The workflow needs two repository secrets, created in GitHub in *Settings → Secrets and variables → Actions → New repository secret* (repository administrator permissions are needed):

| Secret | Value |
| :--- | :--- |
| `DOCKERHUB_USERNAME` | DockerHub user (`deliaml10`) |
| `DOCKERHUB_TOKEN` | DockerHub access token with *Read & Write* permission, created in DockerHub in *Account settings → Personal access tokens* (never the password) |

The published Compose application can be run without cloning the repository and without configuration (see [Execution](execution.md)):

```
docker compose -f oci://docker.io/deliaml10/kombo-compose:0.1.0 up -d
```

### Versioning

Each phase ends with a version of the application, published as a GitHub release. Its Docker image and its Compose file are published in DockerHub by the Continuous delivery workflow, and [Execution](execution.md) explains how to run them.

| Version | Date | Features |
| :--- | :--- | :--- |
| 0.0.1 | 28 November 2026 | Test release, to check the release process before version 0.1 (same features as version 0.1) |
| 0.1 | 28 November 2026 | Basic features (MVP): see [Features](functionalities.md) |

The code of each Git tag has the version of its release, and `main` has the version that is being developed. For this, the version of `backend/pom.xml`, `frontend/package.json` and the image of `docker/docker-compose.yml` change just before and just after each release. As `main` is protected, both changes are done with pull requests. To publish a release (for example `0.1.0`):

1. Merge into `main` all the pull requests of the version, with the full quality control in green.
2. Pull request *before the release* (for example, branch `prepare-release-0.1.0`):
   - `backend/pom.xml`: version `0.1.0` (it was `0.1.0-SNAPSHOT`).
   - `frontend/package.json`: version `0.1.0` (`npm version 0.1.0 --no-git-tag-version` in `frontend`, which also changes `package-lock.json`).
   - `docker/docker-compose.yml`: image `deliaml10/kombo:0.1`.
   - `CHANGELOG.md`: the changes of `[Unreleased]` move to a section `[0.1.0]` with the date, and the date goes in the table above.
3. In GitHub, *Releases → Draft a new release*: create the tag `0.1.0` on `main`, use the version as title and the changelog section as description, and press *Publish release*. No other pull request is merged between step 2 and this step.
4. The Continuous delivery workflow publishes the images `deliaml10/kombo:0.1.0`, `deliaml10/kombo:0.1` and `deliaml10/kombo:latest` and the Compose artifacts `deliaml10/kombo-compose:0.1.0`, `deliaml10/kombo-compose:0.1` and `deliaml10/kombo-compose:latest`. Check it in *Actions* and in DockerHub.
5. Try it: `docker compose -f oci://docker.io/deliaml10/kombo-compose:0.1.0 up -d` and open https://localhost.
6. Pull request *after the release* (for example, branch `post-release-0.1.0`), with the next version:
   - `backend/pom.xml`: version `0.2.0-SNAPSHOT`.
   - `frontend/package.json`: version `0.2.0`.
   - `docker/docker-compose.yml`: image `deliaml10/kombo:0.2` (it exists when version 0.2 is published; until then, `docker-compose-dev.yml` runs the development version).
   - `CHANGELOG.md`: a new empty `[Unreleased]` section.

Before version 0.1, the test release 0.0.1 was published with the same steps (`0.0.1`, image `deliaml10/kombo:0.0`), to check the process.

## Running and editing the code

### Cloning the repository

```
git clone https://github.com/codeurjc-students/2026-Kombo.git
cd 2026-Kombo
```

### Configuration (environment variables)

Secrets are never in the code. The application reads them from environment variables or from a `.env` file in the root of the repository, which Git ignores. Where it is needed depends on how the application is run:

- **From the code** (server with `./mvnw spring-boot:run` and database with `docker/docker-compose-db.yml`, see [Running the application](#running-the-application)): the `.env` file **is required**, because the server and the database have no default values for the secrets.
- **With the Compose files of the application** (`docker/docker-compose.yml` and `docker/docker-compose-dev.yml`, see [Running with Docker](#running-with-docker)) and with the published Compose file ([Execution](execution.md)): the `.env` file **is optional**. Without it, they use default values only meant for a local computer; with `--env-file .env`, they use your own values.

To create it, copy the example and change the values:

```
cp .env.example .env
```

| Variable | Required to run from the code | Default value in the Compose files | Description |
| :--- | :---: | :--- | :--- |
| `KOMBO_DB_PASSWORD` | Yes | `kombo-local-password` | Password of the MySQL `root` user (the database container is created with it) |
| `KOMBO_DB_URL`, `KOMBO_DB_USERNAME` | No | `jdbc:mysql://db:3306/kombo` (fixed) and `root` | JDBC URL and user of the database (default `jdbc:mysql://localhost:3306/kombo` and `root`) |
| `KOMBO_ADMIN_EMAIL` | No | `admin@kombo.com` | Email of the administrator (default `admin@kombo.com`) |
| `KOMBO_ADMIN_PASSWORD_HASH` | Yes | Hash of the password `admin` | BCrypt hash of the password of the administrator. In `.env`, every `$` is written as `$$` (see below) |
| `KOMBO_JWT_SECRET` | Yes | A fixed key, only for a local computer | Key used to sign the session JWT, at least 32 characters (for example `openssl rand -base64 48`) |
| `KOMBO_JWT_EXPIRATION` | No | `PT2H` | Duration of the session, ISO-8601 format (default `PT2H`, 2 hours) |
| `KOMBO_SSL_KEY_STORE` | No | `file:/app/certs/kombo-keystore.p12` (set in the image) | Location of the keystore (default `file:certs/kombo-keystore.p12`, relative to the folder where the server runs) |
| `KOMBO_SSL_KEY_STORE_PASSWORD` | Yes | `kombo-local-keystore` | Password of the keystore |
| `SERVER_PORT` | No | `8443` inside the container (set in the image), published as `443` | HTTPS port (default `443`) |
| `KOMBO_SAMPLEDATA_ENABLED` | No | `true` | `false` to start without sample data |
| `KOMBO_MAIL_HOST`, `KOMBO_MAIL_PORT` | No | `mail` and `1025` (Mailpit) | SMTP server of the welcome email (default `localhost` and `1025`, the Mailpit of `docker-compose-db.yml`) |
| `KOMBO_MAIL_USERNAME`, `KOMBO_MAIL_PASSWORD` | No | Empty | User and password of the SMTP server; empty, without authentication |
| `KOMBO_MAIL_FROM` | No | `Kombo <no-reply@kombo.com>` | Sender of the emails |

**Welcome email.** `EmailService` sends it after a sign up (`POST /api/v1/users`) and when the administrator creates a user (`POST /api/v1/admin/users`), when the account is already saved. The password is never in the email. It is sent in another thread (`@Async`), so nobody waits for it, and if it fails the account is kept and the error is written in the log. By default the emails go to Mailpit and are read at http://localhost:8025, without delivering them to anyone. To send real emails, set the `KOMBO_MAIL_*` variables: with a Gmail account, `smtp.gmail.com`, port `587`, the address of the account as the user and an [app password](https://support.google.com/accounts/answer/185833) as the password (there is an example in `.env.example`).

To generate the BCrypt hash of the administrator password (with Docker, or with the `htpasswd` tool of Apache):

```
docker run --rm httpd:2.4-alpine htpasswd -nbBC 10 "" "your-password" | tr -d ':\n'
```

Docker Compose reads `$` as the start of a variable, so in the `.env` file every `$` of the hash is written as `$$` (for example `$$2y$$10$$...`). The server undoes this escape, so the same file works for Docker Compose and for `./mvnw spring-boot:run`. The `.env.example` file contains the hash of the password `admin`, only for local development.

### HTTPS certificate

The server only listens on HTTPS (port 443). For local development it uses a self-signed certificate, generated once with `keytool` (included in the JDK), from the `backend` folder, using the password of `KOMBO_SSL_KEY_STORE_PASSWORD`:

```
keytool -genkeypair -alias kombo -keyalg RSA -keysize 2048 -validity 3650 -storetype PKCS12 -keystore certs/kombo-keystore.p12 -storepass <KOMBO_SSL_KEY_STORE_PASSWORD> -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1"
```

The `certs` folder is ignored by Git. As the certificate is not signed by a known authority, the browser shows a warning the first time (*Advanced* → *Continue to localhost*), and Postman needs *SSL certificate verification* disabled. The automated tests generate their own temporary certificate (`keytool-maven-plugin` in `pom.xml`), so they need no configuration.

On Linux and macOS, port 443 needs administrator permissions: use `sudo` or change the port with `SERVER_PORT=8443` (and `KOMBO_BACKEND_URL=https://localhost:8443` for the client).

### Running the application

1. Create the `.env` file and the certificate (see the two sections above). Here the `.env` file is required: the server run from the code and `docker-compose-db.yml` have no default values for the secrets.

2. Run the database and the test SMTP server (Mailpit) with Docker (Docker Desktop on Windows and Mac, Docker and Docker Compose on Linux), from the root of the repository:

   ```
   docker compose --env-file .env -f docker/docker-compose-db.yml up -d
   ```

   If the database was created before with another password, recreate it with `down -v` (this deletes its data).

3. Run the server, from the `backend` folder (Java 21 is required):

   ```
   ./mvnw spring-boot:run
   ```

   On Windows PowerShell: `.\mvnw spring-boot:run`. The REST API is at https://localhost/api/v1.

4. Run the client, from the `frontend` folder, in another terminal (Node.js is required):

   ```
   npm install
   npm run dev
   ```

5. Open the web application at http://localhost:5173. Vite forwards `/api` to https://localhost (`KOMBO_BACKEND_URL` changes it).

### Running with Docker

To run a published version without the code, see [Execution](execution.md). With the code of the repository, only Docker is needed (Docker Desktop on Windows and Mac), and no `.env` file or certificate. From the root of the repository:

1. Run the application with one of the two Compose files:

   | File | Image | Use |
   | :--- | :--- | :--- |
   | `docker/docker-compose.yml` | `deliaml10/kombo:0.1` | Version 0.1, the last published version |
   | `docker/docker-compose-dev.yml` | `deliaml10/kombo:dev` | Last version of `main`, published by CI, or built from the local code with `--build` |

   ```
   docker compose -f docker/docker-compose.yml up -d
   docker compose -f docker/docker-compose-dev.yml up -d
   docker compose -f docker/docker-compose-dev.yml up -d --build
   ```

   These commands use default values only meant for a local computer (see [Configuration](#configuration-environment-variables)). To use your own passwords and keys, create the `.env` file and add `--env-file .env` to the command (for example `docker compose --env-file .env -f docker/docker-compose.yml up -d`). The option is needed because Docker Compose looks for the `.env` file in the folder of the Compose file (`docker/`), and the `.env` file is in the root of the repository. To start without sample data, set `KOMBO_SAMPLEDATA_ENABLED=false` (in the `.env` file or in the terminal, as in [Execution](execution.md#running-without-the-sample-data)).

2. Open https://localhost: the client and the REST API (https://localhost/api/v1, Swagger UI at https://localhost/swagger-ui.html) are served by the same container. The certificate is self-signed, so the browser shows a warning the first time.

Each Compose file runs three services:

- `db`: MySQL 8.4 with its data in a volume. Its *healthcheck* connects with the `mysql` client over TCP, so it only passes when the real server is ready (while MySQL creates the database it runs a temporary server without network), and `app` waits for it (`depends_on: condition: service_healthy`).
- `mail`: Mailpit, the test SMTP server that receives the welcome emails, shown at http://localhost:8025 (only from the same computer).
- `app`: the Kombo image, configured only with environment variables: `KOMBO_DB_PASSWORD`, `KOMBO_ADMIN_EMAIL`, `KOMBO_ADMIN_PASSWORD_HASH`, `KOMBO_JWT_SECRET`, `KOMBO_SSL_KEY_STORE_PASSWORD`, `KOMBO_SAMPLEDATA_ENABLED` and the `KOMBO_MAIL_*` ones. Each one takes the value of the `.env` file (with `--env-file .env`) or of the terminal, or else a default value only meant for a local computer. `KOMBO_DB_URL` points to the `db` service.

**HTTPS certificate in Docker.** When the container starts, `docker/entrypoint.sh` generates a self-signed keystore with `keytool` if there is none, and keeps it in the `certs` volume, so no private key is stored in the image or in Git. To use your own certificate, mount a PKCS12 keystore with the alias `kombo` in `/app/certs/kombo-keystore.p12` (or point `KOMBO_SSL_KEY_STORE` to it).

Other useful commands:

```
docker compose -f docker/docker-compose.yml logs -f app   # logs of the application (same -f for the next commands)
docker compose -f docker/docker-compose.yml down      # stops and removes the containers (the data is kept)
docker compose -f docker/docker-compose.yml down -v   # also deletes the data and the certificate
docker build -f docker/Dockerfile -t deliaml10/kombo:dev .   # builds the image without Compose
```

### Sample data

When the server starts with an empty database, it loads sample data (class `SampleDataLoader`, in `es.urjc.kombo.config`):

- 17 ingredients with their stock and the cost of one unit (*Bacon* starts below its alert limit, to show a low stock ingredient).
- 9 products in the categories *Burgers*, *Sides*, *Drinks* and *Desserts*, each one with its ingredients and quantities, and 3 combos, shown as *kombos* (*Kombo clásico*, *Kombo de pollo* and *Kombo familiar*). The names, descriptions and units of the products and ingredients are in Spanish, because the application shows them to the users; the code and the keys of the products are in English.
- A customer and an employee, with the password encoded with BCrypt (the administrator is not sample data: it is created from the configuration, see [Security](#security)):

  | Role | Email | Password |
  | :--- | :--- | :--- |
  | Customer | `customer@kombo.com` | `customer` |
  | Employee | `employee@kombo.com` | `employee` |
  | Administrator | `KOMBO_ADMIN_EMAIL` (`admin@kombo.com`) | The one of `KOMBO_ADMIN_PASSWORD_HASH` (`admin` with `.env.example` and with the default values of the Compose files) |

- 4 orders of the current day, of the customer and of anonymous users, in every status.
- About 550 finished orders of the last 60 days (until the day before), for the charts of the sales: between 6 and 13 each day, more on Fridays and weekends and at lunch and dinner time, with the products that are usually bought together, and one in 20 cancelled. They are made with a fixed seed and take nothing from the stock.
- The pictures of the products, read from `backend/src/main/resources/sample-images/` and stored in the database. The [README of that folder](../backend/src/main/resources/sample-images/README.md) lists the expected files; a product without its file is loaded without picture.

The loading is controlled by the property `kombo.sample-data.enabled` (in `application.properties`), which is `true` by default. If the database already has products, nothing is loaded again. To run the server without loading the sample data, so that the database is not modified:

```
./mvnw spring-boot:run -Dspring-boot.run.arguments=--kombo.sample-data.enabled=false
```

When the application is run from the jar, the argument is `--kombo.sample-data.enabled=false`, and as an environment variable `KOMBO_SAMPLEDATA_ENABLED=false`.

### Using the tools

- **Visual Studio Code**: open the root folder of the repository. The Java extensions detect the Maven project of the `backend` folder automatically.
- **Postman**: import the collection [kombo.postman_collection.json](api/kombo.postman_collection.json), which contains example requests to all the operations of the REST API. The `baseUrl` variable points to `https://localhost`. Disable *SSL certificate verification* in the Postman settings (self-signed certificate) and run *Auth → Log in* first: Postman keeps the session cookie and sends it in the next requests. The `email` and `password` variables choose the user.
- **Swagger UI**: with the server running, the REST API can also be tried at https://localhost/swagger-ui.html.
- **REST API documentation**: when the REST API changes, the files in `docs/api` are generated again, with the server running:

  ```
  curl -k -o docs/api/api-docs.yaml https://localhost/v3/api-docs.yaml
  npx @redocly/cli build-docs docs/api/api-docs.yaml -o docs/api/api-docs.html
  ```

### Running the tests

| Command | Folder | Tests | Requirements |
| :--- | :--- | :--- | :--- |
| `./mvnw test` | `backend` | Server unit tests | |
| `./mvnw verify` | `backend` | Server unit, integration and system tests, and coverage report (`target/site/jacoco/index.html`) | Docker running |
| `./mvnw verify -Pe2e` | `backend` | Client system tests (Selenium) | Google Chrome, and the application running: database, server and client at http://localhost:5173 (default), or the application of `docker-compose-dev.yml` with `-De2e.baseUrl=https://localhost` (as in CI) |
| `npm run lint` | `frontend` | ESLint checks of the client code | |
| `npm test` | `frontend` | Client unit tests | |
| `npm run test:coverage` | `frontend` | Client unit tests with coverage report (`coverage/index.html`), the coverage given in the statistics and in SonarQube Cloud | |
| `npm run test:integration` | `frontend` | Client integration tests | Server running (on https://localhost, or the address of `KOMBO_BACKEND_URL`) |
| `npm run coverage` | `frontend` | Client unit and integration tests with coverage report (`coverage/index.html`) | Server running |
