# AI Usage Log

This log records how artificial intelligence tools were used to build Kombo, the Final Degree Project of the author. It covers the work in order of date.

The author leads the project. She defines what each feature must do, takes the functional and technical decisions, writes part of the code herself, reviews and corrects what the AI proposes or writes, runs the applications and the tests on her computer, and controls Git (commits, pushes, pull requests and merges). The AI is used as support: to explain technologies and errors, to propose designs and options, to write code, tests and documentation under her instructions, and to check the work. The author is responsible for every result that enters the repository.

Until 14 December 2026 these entries were rows of a table. They now follow the format below, with the same content.

## Tools and configuration

- **Claude (Anthropic), model Claude Sonnet 5.5:** Phase 1, for documentation.
- **Claude (Anthropic), model `claude-opus-5-5`:** from Phase 2 on, used in one of these configurations:
  - **A:** Claude app with agentic mode (file reading and code execution), inside a Claude Project that contains the TFG guide.
  - **B:** A, plus read and write access to the local repository through the Claude desktop app (a Linux shell on the author's computer, also used for Git).
  - **C:** B, plus the cloud environment of the AI to build and test the code (Java 21, Maven, Node.js 22, Docker and a headless browser).
- **Claude (Anthropic), model `claude-opus-5-6`:** from 22 December 2026 (K-40), with the same configurations.
- **Copilot SDK in Visual Studio Code:** used once in Phase 4 (12 December 2026). Its model version is not exposed.

Each entry states the configuration used and any extra source of context (GitHub issues, CI logs, the SonarQube API, past chats or Claude Docs).

## How the entries are written

Each entry covers one working session with one goal. It separates what the author asked, decided and did from what the AI contributed, and it only lists the checks that were really run. When the AI made a mistake that the author detected, the entry says so. Routine Git operations, the setup of the tools and the maintenance of this log do not get an entry of their own.

## Phase 1 - Definition

### K-01 - Structure of the README

- **Date:** 29 September 2026.
- **Tool:** Claude Sonnet 5.5, no special configuration.
- **AI support:** restructuring of the format and order of `README.md`.

### K-02 - Author section and permissions

- **Date:** 1 October 2026.
- **Tool:** Claude Sonnet 5.5, same session as K-01.
- **AI support:** formal rewording of the "Author" section, and rewriting of the permissions section as a table.

### K-03 - Mockups, navigation and schedule

- **Date:** 4 October 2026.
- **Tool:** Claude Sonnet 5.5, same session as K-01.
- **AI support:** descriptions of the screen mockups and of the navigation diagram, and the Gantt chart of the project schedule.

## Phase 2 - Repository, tests and CI

### K-04 - Phase 2 requirements and plan

- **Date:** 7 October 2026.
- **Tool:** `claude-opus-5-5`, configuration A.
- **Goal:** understand what Phase 2 requires and plan the work.
- **Author:** shared the repository and the TFG guide, and kept her own schedule and phase dates.
- **AI support:** explained the Phase 2 requirements and proposed an ordered task plan.
- **Context files:** TFG guide (PDF), repository (zip).

### K-05 - Phase 2 issues, database and backend skeleton

- **Date:** 13 October 2026.
- **Tool:** `claude-opus-5-5`, configuration A.
- **Goal:** create the Phase 2 GitHub issues and set up the database and the backend skeleton.
- **Author:** created the GitHub issues and organised them in the project board, and pasted the console output of the errors she found.
- **AI support:** proposed the list of issues and diagnosed the errors from the console output: a typo in the Compose file, a conflict on port 3306 with a local MySQL server, and Visual Studio Code not loading the Maven project.
- **Context files:** TFG guide (PDF), repository (zip).

### K-06 - OpenAPI documentation (#5)

- **Date:** 14 October 2026.
- **Tool:** `claude-opus-5-5`, configuration A plus read access to the local repository folder through the Claude desktop app.
- **Goal:** document the REST API with OpenAPI.
- **Author:** applied the changes and verified them.
- **AI support:** explained what springdoc-openapi and Swagger UI do, and provided the dependency and the `OpenApiConfig` class. It also helped to solve Git problems when switching branches (locked folders) and diagnosed a MySQL connection timeout from the console output.

### K-07 - React frontend (#6)

- **Date:** 19 October 2026.
- **Tool:** `claude-opus-5-5`, same configuration as K-06.
- **Goal:** review the repository and create the React frontend.
- **AI support:** provided the setup of the Vite project, the configuration of the development proxy and the product service. It diagnosed a MySQL "Connection refused" error and proposed restarting the database container automatically.

### K-08 - Backend and frontend automated tests (#7, #8)

- **Date:** 21 October 2026.
- **Tool:** `claude-opus-5-5`, same configuration as K-06.
- **Author:** placed the files in the project, fixed the errors in them and ran the tests.
- **AI support:** designed the test strategy, provided the Maven and Vitest configuration, and explained each tool (Mockito, Testcontainers, Rest Assured, Testing Library, Selenium).

### K-09 - SonarQube and Phase 2 documentation (#10)

- **Date:** 25 October 2026.
- **Tool:** `claude-opus-5-5`, same configuration as K-06.
- **Goal:** connect the project with SonarQube.
- **AI support:** helped to build the CI workflows and the Sonar configuration. It also drafted the Phase 2 documentation: translation of the Phase 1 sections into English, development guide, Postman collection and changelog.

### K-10 - SonarQube Cloud activation and end of Phase 2

- **Date:** 28 October 2026.
- **Tool:** `claude-opus-5-5`, same configuration as K-06.
- **Goal:** activate SonarQube Cloud and finish the Phase 2 documentation.
- **AI support:** explained how to disable the automatic analysis, create the `SONAR_TOKEN` secret and run the workflow again.

## Phase 3 - Version 0.1

### K-11 - Domain model, entities and repositories (#22, #23)

- **Date:** 2 November 2026.
- **Tool:** `claude-opus-5-5`, configuration B (read only).
- **Author:** wrote the `Image`, `Ingredient`, `User` and `Product` entities herself, and took `Combo`, the logic of `Order` and `OrderLine` and some methods from the proposal of the AI. She gave permission for the AI to fix the errors it found.
- **AI support:** explained the line-ending changes and proposed the `.gitattributes` file, the Phase 3 issues and the design of the entities. It reviewed the author's code and fixed the errors (enum annotations, lazy fetching, id strategy, imports).
- **Context files:** TFG guide.

### K-12 - Repository maintenance and AI context file

- **Date:** 3 November 2026.
- **Tool:** `claude-opus-5-5`, configuration B.
- **Author:** gave the rules for `CLAUDE.md`, reviewed the files and committed them.
- **AI support:** updated the local `main` after PR #43, wrote `CLAUDE.md` following an example and the author's rules, and updated the entities of the analysis and the class diagram of the development guide.
- **Context files:** `CLAUDE.md`.

### K-13 - DTOs, paginated products API and error handling (#28)

- **Date:** 3 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** chose the options: `PagedModel`, `ProblemDetail` and DTOs for every entity.
- **AI support:** wrote the DTOs and MapStruct mappers, the paginated and filtered `GET /api/v1/products`, `GET /api/v1/products/{id}`, the error handler, the adapted tests, the Postman requests, the ER diagram and the real dates of the Gantt chart.
- **Checks:** the AI verified everything in its cloud environment and regenerated the OpenAPI documentation.
- **Context files:** `CLAUDE.md`.

### K-14 - Sample data, product pictures and the sample data property (#24, #27)

- **Date:** 4 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** decided that she provides the photos, that `Image` keeps the content type, that passwords use BCrypt and that the sample data is on by default.
- **AI support:** wrote the sample data, the property, the picture endpoint, the tests and the documentation. It also split the changelog into phases and fixed wrong issue numbers in this log.
- **Checks:** run in the cloud environment of the AI.
- **Context files:** `CLAUDE.md`.

### K-15 - Security, client layout, Docker and continuous delivery

- **Date:** 9 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** gave the tasks and the rules and took the decisions: JJWT, React Bootstrap, a keystore generated on the first start, the image name and a visible *Cerrar sesión* button. She pushed, created the secrets and the pull requests, and merged them.
- **AI support:** wrote Spring Security with the JWT cookie and HTTPS, the client navigation, palette, pages and tests, the Dockerfile and Compose files and the delivery workflows. It diagnosed the CI failures: tests that depended on their order, Selenium clicks and a real log out bug.
- **Checks:** run in the cloud environment of the AI.
- **Context files:** `CLAUDE.md`, TFG guide.

### K-16 - Pending pull requests and tests of the menu by category

- **Date:** 10 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C plus the CI logs in GitHub.
- **Author:** resolved the merge conflicts and merged the pull requests.
- **AI support:** read the CI logs, fixed the failing tests and the name of a required CI job, and explained the merge order. Then it added the missing tests of the menu by category and ran them. It did not commit.
- **Context files:** `CLAUDE.md`, TFG guide.

### K-17 - Product detail and sign up (#28, #30, #32, #41)

- **Date:** 12 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C plus GitHub issues.
- **Author:** decided the tasks that were left: the cart in a context, the fields of the sign up and the sign up on the log in page.
- **AI support:** reported which tasks were already done, and wrote the sign up endpoint, the detail page, the cart, the sign up form, the tests and the documentation.
- **Checks:** the AI ran every test type. The changes were left unstaged for the author.
- **Context files:** `CLAUDE.md`, TFG guide, mockups.

### K-18 - Review of the repository and explanation of the code

- **Date:** 14 November 2026.
- **Tool:** `claude-opus-5-5`, configuration B.
- **Author:** asked questions about the code and approved the commit and the changes.
- **AI support:** listed and explained the important files and the unused code, and answered the author's questions. With her approval it committed the work of 12 November, removed a duplicated map of categories and fixed a test that depended on the order of the tests (found in the CI log).
- **Context files:** `CLAUDE.md`, TFG guide.

### K-19 - SonarQube ratings, cart and checkout

- **Date:** 15 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C plus the SonarQube API.
- **Author:** decided the delivery types, the delivery cost (2,50 €, free from 25 €), the order number and the order lines, and approved the commits.
- **AI support:** explained the SonarQube issues and fixed the ones that do not change the behaviour. It wrote the cart page, `POST /api/v1/orders`, the settings, the checkout with simulated payment, the confirmation, the six tests and the documentation. It admitted that it should have asked before adding the `Settings` entity. With approval it committed in four commits and fixed a CI test.
- **Checks:** the AI verified the changes.
- **Context files:** `CLAUDE.md`, TFG guide.

### K-20 - Gantt chart, checkout with the saved data and order history

- **Date:** 16 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C plus past chats.
- **Author:** decided the endpoints, the last 4 orders, the detail page, *Repetir pedido* and saving new addresses.
- **AI support:** took the real dates of the Gantt chart from the commits and the past chats, and wrote the features with their tests. A new Selenium test found a real bug on reload, which the AI fixed. The changes were left unstaged.
- **Context files:** `CLAUDE.md`.

### K-21 - Kombo name, profile settings and order dashboard (#30, #27, #29, #34)

- **Date:** 21 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C plus GitHub issues.
- **Author:** took every decision: interface in Spanish, the name *kombos*, the rules of the profile and the layout of the settings page. She ran the Selenium tests.
- **AI support:** reported the state of each task and the issues that did not match the code, wrote the endpoints, the settings page, the order dashboard and their tests, and listed the decisions it had taken for the author to review. It never committed.
- **Context files:** `CLAUDE.md`, TFG guide.

### K-22 - Adjustments of the order dashboard and documentation of the day

- **Date:** 22 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **AI support:** added the waiting minutes and the finished orders of the day (`since` filter), and fixed a Selenium test from the CI log. Then it updated the documentation in a separate branch.
- **Context files:** `CLAUDE.md`.

### K-23 - Employee, product and kombo management (#35, #30, #27, #28)

- **Date:** 22 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C plus GitHub issues.
- **Author:** answered the questions of the AI and decided that products are deactivated, not deleted, the endpoints, the rules of the kombos and the users, and that the AI does not commit.
- **AI support:** asked every decision in one batch, then wrote the endpoints, pages, forms, six tests and documentation, fixed the navigation bar on medium screens and added the window that lists the kombos of a product. The changes were left unstaged.
- **Context files:** `CLAUDE.md`, TFG guide, mockups.

### K-24 - Profile link, long names, searchable lists, phone rule and order cancellation

- **Date:** 24 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C plus the GitHub API.
- **Author:** decided that the AI does not commit, a cancellation fee of 80 % set in the settings, and the phone only for home deliveries. She found a wrong text.
- **AI support:** asked every decision in one batch and pointed out the conflicts with `CLAUDE.md`. It wrote the code, the six tests, OpenAPI, Postman and the documentation of both branches, and fixed a Selenium test and the wrong text found by the author.
- **Checks:** the tests ran on the author's computer and in the cloud environment of the AI; the Selenium tests ran in CI.
- **Context files:** `CLAUDE.md`, TFG guide.

### K-25 - Removing products from kombos and closing the Phase 3 documentation

- **Date:** 25 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C plus Claude Docs.
- **Author:** asked for a change of layout in the window to remove a product from its kombos, decided that this work belongs to Phase 3, pasted her Compose files and gave the SonarQube figures.
- **AI support:** wrote the window to remove a product from its kombos with a new price, and its tests, and checked the layout with screenshots. It wrote a prompt for the open kombos and sizes in the Claude Project. It reviewed the documentation against the code and against the Phase 3 requirements of the TFG guide, and wrote what was missing: README, features with screenshots, execution, initial features, architecture diagrams and versioning. It moved the Gantt dates, wrote a step-by-step guide in a Claude doc, fixed the Compose files and updated the SonarQube figures.
- **Context files:** `CLAUDE.md`, TFG guide.

### K-26 - Continuous delivery and documentation

- **Date:** 26 November 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** runs the delivery workflow in GitHub, and asked for the new architecture diagram and the summary of this log.
- **AI support:** checked the delivery workflows against the guide. The manual run now also publishes the Compose artifact and can build a chosen commit (checked with actionlint and a test repository). It redrew the server architecture diagram by layers and summarised this log.
- **Context files:** `CLAUDE.md`, TFG guide.

### K-27 - Release process and release 0.1.0

- **Date:** 28 November 2026.
- **Tool:** `claude-opus-5-5`, configuration B.
- **Author:** did the test release 0.0.1, and asked for the change of the workflow and for the preparation of release 0.1.0.
- **AI support:** changed the Continuous delivery workflow so that a release also publishes the short tag (`0.1`) used by `docker/docker-compose.yml`, and updated the development guide and the changelog. After the test release, it reviewed the documentation against the Phase 3 requirements of the TFG guide, listed what was missing and updated the development guide (`.env` file only required to run from the code, release procedure, test commands). Then it prepared the changes before release 0.1.0: versions 0.1.0 and image `0.1`, changelog sections `[0.1.0]` and `[0.0.1]`, release date, Phase 3 completed in the README and the Gantt chart, and the line coverage checked against the screenshots. The changes were left unstaged.
- **Context files:** `CLAUDE.md`, TFG guide.

## Phase 4 - Version 0.2

### K-28 - Saved cards moved to the advanced features (#79)

- **Date:** 6 December 2026.
- **Tool:** `claude-opus-5-5`, configuration B plus GitHub issues.
- **Author:** decided to move the saved cards from version 0.2 to version 1.0.
- **AI support:** made the change in the detailed features, the README and the schedule.
- **Context files:** `CLAUDE.md`.

### K-29 - Open kombos and sizes

- **Date:** 6 to 8 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** wrote the prompt with the requirements, the order of the work and the rules. She detected that the changes were on the wrong branch, asked for `QuoteLineDTO` to be replaced by `OrderLineDTO` and for the *Añadir* button to be kept, decided that every kombo is made only of choice groups (with the default groups in the form) and that *Añadir* always opens the screen to choose, chose the recommended answer to the three questions of the AI, asked for the cart not to be kept between sessions and for a friendlier window to choose the products of a kombo. Her pipeline found the failing Selenium tests.
- **AI support:** proposed a short plan with its assumptions and wrote the entities, services, endpoints, screens, sample data, tests and documentation. It then applied each change the author asked for: the new branch, `OrderLineDTO` instead of `QuoteLineDTO`, kombos made only of choice groups, the cart in `sessionStorage` and the redesigned `ProductCustomizer`. On 8 December it fixed two mistakes of its own found by the author's pipeline (a wrong number of products in a test and order lines marked up as list items).
- **Checks:** build, linter and unit, integration and system tests, and the new screens and the Selenium selectors checked in a browser. The Selenium tests were not run by the AI. The changes were left unstaged for the author's review.
- **Context files:** `CLAUDE.md`, the prompt of the author.

### K-30 - Cash payment for home deliveries and search in the menu

- **Date:** 12 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** decided to remove the planned feature that hid the cash payment for home deliveries, and decided how the search and the *Categorías* menu work.
- **AI support:** removed the feature from the documentation and the schedule, and wrote the code of the search, its tests, OpenAPI, Postman and documentation. Then it fixed the integration test of the search, which failed in CI because it did not wait for the results.
- **Checks:** build, linter and unit tests. The changes were left unstaged.
- **Context files:** `CLAUDE.md`.

### K-31 - Docker build in GitHub Actions

- **Date:** 12 December 2026.
- **Tool:** Copilot SDK in Visual Studio Code (version not exposed), with repository access and local Docker.
- **Author:** supplied the CI output and the error log.
- **AI support:** traced the failure to Maven Wrapper downloading its Maven distribution during the Docker build, and changed the build stage to use the matching Maven 3.10.0 and Java 21 image.
- **Checks:** the AI verified the Docker build. The change was left unstaged for the author's review.
- **Context files:** `CLAUDE.md`, `docker/Dockerfile`, GitHub Actions log supplied by the author.

### K-32 - Kombo deactivation fixes and counter of the *Añadir* button

- **Date:** 12 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** found the errors in the window of a product in active kombos and in the activation of kombos, described them and the expected behaviour, chose the new default product of a group and asked for *+* and *−* buttons in the counter.
- **AI support:** wrote the fixes, the counter and their tests, and updated the documentation.
- **Checks:** build, linter and unit tests, and the window and the card checked in a browser. The changes were left unstaged.
- **Context files:** `CLAUDE.md`.

### K-33 - Product customisation

- **Date:** 13 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Goal:** customise the products: remove ingredients, add the extras of each category and choose in groups of ingredients like the syrup, also in the kombos.
- **Author:** chose the design. She wrote most of the code and then asked the AI to help her. Afterwards she asked to limit the extras and the removal of ingredients to the burgers.
- **AI support:** explained what the author asked, helped completing the code: the customisation of the orders and their prices, the forms of the administrator, the customisation window, the texts of the changes, the tests, OpenAPI, Postman and the documentation. Then it limited the extras and the removal of ingredients to the burgers.
- **Checks:** unit tests, integration and system tests against H2 (Docker was not available), client integration tests, the steps of the Selenium tests with Playwright, and the screens checked in a browser. The changes were left unstaged.
- **Context files:** `CLAUDE.md`.

### K-34 - Inventory of ingredients

- **Date:** 14 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** defined the requirements: a list of every ingredient of the products, with the quantity each product uses; the stock taken by every purchase, counting the extras added and not the ingredients removed; nothing given back when an order is cancelled; ingredients below their alert limit in red; no photos; *Modificar* and *Eliminar* buttons in each row and the button to add an ingredient on top; a box to change the stock left that also follows the purchases; and every product with an ingredient that runs out deactivated until the administrator changes its stock. She created the branch `add-inventory-management`.
- **AI support:** took these decisions for the author to review: an ingredient runs out for a product when its stock does not reach what one unit needs; an order without enough stock is rejected (409); kombos whose default product runs out leave the menu too; a product deactivated by hand is not activated automatically and cannot be activated without stock; an ingredient used by products or extras cannot be deleted; the alert is strictly below the limit; the size does not change the quantities.
- **Checks:** build, linter, unit, integration and system tests (MySQL with Testcontainers) and client integration tests. The Selenium tests were compiled but not run, because the ChromeDriver of the AI environment did not match Chrome; their steps were checked with Playwright.
- **Context files:** `CLAUDE.md`.

### K-35 - Inventory colours, new navigation bar and responsive review

- **Date:** 18 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** asked for low stock in a soft orange shade and the ingredients that ran out in red, for another layout of the navigation bar of the administrator and of the log out button, and for a review of the responsive design. She chose the *Administración* menu for her pages and the menu of the user (email, role, *Mi perfil* and *Cerrar sesión*) among the options the AI proposed.
- **AI support:** changed the colours of the inventory, built both menus of the navigation bar and adapted the unit and Selenium tests to them. In the responsive review it found and fixed: the inventory and user tables, which had to be scrolled sideways on phones and tablets (now cards); the categories of the menu, cut between 768 and 992 px (now the *Categorías* menu); an ingredient split between the two columns of the product detail; and the waiting time of an order broken in two lines.
- **Checks:** linter and unit tests; the pages checked in a browser at 360, 390, 768, 1024, 1280 and 1440 px without horizontal overflow; the new steps of the Selenium tests checked with Playwright (the Selenium tests were compiled but not run by the AI). The changes were left unstaged, pending the author's review.
- **Context files:** `CLAUDE.md`.

### K-36 - Schedule update and inventory for the employees

- **Date:** 18 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** asked what was left according to the schedule, decided to update the Gantt chart, remove the checkpoint and bring the documentation up to date, and then asked for the inventory view of the employees, following her wireframe of the inventory screen.
- **AI support:** listed the pending tasks and the documentation that did not match the code (the cart cleared when the user changes, already done on 7 December, and the open kombos still pending in the features). It moved the pending tasks of Phase 4 and Phase 5, marked those two tasks as done and updated the README, the features and the changelog. Then it wrote the read only inventory for the employees (`GET /api/v1/ingredients` and the *Inventario* page with the stock and the status of each ingredient), its six types of tests and the documentation, including the development guide, which still lacked the inventory of the administrator.
- **Checks:** linter, unit tests of the client, unit, integration and system tests of the server (MySQL with Testcontainers) and client integration tests against the real REST API; the page checked in a browser at 390, 768 and 1280 px. The Selenium tests were compiled but not run by the AI; their steps were checked with Playwright. The changes were left unstaged, pending the author's review.
- **Context files:** `CLAUDE.md`, `docs/methodology.md`, `images/inventoryPage.png`.

### K-37 - Low stock first in the inventory of the employees and the administrator

- **Date:** 18 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** created the branch `add-employee-inventory` with the AI and gave the remaining requirements of the task: low stock shown first (sorted or filtered), in orange, and the ingredients that ran out in red, with tests and documentation.
- **AI support:** added both: an order made by the database (the ingredients that ran out first, then the low ones, then the rest, each group by name) and a switch to see only the ones that need stock (`GET /api/v1/ingredients?lowStock=true`). It updated the six types of tests, OpenAPI, Postman, the development guide, the features and the screenshot. It also made the REST API test independent of the orders placed by other tests. When the author asked for the same order and filter in the inventory of the administrator, the AI made its list read the same endpoint, moved the switch to a shared `LowStockSwitch` component, removed the client function that is no longer used, and updated the tests, the documentation and the screenshot of that page.
- **Checks:** linter, unit tests of the client, unit, integration and system tests of the server (MySQL with Testcontainers) and client integration tests against the real REST API; the page checked in a browser at 390, 768 and 1280 px. The Selenium tests were compiled but not run by the AI. The changes were left unstaged, pending the author's review.
- **Context files:** `CLAUDE.md`.

### K-38 - PDF ticket of the orders

- **Date:** 21 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** asked for starting the ticket PDF of an order. Said thar the employees and administrator can see their any ticket, but a customer and anonymous customer can only see their own tickets.
- **AI support:** chose to make the PDF in the server with OpenPDF and the access rules:. It wrote `TicketService`, `GET /api/v1/orders/{id}/ticket` and the `TicketButton` of the confirmation, the order detail and the dashboard, the tests of the six types, OpenAPI, Postman, the guides, the features, the changelog, the schedule and a picture of the ticket. 
- **Checks:** linter, unit tests of the client, unit, integration and system tests of the server (MySQL with Testcontainers) and client integration tests against the real REST API with a new database; the anonymous and employee flows checked in a browser. The Selenium test was compiled but not run by the AI. The screenshots of the confirmation and the dashboard taken by the author were not changed. The changes were left unstaged in the new branch, pending the author's review.
- **Context files:** `CLAUDE.md`, `docs/analysis.md`, `docs/methodology.md`, the URJC guide.

### K-39 - Plan of the end of Phase 4

- **Date:** 22 December 2026.
- **Tool:** `claude-opus-5-5`, configuration C.
- **Author:** decided that the deployment is not part of this project, because she takes a double degree and the deployment is the subject of her second Final Degree Project, and that the welcome email on sign-up is added to version 0.2 as a second complementary technology, only planned for now.
- **AI support:** summarized what was left of Phases 4 and 5 from the schedule, the features and the guide and updated the schedule, the features, the analysis, the README and the changelog with the author's decisions.
- **Checks:** the changes were reviewed with `git diff --check` and left unstaged, pending the author's review.
- **Context files:** `CLAUDE.md`, `docs/methodology.md`, `docs/features.md`, `docs/analysis.md`, the URJC guide.

### K-40 - Sales charts of the administrator

- **Date:** 22 December 2026.
- **Tool:** `claude-opus-5-6`, configuration C.
- **Author:** defined the feature: a *Datos* page for the administrator with a summary of the expenses and the profit on top and four charts (sales and best-selling products, daily and weekly), the data sorted by the database in the repository of the orders, and sample orders of the last months. The database had no costs, so among the options of the AI she chose a cost for each ingredient; she also chose the days of the week for the weekly charts and the 5 best-selling products stacked in each bar. Asked to choose the period: a week of the calendar, from a day to another, or 1 day, 2 days, 1 week or 1 month ago until today.
- **AI support:** wrote the queries, `SalesService`, `GET /api/v1/admin/sales`, the cost of the ingredients and of the order lines, the page with the charts, the sample orders, the tests of the six types, OpenAPI and Postman. Recharts as the library of the charts; the week goes from Monday to Sunday; the four charts and the summary are of the same period, a year at most; the expenses are only the ingredients; a cancelled order does not count at all, not even its fee; a kombo counts as one product; and the Docker image uses the time zone of Madrid, because the hours of the orders were in UTC.
- **Checks:** linter, build, unit tests of the client, unit, integration and system tests of the server (MySQL with Testcontainers), client integration tests against the real REST API, every Selenium test, and the page checked in a browser at 390, 768 and 1280 px. The Docker image was not built. The changes were left unstaged, pending the author's review.
- **Context files:** `CLAUDE.md`, `docs/methodology.md`, `docs/analysis.md`, the URJC guide.

### K-41 - Recommendations in the cart

- **Date:** 23 December 2026.
- **Tool:** `claude-opus-5-6`, configuration C.
- **Author:** did the sales charts first so that the recommendations could use their data, and defined the feature: a *Te puede interesar* section below the products of the cart with the active products that sell the most at that hour of the day and are not in it, the next ones when the best-selling ones are already in the cart, the cards of the home page, and the customization of the kombos and sides that already exists.
- **AI support:** wrote the query, `GET /api/v1/products/recommendations`, the `CartRecommendations` component, the tests of the six types, OpenAPI, Postman and the documentation.
- **Checks:** linter, build, unit tests of the client, `mvn verify` of the server (unit, integration and system tests with MySQL in Testcontainers), client integration tests against the real REST API and every Selenium test; the order of the recommendations compared with a direct SQL query, and the page checked in a browser at 390, 768 and 1280 px. The changes were left unstaged in the branch `add-cart-recommendations`, pending the author's review.
- **Context files:** `CLAUDE.md`, `docs/analysis.md`, `images/cartPage.png`, the URJC guide.

### K-42 - Bugs found by SonarQube Cloud

- **Date:** 27 December 2026.
- **Tool:** `claude-opus-5-6`, configuration C.
- **Author:** created the branch `fix-sonarcloud-bugs`, reviewed the analysis of SonarQube Cloud and gave the list of issues to fix with their code.
- **AI support:** fixed the issues in `SampleDataLoader`, `TicketFileDTO`, `TicketService`, `AccountForms`, `AdminProductsPage`, `ComboFormPage`, `ProductFormPage` and `checkoutValidation`. In `TicketService` it did not follow the suggested cast to `double`, because the integer division is intended (whole lines of text). It wrote the tests of `TicketFileDTO` and of the email pattern, and updated the changelog and the schedule.
- **Checks:** linter, build and unit tests of the client, and `mvn verify` of the server (unit, integration and system tests with MySQL in Testcontainers). The client integration tests, the Selenium tests and the SonarQube Cloud analysis were not run. The changes were left unstaged, pending the author's review.
- **Context files:** `CLAUDE.md`.

### K-43 - Welcome email on sign-up

- **Date:** 27 December 2026.
- **Tool:** `claude-opus-5-6`, configuration C.
- **Author:** defined the feature: an email that welcomes the customer to the website, sent only when they create a new account. After reviewing it, she changed its text and asked to send it also to the users created by the administrator.
- **AI support:** drafted the text of the issue and wrote `EmailService`, its call after the sign up, the configuration, the tests and the documentation. Then it extended the email to the accounts created by the administrator, with a text for the employees.
- **Checks:** `mvn verify` of the server (unit, integration and system tests with MySQL and Mailpit in Testcontainers), client integration tests against the real REST API (not repeated after the last change), every Selenium test, the email checked in a picture, and a sign up with the SMTP server stopped. The client did not change. The Docker image was not built and no real email was sent (for example with Gmail). The changes were left unstaged, pending the author's review.
- **Context files:** `CLAUDE.md`, `docs/analysis.md`, `docs/features.md`, `docs/methodology.md`.


## Template for new entries

### K-NN - Goal in a few words

- **Date:**
- **Tool:** model and configuration (see "Tools and configuration").
- **Author:** what she asked, decided, wrote, reviewed or ran.
- **AI support:** what the AI explained, proposed, wrote or fixed, including its mistakes.
- **Checks:** only the checks really run, and what was left pending.
- **Context files:**
