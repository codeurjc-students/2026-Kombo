# Detailed features

[← Back to README](../README.md)

Features of the application by priority and type of user. ✅ means implemented in the current version (0.1) and ⬜ not implemented yet. The features as they were defined at the start of the project are in [Initial features](initial-features.md), and the implemented ones are shown with screenshots in [Features](functionalities.md).

## Basic features (MVP) - version 0.1

**Anonymous user**

- ✅ View the menu on the home page, 10 products at a time with a *Más resultados* button, filtered by category (*Hamburguesas*, *Kombos*, *Acompañamientos*, *Bebidas* and *Postres*).
- ✅ View the detail of a product (picture, price, description and ingredients) or of a kombo (its products, each one with a link to its detail).
- ✅ Add products to the cart and view the cart: change the units, remove products and see the subtotal. The delivery cost and the total are shown in the checkout, once the delivery type is chosen.
- ✅ Choose whether the order is to eat in, take away or be delivered at home. Home deliveries cost 2,50 € (changed by the administrator), and are free from 25 €.
- ✅ Complete the checkout with a contact form: name and email, a phone (required only for home deliveries) and the address of home deliveries.
- ✅ Pay by simulated payment, with a card (the card data is only checked in the browser) or in cash when the order is collected, and see the confirmation with the order number.
- ✅ Sign up (and be logged in at once) and log in.

**Registered user (customer)**

- ✅ All the features of the anonymous user, but without filling in the checkout form: the data of the profile and the saved addresses are used, and a new address is saved in the profile.
- ✅ *Mi perfil*: personal data, profile picture, password change, saved addresses and deletion of the account.
- ✅ *Mis pedidos*: the last orders, 4 at a time, with the detail of each one (products with the price paid, delivery, payment and totals).
- ✅ Cancel an order from *Mis pedidos* or its detail while it is in preparation (everything is given back) or ready (the restaurant keeps a percentage of a paid order, 80 % by default, set by the administrator).

**Employee**

- ✅ Order dashboard: pending orders, oldest first, with the minutes they have been waiting (in red after 10 minutes), and the finished orders of the day. The employee marks an order as ready, charges a cash order, delivers a paid order or cancels it. The lists are read again every 30 seconds.
- ✅ Counter ordering: the employee uses the menu, the cart and the checkout with only the name of the customer.
- ✅ *Mi perfil*: personal data, profile picture, password change and deletion of the account.

**Administrator**

- ✅ Product and kombo management: create and change products (with their category, ingredients and quantities, and picture) and kombos (with their products, units, picture and a price written by the administrator), and deactivate them and activate them again (they are never deleted, because the orders keep them). A product in an active kombo cannot be deactivated: a window lets the administrator remove it from each kombo (changing the price of the kombo) or deactivate the kombo.
- ✅ User management: list the users, create customers and employees, and change and delete their accounts.
- ✅ Settings: delivery cost of home deliveries and cancellation fee.
- ✅ Order dashboard, like the employees.

## Intermediate features - version 0.2

**Anonymous and registered user**

- ✅ Search engine and filters in the menu: a search box next to the categories shows the products whose name contains the text while the user writes, also inside a category. On small screens the categories are in a *Categorías* drop-down menu.
- ✅ Product customisation: any ingredient of a burger can be removed and the extras of the burgers added (for example bacon, set by the administrator in *Ajustes*), and any product can have groups of ingredients to choose (for example the syrup of the ice cream, with the units included and the price of each one more, set in the form of the product). The products of a kombo can be customized too.
- ✅ Open kombos and sizes: kombos where the customer chooses some of the products (for example, the burger and the drink), and sides, drinks and kombos in small, medium or large size, with a supplement set by the administrator.
- ✅ Recommendations section in the cart (*Te puede interesar*): the best-selling products at the current hour that are not in the cart, added from there with the same cards as the menu. When one is added, the next best-selling one takes its place. They are also shown when the cart is empty.
- ⬜ Drop-down side panel to see the current order without leaving the page.
- ✅ Download of the order ticket in PDF, made by the server, from the confirmation (also without a session) and the detail of the order.
- ✅ Welcome email when an account is created, by the customer who signs up or by the administrator (complementary technology).

**Registered user**

- ✅ Repeat an order from *Mis pedidos* or its detail: its products are added to the cart with their current price.

**Employee**

- ✅ Inventory view, read only, with the ingredients in orange if their stock is low and in red if they ran out, shown first (and a filter to see only those).
- ✅ Print or download the PDF ticket of any order, from the order dashboard or its detail.

**Administrator**

- ✅ Product management: association of each product with its list of ingredients and quantities.
- ✅ Inventory management: CRUD of ingredients and alert thresholds, with the stock left written in the list, the ingredients below their threshold in orange and the ones that ran out in red, the stock taken by every order (with the changes of the customer) and the products that run out taken out of the menu until there is stock again. As in the view of the employees, the ones that need stock are shown first and can be filtered.
- ✅ Sales (*Datos*, in the *Administración* menu): income, expenses (cost of the ingredients) and profit, and four charts of the chosen period: sales and best-selling products, by hour and by day. The period is a preset until today (1 day, 2 days, 1 week or 1 month ago), a week of the calendar or from a day to another.
- ✅ Full dashboard: monthly view of the sales and average ticket (the best-selling products and the sales by hour are already in version 0.2).

## Advanced features - version 1.0

**Registered user**

- ⬜ Saved cards: the customer can save a card in the checkout, choose it in later orders and delete it in *Mi perfil*. The number and the holder are encrypted in the database and the CVV is never saved (simulated payment).

**Employee**
- ⬜ Cash register closing.

**Administrator**
- ⬜ Cash register closing.
- ⬜ Estimation of the remaining stock based on historical consumption.
