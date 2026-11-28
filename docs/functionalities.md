# Features

[← Back to README](../README.md)

Features of version 0.1, grouped by the type of user who uses them. The [video](../README.md#video) shows them in use, and [Detailed features](features.md) lists all the features of the project, the implemented ones and the pending ones.

## Anonymous user

### Menu by category

![Menu](images/screenshots/menu.png)

The home page shows the menu of the restaurant, 10 products at a time with a *Más resultados* button. The buttons at the top filter it by category: *Hamburguesas*, *Kombos*, *Acompañamientos*, *Bebidas* and *Postres*. Each card shows the picture, the category, the name, a short description and the price.

### Product and kombo detail

![Product detail](images/screenshots/product-detail.png)

The detail of a product shows its picture, price, description and ingredients, and the *Añadir al carrito* button. The detail of a kombo also lists the products it includes, each one with a link to its own detail.

### Cart

![Cart](images/screenshots/cart.png)

The cart, opened from the icon of the navigation bar (which shows the number of units), lists the products with their units and price. The units can be changed and a product can be removed. It shows the subtotal; the delivery cost and the total are calculated in the checkout. The cart is kept in the browser, so it is not lost after reloading the page.

### Checkout and simulated payment

![Checkout](images/screenshots/checkout.png)

The checkout asks how the order is delivered (eat in, take away or home delivery, with the address), the contact data (the phone is only required for home deliveries) and the payment method. A card payment is simulated: the card data is only checked in the browser and never sent. Home deliveries cost 2,50 € and are free from 25 €. The summary shows the subtotal, the delivery cost and the total.

### Order confirmation

![Order confirmation](images/screenshots/order-confirmation.png)

After paying, the confirmation shows the order number, the products, the delivery, the payment and the total, and the cart is emptied.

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

The detail of an order shows the products with the price paid, the delivery, the payment and the totals. A customer can only see their own orders.

### Cancel an order

![Cancel an order](images/screenshots/cancel-order.png)

Before cancelling, a window says how much is given back: everything if the order is still in preparation, and the total minus the cancellation fee (80 % by default) if it is ready and paid. The payment of a cancelled order is shown as *Devuelto*.

### My profile

![My profile](images/screenshots/my-profile.png)

*Mi perfil* groups the settings of the account in tabs: personal data and profile picture (*Perfil*), password (*Seguridad*), saved addresses (*Direcciones*) and deletion of the account (*Cuenta*). The email cannot be changed, and the password needs the current one.

## Employee

### Order dashboard

![Order dashboard](images/screenshots/order-dashboard.png)

The *Pendientes* tab lists the orders in preparation and ready, oldest first, with the minutes they have been waiting (in red after 10 minutes). The employee marks an order as ready, charges a cash order, delivers it once it is paid or cancels it after a confirmation. The *Terminados* tab shows the orders delivered or cancelled today. The lists are read again every 30 seconds.

### Counter orders

![Counter order](images/screenshots/counter-order.png)

An employee takes the order of a customer at the counter with the same menu, cart and checkout (*Pedido en mostrador*): only the name of the customer is required, and a card is paid with the card reader of the restaurant.

## Administrator

### Products and kombos

![Products](images/screenshots/admin-products.png)

The products page shows every product and kombo, the deactivated ones in grey, with *Modificar* and *Desactivar* or *Activar*. Products are never deleted, because the orders keep them.

### Product and kombo forms

![Kombo form](images/screenshots/kombo-form.png)

The product form has the name, price, description, category, picture and the ingredients with their quantities. The kombo form has its products with their units and the price written by the administrator, with the sum of its products as a reference. Ingredients and products are chosen from a list that can also be filtered by writing.

### Deactivating a product of a kombo

![Product in active kombos](images/screenshots/product-in-kombo.png)

A product in an active kombo cannot be deactivated. A window lists those kombos: the product can be removed from each one right there, changing the price of the kombo at the same time, and a kombo that would keep fewer than 2 products can be deactivated. When no kombo is left, the product is deactivated from the same window.

### Users

![Users](images/screenshots/admin-users.png)

The administrator lists the users, creates customers and employees with their first password, and changes their personal data, picture and addresses, or deletes their account.

### Settings

![Settings](images/screenshots/admin-settings.png)

The administrator sets the delivery cost of home deliveries and the percentage of the total that the restaurant keeps when a customer cancels a paid order that is already ready.

## Every user

### Error pages

![Page not found](images/screenshots/not-found.png)

A page that does not exist, a page of another role and an error of the server are shown with the same style as the rest of the application.
