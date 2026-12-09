
/**
 * Displays previous orders for the logged-in customer.
 */
(function () {

    const ordersList = document.getElementById("orders-list");
    const loadingMessage = document.getElementById("orders-loading");
    const errorMessage = document.getElementById("orders-error");
    const emptyMessage = document.getElementById("orders-empty");

    if (!ordersList) return;

    // Format prices in Canadian dollars.
    function formatPrice(price) {
        return new Intl.NumberFormat("en-CA", {
            style: "currency",
            currency: "CAD"
        }).format(price);
    }

    // Format the date an order was placed.
    function formatDate(date) {
        return new Intl.DateTimeFormat("en-CA", {
            year: "numeric",
            month: "long",
            day: "numeric"
        }).format(new Date(date));
    }

    /**
     * Create the display for a single order.
     */
    function createOrderElement(order) {

        const orderCard = document.createElement("article");
        orderCard.className = "order-card";

        // Order header.
        const header = document.createElement("div");
        header.className = "order-card-header";

        const orderNumber = document.createElement("h2");
        orderNumber.textContent = `Order #${order.id}`;

        const orderDate = document.createElement("p");
        orderDate.className = "order-date";
        orderDate.textContent =
            `Placed on ${formatDate(order.createdAt)}`;

        header.append(orderNumber, orderDate);
        orderCard.appendChild(header);

        // Purchased books.
        const itemsContainer = document.createElement("div");
        itemsContainer.className = "order-items";

        order.items.forEach(item => {

            const itemRow = document.createElement("div");
            itemRow.className = "order-item";

            const itemDetails = document.createElement("div");

            const title = document.createElement("h3");
            title.textContent = item.title;

            const quantity = document.createElement("p");
            quantity.textContent = `Quantity: ${item.quantity}`;

            const unitPrice = document.createElement("p");
            unitPrice.textContent =
                `Unit price: ${formatPrice(item.unitPrice)}`;

            itemDetails.append(title, quantity, unitPrice);

            const subtotal = document.createElement("strong");
            subtotal.textContent = formatPrice(item.subtotal);

            itemRow.append(itemDetails, subtotal);
            itemsContainer.appendChild(itemRow);
        });

        orderCard.appendChild(itemsContainer);

        // Order total.
        const footer = document.createElement("div");
        footer.className = "order-card-footer";

        const totalLabel = document.createElement("strong");
        totalLabel.textContent = "Order Total";

        const totalPrice = document.createElement("strong");
        totalPrice.textContent = formatPrice(order.total);

        footer.append(totalLabel, totalPrice);
        orderCard.appendChild(footer);

        return orderCard;
    }

    /**
     * Retrieve and display all previous orders.
     */
    async function loadOrders() {

        loadingMessage.hidden = false;
        errorMessage.hidden = true;
        emptyMessage.hidden = true;
        ordersList.hidden = true;

        try {
            const response = await fetch("/api/orders/me");

            if (!response.ok) {
                throw new Error(
                    `Unable to retrieve orders (${response.status})`
                );
            }

            const orders = await response.json();

            loadingMessage.hidden = true;

            // Display empty order history.
            if (orders.length === 0) {
                emptyMessage.hidden = false;
                return;
            }

            // Display newest orders first.
            orders.sort((a, b) =>
                new Date(b.createdAt) - new Date(a.createdAt)
            );

            ordersList.replaceChildren();

            orders.forEach(order => {
                ordersList.appendChild(
                    createOrderElement(order)
                );
            });

            ordersList.hidden = false;

        } catch (error) {
            loadingMessage.hidden = true;
            errorMessage.textContent =
                `Unable to load your orders: ${error.message}`;
            errorMessage.hidden = false;

            console.error(error);
        }
    }

    loadOrders();

})();
