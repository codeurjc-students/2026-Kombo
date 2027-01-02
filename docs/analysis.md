# Analysis

[← Back to README](../README.md)

## Screens and navigation

Mockups of the screens designed in Phase 1, before the development started. The [features](functionalities.md) page shows the screens of the current version.

1. **Home screen**
![Main Page](../images/mainPage.png)
> Home page accessible to anonymous users, registered customers and employees. From here users can access the login page, the profile page, the product detail page and the cart page.


2. **Product detail screen**
![Detail Page](../images/detailPage.png)

> Product detail page that will be accessible to anonymous users, registered customers and employees. Users can navigate to the home page, the cart page and the user profile page.

3. **Cart screen**
![Cart Page](../images/cartPage.png)
> Page accessible to anonymous users, registered customers and employees. From here users can access the checkout page and the detail page of the recommended products.

4. **Checkout screen**
![Checkout Page](../images/checkout.png)
> Checkout page that is accessible to anonymous users, registered users and employees. From here users can navigate to the home page or go back to the cart.

5. **Log-in screen**
![Log in Page](../images/loginPage.png)
> Log in or sign up page, which will be accessed by anonymous users. From here users can go back to the home page.

6. **Profile screen**
![Profile Page](../images/profilePage.png)
> Profile page that will be accessible to registered customers and employees. Users can navigate to the home page and the cart page.

7. **Order dashboard screen**
![Order dashboard Page](../images/orderDashboardPage.png)
> Order dashboard screen that will be accessible to employees. Employees can navigate to the home page, the inventory page and the cash register closing page.

8. **Inventory screen**
![Inventory Page](../images/inventoryPage.png)
> Inventory screen that will be accessible to employees. Employees can navigate to the home page, the order dashboard page and the cash register closing page.

9. **Cash register closing screen**
![End of day balancing Page](../images/eodBalancingPage.png)
> Cash register closing screen that will be accessible to employees. Employees can navigate to the home page, the inventory page and the order dashboard page.

10. **General dashboard screen**
![General dashboard Page](../images/dashboardPage.png)
> General dashboard screen that will only be accessible to the administrator. The administrator can navigate to the product management page, the inventory management page and the user management page.

11. **Product management screen**
![Product management Page](../images/productManagePage.png)
> Product management screen that will only be accessible to the administrator. The administrator can navigate to the general dashboard page, the inventory management page and the user management page.

12. **Inventory management screen**
![Inventory Management Page](../images/inventoryManagePage.png)
> Inventory management screen that will only be accessible to the administrator. The administrator can navigate to the product management page, the general dashboard page and the user management page.

13. **User management screen**
![User management Page](../images/userManagePage.png)
> User management screen that will only be accessible to the administrator. The administrator can navigate to the product management page, the inventory management page and the general dashboard page.

**Navigation flow**

![General Flow](../images/GeneralFlow.png)
> Navigation diagram of the application, showing the pages each type of user can access. Blue represents the flow of anonymous users, green the flow of registered customers and orange the flow of employees. Registered customers and employees can also follow the flow of anonymous users, and employees can also follow the flow of registered customers.

![Admin Flow](../images/AdminFlow.png)
> Navigation diagram of the administrators.

## Entities
1. **Entity 1**: User.
2. **Entity 2**: Image.
3. **Entity 3**: Ingredient.
4. **Entity 4**: Product.
5. **Entity 5**: Combo.
6. **Entity 6**: Order.
7. **Entity 7**: OrderLine.
8. **Entity 8**: Settings.
9. **Entity 9**: ChoiceGroup.
10. **Entity 10**: OrderLineChoice.
11. **Entity 11**: IngredientGroup.
12. **Entity 12**: CategoryExtra.
13. **Entity 13**: IngredientChange.

Compared to the first version of the analysis, two entities have been added. **Combo** is a special type of product that groups several products (in version 0.2, through its choice groups), and **OrderLine** replaces the direct relation between Order and Product, so that each line of an order stores its quantity and the price paid. **Settings** was added later to store the delivery cost and the cancellation fee, which the administrator can change. In version 0.2, **ChoiceGroup** (a slot of an open kombo where the customer chooses a product, for example the drink) and **OrderLineChoice** (the product chosen for a slot in an order line) were added for the kombos with groups to choose, and the sizes were added to Product, OrderLine and Settings. For the customization of the products, **IngredientGroup** (a group of ingredients of a product where the customer chooses which ones and how many, for example the syrup of an ice cream), **CategoryExtra** (an ingredient that can be added to every product of a category, for example bacon to the burgers) and **IngredientChange** (a change of the customer in a product of an order: an ingredient removed, an extra added or an ingredient chosen in a group) were added. For the inventory, Product keeps whether it was deactivated automatically because an ingredient ran out (`outOfStock`), so it is activated again when there is stock.

