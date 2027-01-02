# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added

- Kombos with groups to choose: `ChoiceGroup` entity (a group of a kombo with its options, or every active drink with *Todas las bebidas*, and a default product; a single option works as a fixed product) and `OrderLineChoice` (the product chosen for each group in an order line). `ChoiceGroupService` resolves the options of a group and checks the groups and the choices.
- Sizes (`SMALL`, `MEDIUM`, `LARGE`) for the kombos, drinks and sides, with medium and large supplements in the settings; the order lines keep the size and the supplement paid.
- `PricingService`, the only place where the price of a line is calculated (price + supplement, once for each kombo), and `POST /api/v1/quotes` to price a cart (its lines are `OrderLineDTO` without id, with the `key` of the line in the cart), used by the cart, the customization screen and *Repetir pedido*.
- Window to choose the products and the size of a kombo, or the size of a drink or side: numbered steps, options as cards with their picture and the recommended one already chosen, counters for the groups of several products, the supplement of each size, the units and the total in the button (every price from the server), size selector in the product detail and *Añadir* button in the cards of the menu, which opens that screen (a product with nothing to choose is added at once; the rest of the card still opens the detail).
- *Grupos de elección* section in the kombo form, size supplements in the settings page and the `LineDetails` component, which shows the size and the choices of a line in the cart, checkout, confirmation, order history and order dashboard.
- Sample kombos made of groups (the side and the drink to choose; the burger as a group with a single option), the new *Kombo a tu gusto* (burger to choose and *Todas las bebidas*) and a sample order line with a size and choices.
- Unit, integration and system tests of the slots, the prices, the quotes and the new screens, and Postman requests for them.
- Search in the menu: `search` parameter of `GET /api/v1/products` (the active products whose name contains the text, ignoring upper case and accents, combined with `category`), and a search box on the right of the categories of the home page that shows the products while the user writes. On small screens the categories collapse into a *Categorías* drop-down menu next to the search box.

- Product customization: the customer removes any ingredient of a burger (`Product.CUSTOMIZABLE_CATEGORIES`), adds the extras of the burgers (`CategoryExtra`: price of each unit and most units, set by the administrator in *Ajustes* with `GET` and `PUT /api/v1/admin/extras`) and chooses the ingredients of the groups of any product (`IngredientGroup`, for example the syrup of *Sundae de chocolate*: units included in the price, price of each one more and most units, set in the product form). The products of a kombo can be customized too (*Personalizar*).
- `customization` in the lines of the orders and quotes (and in each product chosen in a kombo), checked by `CustomizationService` (400 in an order, repaired with a warning in a quote); the order lines keep the changes (`IngredientChange`) and the supplement they add (`customizationSupplement`), and the changes are part of the key of the line. The cart, the checkout, the history, the order detail and the dashboard show them (*sin lechuga, extra de bacon ×2*).
- Sample data: the syrups of caramel and strawberry, the syrup of the sundae as a group and the extras of the burgers (bacon, cheddar and beef).
- Unit, integration and system tests of the customization, and Postman requests for it.

- Inventory of ingredients for the administrator (*Inventario*, `/admin/ingredients`): list sorted by name with the stock left of each ingredient in a box that can be written and saved (it is read again every 30 seconds, so it follows the orders), the ingredients below their alert limit in red (*Stock bajo* or *Agotado*), *Añadir ingrediente* at the top and *Modificar* and *Eliminar* in each row. Ingredients have no picture. REST API: `GET`, `POST`, `PUT`, `PATCH` (only the stock) and `DELETE /api/v1/admin/ingredients/{id}`.
- Every order takes from the stock what it uses (`IngredientService.consume`): the recipe of each product (or of each product chosen in a kombo) for each unit, without the ingredients removed by the customer, plus the extras added and the ingredients chosen in the groups. An order without enough stock is answered with 409 (`OutOfStockException`) and nothing is taken. A cancelled order gives nothing back.
- Products without stock of an ingredient for one unit leave the menu automatically (`Product.outOfStock`), and so do the kombos whose default product left; they come back when the administrator adds stock. A product deactivated by hand is never activated automatically, and a product cannot be activated by hand without stock (409 with the ingredients). The products page shows them with *Sin stock*.
- An ingredient used by products or by the extras of a category cannot be deleted (409 with them, `IngredientInUseException`); when it is deleted, the past orders keep its name.
- Unit, integration and system tests of the inventory, and Postman requests for it.

- Inventory for the employees (*Inventario* link, `/inventory`): stock left and status of each ingredient (*Correcto*, *Stock bajo* in orange, *Agotado* in red), read only and read again every 30 seconds. REST API: `GET /api/v1/ingredients` for employees and the administrator.
- Unit, integration and system tests of the inventory of the employees.

