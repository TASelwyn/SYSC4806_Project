document.addEventListener("DOMContentLoaded", () => {
    const csrfToken = document.querySelector(
        'meta[name="_csrf"]'
    )?.content;

    const csrfHeader = document.querySelector(
        'meta[name="_csrf_header"]'
    )?.content;

    async function apiRequest(url, method, body = null) {
        const headers = {};

        if (body !== null) {
            headers["Content-Type"] = "application/json";
        }

        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }

        const options = {
            method: method,
            headers: headers
        };

        if (body !== null) {
            options.body = JSON.stringify(body);
        }

        return fetch(url, options);
    }

    const createForm = document.getElementById("createBookForm");

    createForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        if (!createForm.reportValidity()) {
            return;
        }

        const formData = new FormData(createForm);

        const newBook = {
            isbn: formData.get("isbn"),
            title: formData.get("title"),
            author: formData.get("author"),
            publisher: formData.get("publisher"),
            description: formData.get("description"),
            imageUrl: formData.get("imageUrl"),
            price: Number(formData.get("price")),
            stockQuantity: Number(formData.get("stockQuantity"))
        };

        const message = document.getElementById("createMessage");

        try {
            const response = await apiRequest(
                "/api/admin/books",
                "POST",
                newBook
            );

            if (response.status === 201) {
                message.textContent = "Book successfully added!";
                message.className = "status-message success";

                createForm.reset();

                window.location.reload();

            } else if (response.status === 409) {
                message.textContent =
                    "A book with this ISBN already exists.";

                message.className = "status-message error";

            } else if (response.status === 400) {
                message.textContent =
                    "Invalid book information. Please check your fields.";

                message.className = "status-message error";

            } else {
                message.textContent =
                    "Unable to create book. Please try again.";

                message.className = "status-message error";
            }

        } catch (error) {
            console.error("Create book error:", error);

            message.textContent =
                "Could not communicate with the server.";

            message.className = "status-message error";
        }
    });

    document.querySelectorAll(".edit-button").forEach(button => {

        button.addEventListener("click", async () => {

            const bookId = button.dataset.bookId;
            const row = button.closest("tr");

            const priceInput = row.querySelector(".edit-price");
            const stockInput = row.querySelector(".edit-stock");

            const price = Number(priceInput.value);
            const stockQuantity = Number(stockInput.value);

            if (!priceInput.reportValidity() ||
                !stockInput.reportValidity()) {
                return;
            }

            if (!Number.isFinite(price) ||
                !Number.isInteger(stockQuantity) ||
                price < 0 ||
                stockQuantity < 0) {

                alert("Please enter a valid price and stock quantity.");
                return;
            }

            const changes = {
                price: price,
                stockQuantity: stockQuantity
            };

            try {
                const response = await apiRequest(
                    `/api/admin/books/${bookId}`,
                    "PATCH",
                    changes
                );

                if (response.ok) {
                    alert("Book successfully updated!");

                    window.location.reload();

                } else if (response.status === 404) {
                    alert("Book could not be found.");

                } else if (response.status === 400) {
                    alert("Invalid price or stock quantity.");

                } else {
                    alert("Unable to update book.");
                }

            } catch (error) {
                console.error("Update book error:", error);

                alert("Could not communicate with the server.");
            }
        });
    });

    document.querySelectorAll(".delete-button").forEach(button => {

        button.addEventListener("click", async () => {

            const bookId = button.dataset.bookId;
            const bookTitle = button.dataset.bookTitle;

            const confirmed = confirm(
                `Are you sure you want to delete "${bookTitle}"?`
            );

            if (!confirmed) {
                return;
            }

            try {
                const response = await apiRequest(
                    `/api/admin/books/${bookId}`,
                    "DELETE"
                );

                if (response.status === 204) {
                    alert("Book successfully deleted!");

                    window.location.reload();

                } else if (response.status === 409) {
                    alert(
                        "This book cannot be deleted because it is referenced by a cart or order."
                    );

                } else if (response.status === 404) {
                    alert("Book could not be found.");

                } else {
                    alert("Unable to delete book.");

                }

            } catch (error) {
                console.error("Delete book error:", error);

                alert("Could not communicate with the server.");
            }
        });
    });

    const searchInput = document.getElementById("bookSearch");

    searchInput.addEventListener("input", () => {

        const searchValue = searchInput.value.toLowerCase();

        document.querySelectorAll(".book-row").forEach(row => {

            const rowText = row.textContent.toLowerCase();

            row.style.display = rowText.includes(searchValue)
                ? ""
                : "none";
        });
    });
});