- User - Order (1:N): a user can place several orders, but an order belongs to one user (anonymous orders do not have a user).

- Order - OrderLine (1:N): an order is made up of N lines, and each line belongs to one order. The lines are created and deleted with their order.

- OrderLine - Product (N:1): each line refers to one product (or combo), and a product can appear in N lines of different orders.

- Product - Ingredient (N:N): a product contains N ingredients, each one with the quantity used, and an ingredient can be in N products.

- Combo - Product (inheritance): a combo is a product, so it can be shown in the menu, added to the cart and ordered like any other product.

- Combo - ChoiceGroup (1:N): a kombo is made of N groups (slots); each group belongs to one kombo and is created and deleted with it. A group with a single option works as a fixed product.

- ChoiceGroup - Product (N:N options, N:1 default): a slot offers N products, chosen by the administrator, or every active drink ("Todas las bebidas", without a stored list); one of them is its default product.

- OrderLine - OrderLineChoice (1:N): the line of a kombo stores the product chosen for each slot (N:1 with Product). It copies the id and the name of the slot, so past orders do not change if the administrator changes the slots.

- Product - IngredientGroup (1:N): a product can have N groups of ingredients; each group belongs to one product and is created and deleted with it.

- IngredientGroup - Ingredient (N:N options, N:1 default): a group offers N ingredients, one of them its default ingredient.

- CategoryExtra - Ingredient (N:1): each extra of a category is an ingredient, with its price, its most units and the quantity used by each unit. A category has N extras (the category is a text, not an entity).

- OrderLine - IngredientChange and OrderLineChoice - IngredientChange (1:N): the changes of the customer in the product of a line, or in a product chosen in a kombo (N:1 with Ingredient). They copy the names of the ingredient and of the group, so past orders do not change (the reference to the ingredient is removed when the administrator deletes it).

- Image - User (1:1): each user can have a profile picture, and an image belongs to one user.

- Settings has no relations: it is a single row with the values of the restaurant that the administrator can change (the delivery cost and the cancellation fee).

- Image - Product (1:1): each product can have a picture, and an image belongs to one product.

The following diagram shows the entities and their relations. A combo is a product, so it also has the relations of Product (image, ingredients and order lines).

```mermaid
erDiagram
    direction LR
    USER |o--o{ ORDER : places
    USER ||--o| IMAGE : "profile picture"
    ORDER ||--|{ ORDER_LINE : contains
    ORDER_LINE }o--|| PRODUCT : refers
    PRODUCT ||--o| IMAGE : picture
    PRODUCT }o--o{ INGREDIENT : "uses (quantity)"
    COMBO ||--|| PRODUCT : "is a"
    COMBO ||--o{ CHOICE_GROUP : "has slots"
    CHOICE_GROUP }o--o{ PRODUCT : "offers (options)"
    CHOICE_GROUP }o--|| PRODUCT : "default"
    ORDER_LINE ||--o{ ORDER_LINE_CHOICE : "chosen products"
    ORDER_LINE_CHOICE }o--|| PRODUCT : chosen
    PRODUCT ||--o{ INGREDIENT_GROUP : "groups of ingredients"
    INGREDIENT_GROUP }o--o{ INGREDIENT : "offers (options)"
    INGREDIENT_GROUP }o--|| INGREDIENT : "default"
    CATEGORY_EXTRA }o--|| INGREDIENT : "extra of a category"
    ORDER_LINE ||--o{ INGREDIENT_CHANGE : "changes"
    ORDER_LINE_CHOICE ||--o{ INGREDIENT_CHANGE : "changes"
    INGREDIENT_CHANGE }o--|| INGREDIENT : "removed, added or chosen"
    SETTINGS
```

**Legend.** Each end of a line shows how many entities of that side take part in the relation: the outer symbol is the maximum and the inner symbol (next to the line) is the minimum.