- Inventory of the employees and of the administrator: the ingredients that ran out come first, then the ones below their alert limit and then the rest, each group sorted by name (sorted by the database), and a *Ver solo los agotados y con stock bajo* switch (`GET /api/v1/ingredients?lowStock=true`, which the list of the administrator now uses too, with the shared `LowStockSwitch` component).

- PDF ticket of the orders (complementary technology, OpenPDF in the server): `GET /api/v1/orders/{id}/ticket` returns a till roll ticket with the name of the restaurant, the order number, the date, the delivery, the products with their size, choices and changes, the delivery cost, the total and the payment. The employees and the administrator get any ticket and a customer the ones of their orders; every order has a random `ticketCode` (also in `OrderDTO`) that lets the anonymous customer open their ticket without a session (`?code=`). *Descargar ticket (PDF)* in the confirmation and in the detail of the order, and *Ticket* in each order of the dashboard (`TicketButton`).
- Unit, integration and system tests of the PDF ticket, and Postman requests for it.

- Sales data of the administrator (*Datos*, `/admin/sales`, in the *Administración* menu): income, expenses and profit of the chosen period, and four charts made with Recharts: sales and best-selling products, by hour and by day. The period is a preset until today (1 day, 2 days, 1 week or 1 month ago), a week of the calendar or from a day to another (`PeriodPicker`). Each chart has its data in a table. REST API: `GET /api/v1/admin/sales?from=&to=&groupBy=DAY|HOUR`, which adds up in the database the orders that are paid and not cancelled.
- Cost of one unit of each ingredient (`unitCost`, *Coste por unidad* in the form of the inventory), and the cost of the ingredients in each order line, for the expenses of the sales.
- Sample data: about 550 finished orders of the last two months and the cost of the ingredients.
- Unit, integration and system tests of the sales, and Postman requests for them.

- *Te puede interesar* section in the cart: the 4 best-selling products at the current hour that are not in the cart (sales of the last 30 days), with the same cards as the menu, so they are added from there, with their size, choices and changes. When a product is added, the next best-selling one takes its place. An empty cart has the section too. REST API: `GET /api/v1/products/recommendations?exclude=`, sorted by the database with the same orders as the sales charts.
- Unit, integration and system tests of the recommendations, and Postman requests for them.

- Welcome email for the new users (complementary technology): `EmailService` sends it with Spring Mail, in plain text and HTML, when a customer signs up and when the administrator creates a customer or an employee (with a text for each role). It is sent in another thread, and an error of the SMTP server does not affect the new account.
- Mailpit, a test SMTP server that shows the emails at http://localhost:8025, in the three Compose files, and the `KOMBO_MAIL_*` variables to use a real SMTP server.
- Unit, system and UI tests of the welcome email.

### Changed

- Plan of version 0.2: welcome email on sign-up added as a second complementary technology (26 December), and no deployment, because the author takes a double degree and the deployment is the subject of her second Final Degree Project (section 10 of the guide).
- Schedule: the pending tasks of Phase 4 moved after the delay (release 0.2.0 on 28 December), the checkpoint removed and Phase 5 moved to 29 December – 4 January. *Clear the cart when the user changes* and the open kombos and sizes marked as done.
- Cart recommendations: they are the best-selling products at the current hour.
- `POST` and `PUT /api/v1/admin/ingredients` require `unitCost`.
- The Docker image uses the time zone of Madrid (`TZ`), so the orders keep the local hour (it was UTC).
- Schedule: the sales charts done on 22 December and the cash register closing moved to 23 December.
- An ingredient has low stock only when its stock is below the alert limit (it was below or equal).
- The checkout explains a 409 (some products of the cart ran out).
- Navigation bar: the pages of the administrator (*Productos*, *Inventario*, *Usuarios* and *Ajustes*) are grouped in an *Administración* menu, and the name and picture of the user open a menu with their full name, email, role, *Mi perfil* and *Cerrar sesión* (for every role), instead of the visible *Mi perfil* link and *Cerrar sesión* button.
- Inventory: low stock is shown with a soft orange shade (*Stock bajo*) and the ingredients that ran out in red (*Agotado*).
- Responsive design: the inventory and user tables become cards on phones and tablets instead of scrolling sideways, the categories of the menu use the *Categorías* menu up to tablet size, an ingredient is no longer split between the two columns of the product detail, and the waiting time of an order in the dashboard is not broken in two lines.
- The Docker build uses an image with Maven preinstalled, avoiding a separate Maven Wrapper distribution download during CI.
- The checkout calculates the prices with `PricingService` and checks the sizes and choices of each line (400 for a size the product does not have or a choice that is not an option); lines without choices get the default products.
- A product cannot be deactivated while it is an option or a default product of an active kombo (409 with the kombos); activating a kombo also checks its options and defaults.
- The cart is no longer kept between sessions: it is kept in `sessionStorage` (emptied when the browser is closed) instead of `localStorage`, and it is emptied when the user logs out or another user logs in (an anonymous user who logs in keeps it).
- The cart identifies each line by product, size and choices (`key`); carts saved before keep loading. *Repetir pedido* copies the size and choices, prices them again and warns about the replaced choices.
- A kombo has no fixed products any more: it is only its groups, and the rule of at least 2 units counts their choices. The kombo form starts with the groups *Hamburguesa*, *Acompañamiento* and *Bebida*, and the window of a product in active kombos removes it from their groups.
- Once a product is in the cart, the *Añadir* button of its card in the menu becomes a counter (*− units +*) with the units in the cart (all its sizes and choices): *+* adds one more as *Añadir* does, and *−* removes one unit of the last line of that product that was added. It replaces the *Añadido* text.

