# Features

[← Back to README](../README.md)

Features of version 0.1, grouped by the type of user who uses them. The [video](../README.md#video) shows them in use, and [Detailed features](features.md) lists all the features of the project, the implemented ones and the pending ones.

## Anonymous user

### Menu by category

![Menu](images/screenshots/menu.png)

The home page shows the menu of the restaurant, 10 products at a time with a *Más resultados* button. The buttons at the top filter it by category: *Hamburguesas*, *Kombos*, *Acompañamientos*, *Bebidas* and *Postres*. The search box on the right of the categories shows the products whose name contains the text while the user writes, without taking into account upper case or accents, and it can be combined with a category. On small screens the categories are in a *Categorías* drop-down menu, next to the search box. Each card shows the picture, the category, the name, a short description and the price, and its *Añadir* button: once the product is in the cart, it becomes a counter with the units in the cart, where *+* adds one more and *−* removes one.

### Product and kombo detail

![Product detail](images/screenshots/product-detail.png)

The detail of a product shows its picture, price, description and ingredients, and the *Añadir al carrito* button. The detail of a kombo lists its groups: the product of a group with a single option, or the products to choose, each one with a link to its own detail. Drinks and sides have a size selector (*Pequeño*, *Mediano* or *Grande*); the price shown is the one of the chosen size, calculated by the server. The cards of the menu also have an *Añadir* button: it opens the screen to choose the size and, for a kombo, its products, and a product with nothing to choose (a burger or a dessert) is added at once. The rest of the card opens the detail.

### Kombos with groups to choose (version 0.2)

Every kombo is made of groups where the customer chooses a product, for example the side and the drink of *Kombo clásico*, or the burger and the drink of *Kombo a tu gusto*. A group with a single option is a fixed product. Adding a kombo to the cart, from the menu or from its detail, opens a window with a numbered step for each group: its options are cards with their picture, the default one already chosen and marked as *Recomendado*. In a group where several products are chosen (for example the 4 drinks of the family kombo) each option has a counter and the window says how many are left; the button waits until every group is complete. The products of a group with a single option are listed under *Incluye*. The last step is the size, with the supplement of each one, and the window ends with the units and the button *Añadir al carrito* with the total, updated at once. On a phone the window takes the whole screen. Two equal kombos with different choices are two lines of the cart. The size and the chosen products are shown in the cart, the checkout, the confirmation, the order history and the order dashboard, and *Repetir pedido* copies them: if a chosen product is no longer available, the default one is used and the cart says so.

**Price rules.** The server always calculates the price: the current price of the product plus the supplement of its size (set by the administrator; the small size has none), and a kombo pays the supplement once, not once for each product it includes. Any price sent by the browser is ignored. A product with sizes that arrives without a size (carts and orders from before version 0.2) is small, and a kombo that arrives without choices gets the default products.

### Product customization (version 0.2)

Adding a burger to the cart opens the same window, which also shows its ingredients, all checked at first: the customer unchecks the ones they do not want (any of them, also the meat or the bread). Below, the extras of the burgers (bacon, cheddar or more meat), each one with its price and a counter up to its most units. Any product can also have groups of ingredients, like the syrup of *Sundae de chocolate* (the desserts are customized only with them): the default syrup comes chosen, some units are included in the price and each one more adds its price, up to the most units of the group. In a kombo, the product chosen in a group of one product can be customized with *Personalizar* (for example the burger of *Kombo clásico* without tomato). The total of the button includes the changes, calculated by the server. Two equal products with different changes are two lines of the cart, and the changes are shown in the cart, the checkout, the order history, the order detail and the order dashboard, for example *sin lechuga, extra de bacon ×2*.

### Cart

![Cart](images/screenshots/cart.png)

The cart, opened from the icon of the navigation bar (which shows the number of units), lists the products with their size, the products chosen in a kombo, their units and price (calculated again by the server when the cart is opened). The units can be changed and a product can be removed. It shows the subtotal; the delivery cost and the total are calculated in the checkout. The cart is kept in the tab of the browser, so it is not lost after reloading the page, but it is not kept between sessions: it is emptied when the browser is closed, when the user logs out and when another user logs in. An anonymous user who logs in to place the order keeps their cart.

### Recommendations in the cart (version 0.2)

![Recommendations in the cart](images/screenshots/cart-recommendations.png)

Below the products of the cart, or below the message of an empty cart, *Te puede interesar* shows 4 products of the menu that are not in it: the ones that sell the most at the current hour of the day (from 14:00 to 14:59, for example), with the sales of the last 30 days. They have the same cards as the menu: *Añadir* adds a product with nothing to choose at once, and opens the window to choose the size, the products or the changes of the others. The product goes to the list above and the next best-selling one takes its place, so there are recommendations until the whole menu is in the cart. The products that are not sold at that hour come last, sorted by their sales at any hour. Only the products on the menu are recommended, not the deactivated ones or the ones without stock.

### Checkout and simulated payment

![Checkout](images/screenshots/checkout.png)

The checkout asks how the order is delivered (eat in, take away or home delivery, with the address), the contact data (the phone is only required for home deliveries) and the payment method. A card payment is simulated: the card data is only checked in the browser and never sent. Home deliveries cost 2,50 € and are free from 25 €. The summary shows the subtotal, the delivery cost and the total.

### Order confirmation

![Order confirmation](images/screenshots/order-confirmation.png)

After paying, the confirmation shows the order number, the products, the delivery, the payment and the total, and the cart is emptied.

### PDF ticket (version 0.2)

![PDF ticket of an order](images/screenshots/order-ticket.png)

*Descargar ticket (PDF)* opens the ticket of the order in a new tab, where the browser can print it or save it. It is made by the server and has the name of the restaurant, the order number, the date, the delivery, the products with their size, choices and changes, the price of each line, the delivery cost, the total and the payment. An anonymous customer opens it from the confirmation without a session: the link has a secret code of their order. A customer also has it in the detail of each of their orders, and the employees and the administrator in every order of the dashboard (*Ticket*) and in its detail.

### Sign up and log in

![Log in and sign up](images/screenshots/login.png)

The same page has the log in form and the sign up form. A new customer is logged in at once. Each role goes to its own page after logging in: customers to *Mis pedidos*, employees to the order dashboard and the administrator to the users.

## Registered user (customer)

### Checkout with the saved data

![Checkout of a customer](images/screenshots/checkout-customer.png)

A logged in customer does not fill in the contact form: the checkout shows the data of the profile (which can be changed for this order) and the saved addresses to choose one. A new delivery address is saved in the profile.

### My orders, repeat and cancel

![My orders](images/screenshots/my-orders.png)

*Mis pedidos* shows the data of the customer and their last orders, 4 at a time, with their status and total. Each order opens its detail and can be added again to the cart with *Repetir pedido* (with the current prices). An order in preparation or ready can be cancelled with *Cancelar pedido*.

### Order detail

![Order detail](images/screenshots/order-detail.png)

The detail of an order shows the products with the price paid, the delivery, the payment and the totals, and opens its PDF ticket. A customer can only see their own orders.

### Cancel an order

![Cancel an order](images/screenshots/cancel-order.png)

Before cancelling, a window says how much is given back: everything if the order is still in preparation, and the total minus the cancellation fee (80 % by default) if it is ready and paid. The payment of a cancelled order is shown as *Devuelto*.

### My profile

![My profile](images/screenshots/my-profile.png)

*Mi perfil* groups the settings of the account in tabs: personal data and profile picture (*Perfil*), password (*Seguridad*), saved addresses (*Direcciones*) and deletion of the account (*Cuenta*). The email cannot be changed, and the password needs the current one.

## Employee

### Order dashboard

![Order dashboard](images/screenshots/order-dashboard.png)

The *Pendientes* tab lists the orders in preparation and ready, oldest first, with the minutes they have been waiting (in red after 10 minutes). The employee marks an order as ready, charges a cash order, delivers it once it is paid or cancels it after a confirmation. The *Terminados* tab shows the orders delivered or cancelled today. Every order has a *Ticket* button that opens its PDF ticket to print it. The lists are read again every 30 seconds.

### Counter orders

![Counter order](images/screenshots/counter-order.png)

An employee takes the order of a customer at the counter with the same menu, cart and checkout (*Pedido en mostrador*): only the name of the customer is required, and a card is paid with the card reader of the restaurant.

### Inventory (version 0.2)

![Inventory of the employees](images/screenshots/employee-inventory.png)

The *Inventario* link of the employees opens the stock left of each ingredient with its unit and its status: *Correcto*, *Stock bajo* (soft orange shade) or *Agotado* (red). The ones that ran out come first, then the low ones and then the rest, and the *Ver solo los agotados y con stock bajo* switch shows only the ones that need stock. It is read only (the administrator changes it) and it is read again every 30 seconds, so it follows the orders. On phones and tablets each ingredient is shown as a card.

## Administrator

The pages of the administrator (*Productos*, *Inventario*, *Usuarios*, *Datos* and *Ajustes*) are in the *Administración* menu of the navigation bar. For every role, the name and the picture of the user open a menu with their email, role, *Mi perfil* and *Cerrar sesión*.

### Products and kombos

![Products](images/screenshots/admin-products.png)

The products page shows every product and kombo, the deactivated ones in grey, with *Modificar* and *Desactivar* or *Activar*. Products are never deleted, because the orders keep them.

### Product and kombo forms

![Kombo form](images/screenshots/kombo-form.png)

The product form has the name, price, description, category, picture, the ingredients with their quantities and its groups of ingredients (*Grupos de ingredientes*: name, units included in the price, most units, price of each unit above the included ones, quantity of the ingredient that each unit uses, the options and the default ingredient). The kombo form has its choice groups (*Grupos de elección*: name, how many products are chosen, the options, chosen with a search box and checkboxes, or *Todas las bebidas*, and the default product) and the price written by the administrator, with the sum of the default products as a reference. A new kombo starts with the groups *Hamburguesa*, *Acompañamiento* and *Bebida* (every drink), which can be changed, removed or added to. A kombo has at least one group and at least 2 products, and each group at least one option (a single option is a fixed product). Ingredients are chosen from a list that can also be filtered by writing.

### Deactivating a product of a kombo

![Product in active kombos](images/screenshots/product-in-kombo.png)

A product that is an option or the default product of a group of an active kombo cannot be deactivated (a drink that is only offered because of *Todas las bebidas* can be deactivated: it simply stops being offered). A window lists those kombos: the product can be removed from each one right there, changing the price of the kombo at the same time. A group where it is the only option is removed, and where it is the default product the first option left takes its place. Only a kombo that would keep fewer than 2 products has to be changed or deactivated instead. When no kombo is left, the product is deactivated from the same window. A deactivated kombo can be activated again unless a group has its default product deactivated or no active option; the reason is shown in the card of the kombo.

### Inventory (version 0.2)

![Inventory](images/screenshots/admin-inventory.png)

The *Inventario* page lists the ingredients as the inventory of the employees does: the ones that ran out first, then the low ones and then the rest, each group sorted by name, with *Añadir ingrediente* at the top and the *Ver solo los agotados y con stock bajo* switch. Each row has the stock left in a box that the administrator can change and save with *Guardar*, the alert limit, and *Modificar* (name, unit, stock, alert limit and cost of one unit) and *Eliminar*. The stock goes down with every order (also with the extras added and without the ingredients removed by the customer) and the list is read again every 30 seconds. A cancelled order gives nothing back, because the food cannot be used again. The ingredients below their alert limit are shown with a soft orange shade (*Stock bajo*) and the ones that ran out in red (*Agotado*). On phones and tablets each ingredient is shown as a card. When there is not enough stock of an ingredient for one unit of a product, the product leaves the menu, and so do the kombos whose default product it is; they come back when the administrator adds stock. An ingredient used by a product or by the extras of a category cannot be deleted: the window says which ones use it.

### Users

![Users](images/screenshots/admin-users.png)

The administrator lists the users, creates customers and employees with their first password, and changes their personal data, picture and addresses, or deletes their account.

### Sales data (version 0.2)

![Sales data](images/screenshots/admin-sales.png)

The *Datos* page of the *Administración* menu shows the sales of the chosen period: from 1 day, 2 days, 1 week (at first) or 1 month ago until today, a week of the calendar (*Elegir semana*: any day chooses its week, from Monday to Sunday) or from a day to another (*Elegir fechas*, a year at most). At the top, the income, the expenses, the profit and the number of orders of the period. Below, four charts: the sales and the 5 best-selling products by hour (each bar adds up that hour of every day) and by day. A product has the same colour in both charts, each bar shows its values when the mouse is over it, and *Ver los datos en una tabla* shows the exact numbers of each chart. Only the orders that are paid and not cancelled count, and the expenses are the cost of the ingredients they used (written by the administrator in the inventory).

### Settings

![Settings](images/screenshots/admin-settings.png)

The administrator sets the delivery cost of home deliveries, the percentage of the total that the restaurant keeps when a customer cancels a paid order that is already ready, and the supplements of the medium and large sizes. Below, the extras of the burgers: the ingredients that the customer can add to any burger, each one with the quantity that each unit uses, its price and its most units.

## Every user

### Error pages

![Page not found](images/screenshots/not-found.png)

A page that does not exist, a page of another role and an error of the server are shown with the same style as the rest of the application.