| Symbol at the end of the line | Meaning | Example |
| :---: | :--- | :--- |
| `‖` (two bars) | Exactly one | An order line belongs to exactly one order |
| `o\|` (circle and bar) | Zero or one | An order has zero or one user (anonymous orders have none) |
| `\|<` (bar and crow's foot) | One or more | An order has one or more lines |
| `o<` (circle and crow's foot) | Zero or more | A user places zero or more orders |

The text on each line names the relation, and *(quantity)* means that the relation also stores a quantity (for example, the grams of an ingredient used by a product). `SETTINGS` has no lines because it is not related to other entities.

### Entity attributes
**User**
- Id: identifier.
- Name.
- Surname.
- Email: unique, used to log in.
- Phone number.
- Password.
- Role: customer, employee or administrator.
- Addresses: list of saved addresses.
- Image.

The last order of a user is not stored as an attribute: it is obtained from the orders of the user, sorted by date.

**Image**
- Id: identifier.
- Image: binary content, stored in the database.
- Content type: format of the image (for example JPEG or PNG).
- Text: alternative text.

**Ingredient**
- Id: identifier.
- Name.
- Unit of measurement.
- Current stock.
- Alert limit: when the stock is lower than this value, the ingredient is shown as low stock.
- Unit cost: what the restaurant pays for one unit, used to calculate the expenses of the sales.

**Product**
- Id: identifier.
- Name.
- Image.
- Price.
- Description.
- Category.
- Active: boolean that indicates whether it is shown to users.
- Ingredients: ingredients used and the quantity of each one.
- Sizes: the kombos, drinks and sides are sold in small, medium or large size (deduced from the category). The price is the price of the small size.
- Groups of ingredients: the groups where the customer chooses ingredients (IngredientGroup). In the burgers the customer can also remove any ingredient and add the extras of the category.

**Combo** (all the attributes of Product, plus)
- Choice groups: the groups (slots) that make up the kombo, where the customer chooses the products. A group with a single option works as a fixed product. The choices of all the groups are at least 2.

The ingredients used by a combo are the sum of the ingredients of the default product of each group, multiplied by the number of products chosen in it.

**ChoiceGroup**
- Id: identifier.
- Name: for example *Hamburguesa* or *Bebida*.
- Number of choices: how many products the customer chooses (usually 1).
- Options: at least 1 active product that is not a kombo, chosen by the administrator (with a single option the group cannot be changed).
- All drinks: boolean; when it is true the options are every active drink at each moment and no list is stored.
- Default product: one of the options, chosen when the customer does not change it.

**Order**
- Id: identifier.
- Order number: unique, 1000 + id.
- User: empty for anonymous orders and for the counter orders of employees.
- Lines: products of the order (OrderLine).
- Delivery type: eat in, take away or delivery.
- Delivery address.
- Status: in preparation, ready, delivered or cancelled.
- Payment method: card or cash.
- Paid: boolean that indicates whether the order has been paid.
- Cancellation fee: money of a cancelled order that the restaurant keeps (a percentage of the total if the customer cancels a paid order that is already ready, 0 otherwise); the rest of a paid order is given back.
- Customer name, email and phone: data of the checkout form. The phone is only required for home deliveries.
- Creation date.
- Delivery date.
- Delivery cost: only for home deliveries with a subtotal below 25 €, taken from Settings.
- Total price: sum of the lines plus the delivery cost.

**OrderLine**
- Id: identifier.
- Product.
- Product name: name of the product at the time of the purchase.
- Quantity.
- Unit price: price of the product at the time of the purchase, so that past orders do not change if the price changes. It includes the supplement of the size and is always calculated by the server.
- Size: small, medium or large (empty for the products without sizes and for the orders placed before the sizes).
- Size supplement: supplement paid for the size (a kombo pays it once).
- Choices: products chosen for the groups of a kombo (OrderLineChoice), each one with its own changes.
- Changes: changes of the customer in the product (IngredientChange).
- Customization supplement: what the changes add to the unit price, also the ones of the products of a kombo (empty for the orders placed before the customization).

**OrderLineChoice**
- Id: identifier.
- Slot id and slot name: copied from the ChoiceGroup when the order is placed.
- Product and product name: the product chosen and its name at the time of the purchase.

**IngredientGroup**
- Id: identifier.
- Name: for example *Sirope*.
- Included units: units included in the price of the product.
- Most units: the most units that can be chosen in total.
- Extra price: price of each unit above the included ones.
- Quantity: what each unit uses of its ingredient.
- Options and default ingredient: the ingredients to choose and the one chosen without changes.

**CategoryExtra**
- Id: identifier.
- Category: the burgers (the only customizable category).
- Ingredient, quantity used by each unit, price of each unit and most units.

**IngredientChange**
- Id: identifier.
- Kind: removed, extra or chosen (in a group).
- Ingredient and ingredient name: the name at the time of the purchase.
- Units: units added or chosen (0 for a removed ingredient).
- Group id and group name: only for an ingredient chosen in a group, copied when the order is placed.

**Settings**
- Id: identifier.
- Delivery cost: cost of home deliveries (2,50 € by default), changed by the administrator.
- Cancellation fee percentage: part of the total kept when a customer cancels a paid order that is already ready (80 % by default), changed by the administrator.
- Medium and large size supplements: added to the price of the kombos, drinks and sides of that size (0,50 € and 1,00 € by default), changed by the administrator. The small size has no supplement.



## User permissions

| Action | Anonymous | Customer | Employee | Administrator |
| :----- | :-----: | :-----: | :------: | :-----------: |
| View the menu, the product detail and the recommendations | X | X | X | X |
| Sign up | X | | | |
| Log in | | X | X | X |
| Create an order and pay it (simulated payment); employees create counter orders | X | X | X | |
| Customize the products of the order: remove ingredients, add extras and choose the ingredients of their groups | X | X | X | |
| Check out without filling in the data form | | X | | |
| Download the PDF ticket of their own order | X | X | | |
| View their order history and repeat any of their orders | | X | | |
| Cancel their own order while it is in preparation or ready (paying the cancellation fee if it is ready and paid) | | X | | |
| Manage their profile (personal data, password and picture) | | X | X | X |
| Delete their account | | X | X | |
| Manage their saved addresses | | X | | |
| View all the orders | | | X | X |
| Change the status of an order and mark a cash payment as paid | | | X | X |
| Download the PDF ticket of any order | | | X | X |
| View the ingredient inventory | | | X | X |
| View the cash register closing | | | X | X |
| Manage products and kombos (create, edit, deactivate and activate again, picture) | | | | X |
| Change the delivery cost and the cancellation fee | | | | X |
| Change the extras of the customizable categories and the groups of ingredients of the products | | | | X |
| Manage ingredients and restock | | | | X |
| Manage employees and customers: create, see, change and delete their accounts | | | | X |
| View the dashboard and the sales reports | | | | X |


## Entities with associated images
- **User**: profile picture, uploaded, changed or deleted by the user in *Mi perfil* (and by the administrator). Users without a picture are shown with the initial of their name.

- **Product**: picture of the product or kombo, uploaded by the administrator. Products without a picture are shown with the Kombo icon.


## Complementary technology
- **PDF order ticket generation** (OpenPDF, in the server): the ticket of each order will be generated in a PDF. It will contain the name of the restaurant, the order number, the products of the order and the price paid.

- **Email sending** (Spring Mail, in the server): a new user receives a welcome email with their name when their account is created, by themselves (sign up) or by the administrator (customers and employees, each role with its text). It is only sent then, and it never contains the password.


## Advanced query algorithm
- **Cart recommendations**: users will be recommended the products that sell the most at the current hour of the day and are not in the cart yet. The database adds up the units of each active product in the paid orders, not cancelled, of the last 30 days that were placed at that hour, and sorts the products by them; the ones that sell the same (also the ones not sold at that hour) are sorted by their units at any hour, and then by name. When the best-selling products are already in the cart, the next ones are recommended. At first the algorithm was going to use the products most often bought together with the ones of the cart; it was changed in version 0.2 to use the same data as the sales charts by hour.


## Charts
The administrator sees four charts in the *Datos* page, for the period they choose (1 day, 2 days, 1 week or 1 month ago until today, a week of the calendar or from a day to another), with a summary of the income, the expenses (cost of the ingredients) and the profit above them:

- **Sales by hour**: a bar chart with the sales of each hour of the day, adding up the days of the period.
- **Best-selling products by hour**: a stacked bar chart with the units of the 5 best-selling products of the period in each hour.
- **Sales by day**: a bar chart with the sales of each day of the period.
- **Best-selling products by day**: the same 5 products, with their units in each day.