### Fixed

- The window of a product in active kombos lets the administrator remove it again, with a new price for the kombo, from every kombo that keeps at least 2 products: a group where it is the only option is removed, and where it is the default product the first option left takes its place. *Desactivar kombo* is only offered when the kombo would keep fewer than 2 products.
- A deactivated kombo can be activated again when a deactivated product is only one of the options of a group (it is not offered); only a deactivated default product or a group without active options block it. The result of activating or deactivating a product is shown in its card, so it is seen wherever the card is.
- SonarQube Cloud issues fixed: the promises of the account, product and kombo forms marked with `void` (their errors were already shown), the pattern of the email without backtracking (a domain that starts with a dot is now rejected), `equals`, `hashCode` and `toString` of `TicketFileDTO` with the content of the array, the whole lines of the height of the ticket calculated as an integer, and the random numbers of the sample orders marked as safe.

### Removed

- The fixed products of the kombos (`combo_product` table, `ComboItemDTO` and `ComboItemRequestDTO`): a fixed product is now a group with a single option. The existing database has to be recreated (`down -v`).

## [0.1.0] - 2026-11-28

Phase 3 - Version 0.1: basic features (MVP), Docker and continuous delivery.

### Added

- `.gitattributes` to normalize line endings to LF.
- Domain model entities: `User`, `Image`, `Ingredient`, `Product`, `Combo`, `Order` and `OrderLine`.
- `Combo` entity that extends `Product` and groups several products with their quantities.
- Ingredients of each product with their quantities, and calculation of the ingredients used by a product or combo.
- Spring Data repositories for users, images, ingredients, products, combos and orders.
- `ProductDTO` and `ProductMapper` with MapStruct.
- `CLAUDE.md` with the project context and working rules for AI assistants.
- Domain model section in the development guide, with a class diagram of the entities.
- DTOs (records) and MapStruct mappers for all the entities: products and combos, ingredients, images, users, orders and order lines.
- REST endpoint `GET /api/v1/products/{id}` with the detail of a product or combo (ingredients and, for combos, their products).
- Pagination (`page`, `size`, `sort`) and category filter (`category`) in `GET /api/v1/products`.
- Uniform error responses of the REST API in ProblemDetail format (400 Bad Request and 404 Not Found).
- Unit test of the frontend product service.
- Entity relationship diagram in the analysis.
- Representative sample data: 15 ingredients, 9 products, 3 combos, one user of each role (customer, employee and administrator) and 4 orders in every status.
- Pictures of the sample products read from `backend/src/main/resources/sample-images/` and stored in the database, with a README that lists the expected files.
- Property `kombo.sample-data.enabled` (default `true`) to enable or disable the loading of the sample data.
- REST endpoint `GET /api/v1/products/{id}/image` with the picture of a product.
- Content type of the images (`contentType` attribute of `Image`).
- Passwords encoded with BCrypt (`spring-security-crypto`).
- Integration tests of the sample data, enabled and disabled.
- Spring Security with BCrypt passwords, `UserDetailsService` and the roles `CUSTOMER`, `EMPLOYEE` and `ADMIN`.
- Log in with a JWT in an `HttpOnly`, `Secure` and `SameSite=Strict` cookie: `POST /api/v1/auth/login`, `POST /api/v1/auth/logout` and `GET /api/v1/auth/me`.
- A single administrator created on startup from `KOMBO_ADMIN_EMAIL` and the BCrypt hash `KOMBO_ADMIN_PASSWORD_HASH`.
- Access rules by role and ownership, with 401 and 403 errors in ProblemDetail format.
- REST endpoints `GET /api/v1/users` (administrator), `GET /api/v1/users/{id}`, `GET /api/v1/users/{id}/orders` and `GET /api/v1/orders/{id}`, which only return the data of the user themselves (or any data to the administrator, and any order to employees).
- HTTPS on port 443 with a self-signed keystore generated with `keytool`.
- `.env.example` with all the environment variables; the backend reads a local `.env` file.
- Security tests: authentication, 401 without login, 403 with a wrong role and 403 with data of another user.
- Login flow, users and orders in the Postman collection.
- Client navigation with React Router and responsive design with React Bootstrap, with the Kombo palette (orange, navy and teal) defined in `theme.css`.
- Layout with a navigation bar that changes with the role of the user, `AuthContext` with the session and protected routes by role.
- Common HTTP client (`credentials: 'include'`, `ApiError`) and one service per resource (`authService`, `productService`, `userService`).
- Pages: menu with category filter and "show more", log in, profile with the order history of the customer, users list for the administrator, and 404, 403 and error pages with the same style.
- Client unit tests of the services, the session, the navigation by role, the protected routes and every page; client integration test of the log in; Selenium test of the log in.
- Multi-stage `docker/Dockerfile`: React build, Spring Boot jar with the client inside and final image with only the JRE, run by a non-root user.
- The server returns the React client for `/` and the client routes (`SpaConfig`), so the client and the REST API share the same origin.
- `docker/docker-compose.yml` (image `deliaml10/kombo:0.1`) and `docker/docker-compose-dev.yml` (image `deliaml10/kombo:dev`, can be built locally), with MySQL healthcheck and configuration with environment variables.
- Self-signed HTTPS keystore generated on the first start of the container (`docker/entrypoint.sh`) and kept in a volume.
- Quick start with Docker in the README.
- Continuous delivery workflow (`cd.yml`) with a reusable build and publish workflow (`docker-publish.yml`): image `dev` on every push to `main`, `<version>` and `latest` on every release, and `<branch>-<date-time>-<commit>` on manual runs.
- `docker/docker-compose.yml` published as an OCI artifact (`deliaml10/kombo-compose`) with the tag `dev` on every push to `main`, and `<version>` and `latest` on every release.
- Guide to publish a release and list of the DockerHub secrets.
- Kombo logo in the navigation bar, the footer, the home banner and the log in page, and favicon (`favicon.ico`, `favicon.png` and `apple-touch-icon.png`).
- Tests of the menu by category: blank category (server unit), combos listed in their category (server-database integration), a page of a category (REST API), *Todo* button (client unit), category filter and *Más resultados* with the real REST API (client integration) and *Menús* category in a real browser (Selenium).
- Sign up: `POST /api/v1/users` (public) creates a customer with name, optional surname and phone, a unique email and a BCrypt password of 8 to 72 characters; answers 201 with the `Location` header, 400 with the invalid fields and 409 if the email is already registered (`spring-boot-starter-validation`).
- Sign up form on the log in page, next to the log in form as in the mockup: optional surname and phone, repeated password checked in the client, and log in with the new account at once (`signUp` in `AuthContext`).
- Product and combo detail page (`/products/{id}`): picture, price, description, ingredients and, for a combo, its products with links to their detail; the product cards of the menu open it.
- Cart kept in the browser (`CartContext`, `localStorage`) with an *Añadir al carrito* button on the detail page and the number of units in the navigation bar.
- Tests of the product detail (server unit of products and combos, REST API detail of a combo, client unit and integration of the page, Selenium) and of the sign up (server unit, server-database integration, REST API, client unit and integration, Selenium).
- Sign up requests in the Postman collection.
- Cart: change the units of a product, remove it and empty the cart (`cartReducer`), and a cart page (`/cart`) with the subtotal and a note on the delivery cost of home deliveries (the delivery type, the delivery cost and the total are shown in the checkout); the cart counter of the navigation bar links to it.
- Checkout `POST /api/v1/orders` (anonymous users, customers and employees; 403 for the administrator): the server takes the current prices, copies the name and price of each product into its line, calculates the delivery cost, marks card payments as paid and answers 201 with the `Location` header. The order number is `1000 + id` (unique).
- Settings with the delivery cost of home deliveries (2,50 € by default, free from 25 €): `GET /api/v1/settings` (public) and `PUT /api/v1/settings` (administrator), and the administrator page *Ajustes* (`/admin/settings`).
- Checkout page (`/checkout`): delivery type (eat in, take away or home delivery with address), contact form with validation (filled in with the data of the logged in customer) and simulated payment by card or cash; confirmation page with the order number.
- Tests of the cart and the checkout: server unit (`OrderServiceTest`, `SettingsServiceTest`), server-database integration (`OrderServiceIT`), REST API (`OrderApiIT`), client unit (cart logic, cart, checkout and settings pages), client integration with the REST API (`CheckoutPage.integration.test.jsx`) and Selenium from the cart to the confirmation (`CheckoutE2E`).
- Checkout and settings requests in the Postman collection.
- Checkout with the saved data of the customer: their contact data is shown instead of the form (with a *Cambiar* button), and a home delivery goes to one of their saved addresses or to a new one, which the server saves in their profile when the order is placed.
- `GET /api/v1/users/me/orders`: order history of the logged in user, paginated, the most recent first.
- Order detail page (`/orders/{id}`) with the products and the price paid, the delivery, the payment and the totals, and 403 for the order of another user.
- *Repetir pedido* button in the last orders of the profile and in the order detail: adds the products of the order to the cart with the current prices.
- Tests of the checkout with saved data and of the order history: server unit, server-database integration, REST API, client unit, client integration with a real session (`test-session.js`) and Selenium (`OrderHistoryE2E` and a new `CheckoutE2E` test).
- `Get my orders` request in the Postman collection.
- Profile settings page (`/profile/settings`, *Configuración* button of the profile) with a header (picture, name and email) and one tab for each group of settings, each saved on its own: *Perfil* (personal data and profile picture), *Seguridad* (password), *Direcciones* (only customers) and *Cuenta* (delete the account, not for the administrator).
- `PUT /api/v1/users/me` (name, surname and phone; the email cannot be changed) and `PUT /api/v1/users/me/password` (needs the current password; 400 if it is wrong).
- `PUT /api/v1/users/me/addresses`: the whole list of saved addresses, to add and delete them.
- Profile pictures stored in the database: `PUT`, `GET` and `DELETE /api/v1/users/me/image` (multipart, field `image`). `ImageService` accepts JPEG, PNG, GIF and WebP pictures of 1 MB at most and takes the type from the first bytes of the file, not from its name; 400 for other files and 413 for bigger ones. `UserDTO` has the `imageId` of the picture, used in its URL so the browser shows a new picture at once. The picture (or the initial) is shown in the profile, the settings and the navigation bar (`UserAvatar`).
- `DELETE /api/v1/users/me`: deletes the account with its addresses and picture and closes the session; the orders are kept for the sales, without the user, name, email and phone. The account of the administrator cannot be deleted (403).
- Administrator endpoints for any user: `GET` and `PUT /api/v1/users/{id}`, `PUT /api/v1/users/{id}/addresses`, `PUT`, `GET` and `DELETE /api/v1/users/{id}/image` and `DELETE /api/v1/users/{id}`.
- *Mi perfil* link for the administrator in the navigation bar.
- Order dashboard for employees and the administrator (`/orders`, *Pedidos* link): *Pendientes* tab with the orders in preparation and ready, oldest first, with the minutes they have been waiting (in red after 10 minutes, updated every 30 seconds); *Terminados* tab with the orders delivered and cancelled of today, most recent first, with the time they were placed; buttons to charge a cash order, mark an order as ready, deliver it (only when paid) and cancel it (with a confirmation).
- `GET /api/v1/orders` (employees and administrator): paginated, filtered by `status` (one or more) and `since` (local date and time) in the database, sorted by age (oldest first by default).
- `PATCH /api/v1/orders/{id}` (employees and administrator): `{ "status" }` and `{ "paid": true }`. The status only moves forward (in preparation → ready → delivered, or cancelled before it is delivered), an order is delivered only when it is paid, and only cash orders are marked as paid; 409 for a change that is not possible.
- Counter orders: an employee uses the menu, the cart and the checkout (*Pedido en mostrador*, *Nuevo pedido en mostrador* button of the dashboard); only the name of the customer is required and a card is paid with the card reader of the restaurant (no card data). The confirmation has an *Ir a los pedidos* button.
- Tests (the six types) of the personal data and the password, the addresses, the profile picture, the deletion of the account, the order dashboard and the counter orders: `UserServiceTest`, `ImageServiceTest`, `OrderServiceTest`, `UserServiceIT`, `OrderServiceIT`, `UserApiIT`, `OrderDashboardApiIT`, `ProfileSettingsPage.test.jsx`, `OrdersDashboardPage.test.jsx`, the service and validation tests of the client, `userService.integration.test.js`, `orderService.integration.test.js`, `ProfileSettingsE2E` and `OrderDashboardE2E`.
- Profile, order dashboard and counter order requests in the Postman collection.
- `POST /api/v1/admin/users` (administrator): creates a customer or an employee with the same rules as the sign up and the role (`CUSTOMER` or `EMPLOYEE`; 400 for `ADMIN`, because there is only one administrator); answers 201 with the `Location` header of `/api/v1/users/{id}` and 409 if the email is already registered.
- User management of the administrator: *Nuevo usuario* button and page (`/admin/users/new`) with the role, the personal data and the first password; *Editar* and *Borrar* buttons in the users list (not for the administrator); edit page (`/admin/users/{id}`) with the personal data, the profile picture, the addresses of customers and the deletion of the user, with a confirmation.
- Tests (the six types) of the user management: `UserServiceTest`, `UserServiceIT`, `UserApiIT`, `UsersPage.test.jsx`, `NewUserPage.test.jsx`, `UserEditPage.test.jsx`, the service and validation tests of the client, `userService.integration.test.js` and `UserManagementE2E`.
- Management of products and kombos by the administrator (*Productos* link, `/admin/products`): cards with the picture, the price, the category and the ingredients (or the products of a kombo), *Nuevo producto* and *Nuevo kombo*, *Modificar*, and *Desactivar* or *Activar*. When a product cannot be deactivated because active kombos include it, a window lists those kombos with a *Modificar* button that opens each one (the window closes; pressing *Desactivar* again shows the kombos that still include it). Products are never deleted, because the orders keep them: a deactivated product leaves the menu and is shown in grey until it is activated again.
- Product form (`/admin/products/new` and `/admin/products/{id}`): name, price, description, category, the ingredients with their quantities (chosen from the existing ones) and the picture. Kombo form (`/admin/combos/new` and `/admin/combos/{id}`): name, the price written by the administrator (with the sum of its products as a reference), the active products that are not kombos with their units (at least 2 in total) and the picture.
- REST API of the administrator: `GET /api/v1/admin/products` (also the deactivated ones, filters `active` and `combo`), `GET`, `PUT` and `PATCH /api/v1/admin/products/{id}` (`{ "active" }`), `POST /api/v1/admin/products`, `POST /api/v1/admin/combos`, `PUT /api/v1/admin/combos/{id}`, `PUT` and `GET /api/v1/admin/products/{id}/image` and `GET /api/v1/admin/ingredients`. A product in an active kombo cannot be deactivated, and a kombo with a deactivated product cannot be activated (409 with their ids and names in the `products` property).
- Tests (the six types) of the management of products and kombos: `ProductServiceTest`, `ImageServiceTest`, `ProductServiceIT`, `AdminProductApiIT`, `AdminProductsPage.test.jsx`, `ProductFormPage.test.jsx`, `ComboFormPage.test.jsx`, the service, HTTP client and validation tests of the client, `productService.integration.test.js` and `ProductManagementE2E`.
- `SearchableSelect` component: a drop-down list where the administrator can also write to filter the options, without taking into account upper case or accents. It is used to choose the ingredients of a product and the products of a kombo.
- Cancellation of orders by the customer: a *Cancelar pedido* button in *Mis pedidos* and in the order detail, with a confirmation window that says how much is given back, for orders in preparation (everything is given back) or ready (the restaurant keeps a percentage of a paid order). `PATCH /api/v1/orders/{id}` accepts `{ "status": "CANCELLED" }` from the customer of the order (403 for other orders or changes, 409 for other statuses).
- `cancellationFee` in the orders: money of a cancelled order that the restaurant keeps (0 when it was in preparation, not paid or cancelled by the restaurant), for the cash register closing.
- Cancellation fee percentage in the settings (80 % by default), changed by the administrator in *Ajustes* (`cancellationFeePercent` in `GET` and `PUT /api/v1/settings`).
- Tests of the cancellation and the phone rule: `OrderServiceTest`, `SettingsServiceTest`, `OrderServiceIT`, `OrderApiIT`, `delivery.test.js`, the page and service tests of the client, `orderService.integration.test.js` and `OrderHistoryE2E`.
- Tests of the removal of a product from its kombos: `ProductServiceTest`, `ProductServiceIT`, `AdminProductApiIT`, `AdminProductsPage.test.jsx`, `productValidation.test.js`, `productService.integration.test.js` and `ProductManagementE2E`.
- Documentation of version 0.1, as the TFG guide asks: [Features](docs/functionalities.md) (the features of version 0.1 with screenshots), [Execution](docs/execution.md) (running the published version, sample data, running without sample data and deployment on a server), [Initial features](docs/initial-features.md) (the features defined in Phase 1), the status of each feature in [Detailed features](docs/features.md), and the server and client architecture diagrams and the versioning section in the development guide.

