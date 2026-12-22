# Kombo: A web application for order, cash register and inventory management

**Kombo** is a web application for a fast food restaurant. In version 0.1, customers, registered or anonymous, browse the menu by category, see the detail of each product and kombo, fill a cart and place the order to eat in, take away or have it delivered, with a simulated payment by card or in cash. Registered customers check out with their saved data, follow and repeat their orders in *Mis pedidos*, cancel them while they are not delivered and manage their profile. Employees take orders at the counter and follow the dashboard of pending and finished orders, changing their status and charging the cash payments. The administrator manages the products and kombos with their ingredients and pictures, the users, the delivery cost and the cancellation fee.

### 1. Main Page
![Menu](docs/images/screenshots/menu.png)

### 2. Product detail
![Product detail](docs/images/screenshots/product-detail.png)

### 3. Checkout
![Checkout](docs/images/screenshots/checkout.png)

### 4. Client orders
![My orders](docs/images/screenshots/my-orders.png)

### 5. All orders (admin and employee)
![Order dashboard](docs/images/screenshots/order-dashboard.png)

### 6. Administration of products
![Products of the administrator](docs/images/screenshots/admin-products.png)


> NOTE:
> The application is still being developed to add new features and improve the existing ones.

## Video

[Video of version 0.1](https://youtu.be/5_YNPqBKxfQ) (1 minute): the main features of each type of user (anonymous user, customer, employee and administrator), with a voice-over explanation.

## Next versions

Version 0.2 will add the intermediate features: a search engine and filters in the menu, customisation of the products (removing ingredients), open kombos where the customer chooses some of the products and sizes for sides, drinks and kombos, recommendations in the cart, the PDF ticket of each order, a welcome email when a customer signs up, the ingredient inventory, which is updated with each order, and the cash register closing. The deployment is not part of this project: the author takes a double degree and it is the subject of her second Final Degree Project. Version 1.0 will add the advanced features: the dashboard of the administrator with sales charts (best-selling products, daily or monthly sales, average ticket and peak hours) and the estimation of the remaining stock.

## Index

- [Features](docs/functionalities.md)
- [Detailed features](docs/features.md)
- [Execution](docs/execution.md)
- [Development guide](docs/development-guide.md)
- [Tracking](docs/tracking.md)
- Project start
  - [Objectives](docs/objectives.md)
  - [Methodology](docs/methodology.md)
  - [Initial features](docs/initial-features.md)
  - [Analysis](docs/analysis.md)
- [Author](docs/author.md)
- [Use of AI tools](#-use-of-ai-tools)
- [Changelog](CHANGELOG.md)


## 🤖 **Use of AI tools**

Summary of the AI tools used in each phase of the project:

| Phase | Status | Tool | Use |
| :---- | :----- | :--- | :-- |
| Phase 1: Definition of features and screens | Completed | Claude Sonnet 5.5 (Anthropic) | Conversion of the documentation to Markdown, writing and structuring of the README, proposal of the mockup descriptions and Gantt chart. The mockups and the design decisions are the author's |
| Phase 2: Repository, tests and CI | Completed | Claude (Anthropic), claude-opus-5-5 | Phase planning, GitHub issues proposal, guidance and initial code for the backend, frontend, automated tests and CI workflows, error diagnosis and documentation drafting |
| Phase 3: Version 0.1 - Basic features and Docker | Completed | Claude (Anthropic), claude-opus-5-5 | Proposals and code of the entities, REST API, security, client pages, Docker and continuous delivery, the six types of tests of each feature, reviews against the code, error diagnosis in CI and documentation, with every product and design decision taken by the author |
| Phase 4: Version 0.2 - Intermediate features and deployment | In progress | Claude (Anthropic), claude-opus-5-5; Copilot SDK in Visual Studio Code | Design options, code and tests of the features defined by the author (open kombos and sizes, search, customisation, inventory), fixes of the errors she found, responsive review and documentation; the author defines the requirements, chooses among the options, writes part of the code and reviews the rest |
| Phase 5: Version 1.0 - Advanced features | Pending | | |
| Phase 6: Report | Pending | | |
| Phase 7: Defence | Pending | | |

> The [AI_USAGE.md](docs/AI_USAGE.md) file contains detailed information about each use: date, phase, objective, tool, version, configuration, how it was used, add-ons and context files.