### Changed

- Client redesign with the colours of the logo: light navigation bar, orange home banner, product cards with category and the price in orange, split log in page and Montserrat headings.
- Logging out from a protected page (for example *Mis pedidos*) goes to the menu instead of the log in page.
- The Selenium tests share their setup (`E2ETestSupport`), use a fixed window size and scroll to an element without animation before clicking it (Bootstrap enables smooth scrolling, which made the clicks land on other elements in CI).
- The user menu of the navigation bar is no longer a dropdown: the name, the role and a *Cerrar sesión* button are always visible (the dropdown did not open with the Chrome of the CI runners).
- The Selenium tests save a screenshot and the HTML of the page of every failed test in `target/e2e-failures`, uploaded by CI as the `e2e-failures` artifact.
- Logging out shows the menu at once (`flushSync` navigation of `RouterProvider` from `react-router/dom`) before the session ends, so a protected page can no longer send the user to the log in page while logging out.
- The Selenium log in test clicks the *Cerrar sesión* button of the navigation bar with JavaScript: in the headless Chrome of the CI runners neither mouse clicks nor the keyboard reached that bar.
- The full quality control workflow runs the UI tests against the production build of the client (`vite build` and `vite preview`), and shows the client log when they fail.
- The sample data shown in the application (products, combos and ingredients) is in Spanish, like the rest of the interface; the keys of the products and the code stay in English. "Email" is shown as "Correo electrónico".
- Sample pictures with the `.jpeg` extension are loaded, and the orange soda picture was renamed to `orange-soda.jpg`, so every sample product has its picture.
- The menu of the home page shows product cards with picture and price instead of a plain list (`ProductList` tests adapted).
- Secrets (database password, JWT key, keystore password and administrator password hash) are read from environment variables instead of `application.properties`.
- The administrator is no longer part of the sample data.
- The tests of the REST API, the Vite proxy, the client integration test and the Selenium test use HTTPS.
- The client integration tests and the Selenium tests of the full quality control run against the application started with `docker compose`, instead of the jar and the Vite server.
- `GET /api/v1/products` returns DTOs instead of the `Product` entity (the JSON fields do not change).
- AI usage log updated with the Phase 3 sessions.
- Analysis updated with all the entities of the code (Combo and OrderLine added) and their current attributes and relations.
- `GET /api/v1/products` returns only active products, paginated (10 per page by default), in the format `{ content, page }`.
- The products service returns DTOs instead of entities.
- The frontend product service reads the products from the `content` of the page.
- Backend tests adapted to the paginated API, the category filter, the product detail and the error responses.
- Gantt chart of the methodology updated with the real dates of the work done.
- OpenAPI specification and HTML documentation of the REST API regenerated in `docs/api/`.
- Sample data loader moved from the `service` package to the `config` package.
- Server integration test of the products service runs without sample data; REST API test updated to the new sample data.
- Development guide: sample data, credentials and how to disable it; tests table updated.
- Changelog split into phases.
- The log in page shows the sign up and log in forms side by side, separated by a dashed line, instead of the orange side panel; the Selenium log in test clicks the button of the log in form.
- Errors of invalid request bodies name each invalid field in the `detail` of the ProblemDetail.
- `OrderLineDTO` includes the name of the product at the time of the purchase and `OrderDTO` the subtotal; the sample orders are numbered like the new ones (`1000 + id`).
- SonarQube Cloud issues fixed: the promise of `navigate` in the log in page, repeated texts of the sample data as constants, the binary field of `Image` renamed to `data` (same database column), `LocalDateTime.now()` with the time zone, a duplicated CSS selector, `!important` in the navigation bar, `<fieldset>` and `<output>` instead of the `group` and `status` roles, and `findByText` in a test. `test-utils.jsx` is analysed as test code.
- Analysis, development guide (domain model and tests table) and OpenAPI documentation updated with the checkout and the settings.
- The entity relationship diagram of the analysis is drawn from left to right and has a legend of its symbols.
- The profile shows the last 4 orders of the customer (with *Más resultados*), and each one opens its detail; the client uses `GET /users/me/orders` instead of `GET /users/{id}/orders`.
- The checkout waits for the session to be checked before showing the form, so after reloading the page it starts with the data of the customer.
- Gantt chart of the methodology updated with the real dates of the Phase 3 tasks done until 15 November (from the Git history and the AI sessions) and the plan of the remaining tasks until the release 0.1 on 22 November.
- The combos are called *kombos* in the interface: the *Kombos* category of the menu, *Productos del kombo* in the detail, the home banner and the sample combos (*Kombo clásico*, *Kombo de pollo* and *Kombo familiar*). The code still uses `Combo`.
- `GET /api/v1/users/{id}` and `GET /api/v1/users/{id}/orders` are only for the administrator: the users read and manage their own account with the `/me` paths.
- Employees go to the order dashboard after logging in.
- In the checkout, the email and the phone are only optional in the counter orders of the employees (checked in `OrderService`), and an employee starts with an empty form instead of their own data.
- `ProductService` reads the pictures with `ImageService`; the client HTTP client sends `FormData` bodies (file uploads) as multipart.
- `spring.servlet.multipart.max-file-size=1MB` written in `application.properties`.
- Development guide (access rules, client pages, tests, sample data), analysis (permissions), README of the sample pictures, OpenAPI documentation and Gantt chart updated with the profile settings and the order dashboard.
- The forms of the personal data, the profile picture and the addresses of the profile settings are shared components (`AccountForms.jsx`) used also by the user management of the administrator; `UserAvatar` can show the picture of any user.
- The *Mi perfil* link of employees and the administrator opens the settings of their account directly, without the intermediate profile page (only customers have one, with their orders); `/profile` sends them to the settings, and the settings page only shows *Volver al perfil* to customers.
- The order dashboard reads its lists again every 30 seconds, so new orders appear without pressing *Actualizar*; the list does not flicker and an open confirmation stays open (only the first page is read again).
- Development guide (access rules, client pages and tests), OpenAPI documentation and Postman collection updated with the user management.
- Pictures of products and kombos can have up to 10 MB (`spring.servlet.multipart.max-file-size=10MB`); profile pictures keep their limit of 1 MB, now checked in `ImageService`, which answers 413 for a picture bigger than its limit.
- `ApiError` of the client keeps the whole ProblemDetail of the answer.
- The navigation bar opens its menu button below 992 px instead of 768 px, and the links are closer between 992 and 1199 px, so the six links of the administrator fit in one row; a link is never split in two lines.
- Development guide (access rules, client folders and pages, tests), analysis (permissions), OpenAPI documentation and Postman collection updated with the management of products and kombos.
- Customers open the settings of their account from a *Mi perfil* link at the end of the navigation bar, as employees and the administrator do; the *Configuración* button of *Mis pedidos* was removed, and the settings page is called *Mi perfil*.
- A long user name wraps next to the profile picture, which keeps its size, in the navigation bar, *Mis pedidos*, *Mi perfil* and the user edit page.
- The phone of an order is only required for home deliveries, for every user (also counter orders of the employees); it is optional to eat in or take away, in the client and in the server.
- The payment of an order is shown as *Tarjeta - Pagado*, *Efectivo - Pendiente de pago*, *Tarjeta - Devuelto* (or the money given back and the fee), or *Efectivo - No cobrado* in the order detail, *Mis pedidos* and the order dashboard.
- `PUT /api/v1/settings` requires `cancellationFeePercent` (0 to 100) besides `deliveryCost`.
- The window shown when a product in active kombos cannot be deactivated lets the administrator remove the product from each kombo right there (*Quitar*, with a new price for the kombo), shows *Se queda con menos de 2 productos* with a *Desactivar kombo* button for a kombo that would keep fewer than 2 units, and deactivates the product from the window when no kombo is left. It uses the existing `PUT /api/v1/admin/combos/{id}` and `PATCH /api/v1/admin/products/{id}`.
- `validatePrice` of the client is shared by the product and kombo forms and that window.
- The README follows the structure of the TFG guide for version 0.1 (summary, screenshots, video, next versions and the index with *Project start*); the screen mockups moved to the analysis.
- The Compose files run without a `.env` file, with default values only meant for a local computer; a `.env` file passed with `--env-file` replaces them.
- The manual run of the Continuous delivery workflow also publishes the Compose OCI artifact, and can build a specific commit of the chosen branch (new optional *commit* field); a commit outside the branch stops the run.
- A published release also publishes the image and the Compose OCI artifact with the short tag `<major.minor>` (for example `0.1`), the one used by `docker/docker-compose.yml`, besides `<version>` and `latest`.
- Development guide: when the `.env` file is required (running from the code) and when it is optional (Compose files of the application), default values of the Compose files, release procedure with the version changes before and after each release, test release 0.0.1, and the lint and coverage commands of the client.

### Removed

- `ImageRepository`, which no class used: the pictures are saved in cascade with their product or user.

## [0.0.1] - 2026-11-28

Test release, published to check the release process before version 0.1. It contains the code of Phase 3 on that date; its changes are listed in [0.1.0].

## Phase 2 - 2026-10-29

### Added

- Docker Compose file to run a MySQL 8.4 development database.
- Spring Boot backend project in `backend/`.
- `Product` entity with sample data loaded on startup.
- REST endpoint `GET /api/v1/products` to list all products.
- OpenAPI documentation of the REST API with Swagger UI (`/swagger-ui.html`).
- OpenAPI specification and HTML documentation in `docs/api/`.
- React frontend project in `frontend/`, created with Vite.
- Home page that lists the products returned by the REST API.
- Backend automated tests: unit test of the product service, integration test with Testcontainers and REST API system test with Rest Assured.
- Backend test coverage report with JaCoCo.
- Frontend automated tests with Vitest and Testing Library: unit and integration tests of the product list.
- Frontend test coverage report.
- UI system test with Selenium, run with the `e2e` Maven profile.
- Basic CI workflow with GitHub Actions: build, lint and unit tests on every push.
- Full CI workflow with GitHub Actions: all tests on every pull request to `main`.
- Static code analysis with SonarQube Cloud in the basic CI workflow, including the coverage of the backend tests and the frontend unit tests.
- Development guide and Postman collection of the REST API in `docs/`.

### Changed

- The basic CI workflow also runs on `main`, so SonarQube Cloud analyses the main branch.
- The frontend product service accepts a configurable API base URL (`VITE_API_URL`) for the tests.
- MySQL development container restarts automatically with Docker.
- `ProductList` component file renamed to follow React naming conventions.
- Documentation split into several files in `docs/` and translated into English.
- Methodology updated to the seven phases of the Final Degree Project guide, with the new dates.
- AI usage log updated with the Phase 2 sessions.

### Fixed

- REST API system test now uses the Testcontainers database instead of the development database.

### Removed

- Default Spring Boot context test, replaced by the REST API system test.
- Unused example assets from the Vite template.

## Phase 1 - 2026-10-04

### Added

- `README.md` with the project definition: objectives, features, screen mockups, entities and permissions.
- `CHANGELOG.md`.
- AI usage log.
