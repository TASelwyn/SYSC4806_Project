/*
 * Fills the "Suggested for you" section (templates/fragments/recommendations.html)
 * from GET /api/users/{userId}/recommendations.
 */
(function () {
    const LIMIT = 4; // one full row on desktop

    const priceFormat = new Intl.NumberFormat("en-CA", {
        style: "currency",
        currency: "CAD"
    });

    function createCard(book) {
        const card = document.createElement("div");
        card.className = "book-card";

        // Always add the cover box, so cards without an image still line up
        const cover = document.createElement("div");
        cover.className = "recommendation-cover";
        if (book.imageUrl) {
            const image = document.createElement("img");
            image.src = book.imageUrl;
            image.alt = ""; // decorative: the title is right below
            image.addEventListener("error", () => image.remove());
            cover.appendChild(image);
        }

        const title = document.createElement("h3");
        const link = document.createElement("a");
        link.href = "/books/" + encodeURIComponent(book.id);
        link.textContent = book.title;
        title.appendChild(link);

        const author = document.createElement("p");
        author.className = "author";
        author.textContent = book.author;

        const price = document.createElement("p");
        price.className = "price";
        price.textContent = priceFormat.format(book.price);

        card.append(cover, title, author, price);
        return card;
    }

    async function loadRecommendations() {
        const section = document.getElementById("recommendations");
        const grid = document.getElementById("recommendations-grid");
        const emptyMessage = document.getElementById("recommendations-empty");
        const userId = window.Amazin?.getCurrentUserId();

        if (!section || !userId) return;

        try {
            const response = await fetch(
                `/api/users/${encodeURIComponent(userId)}/recommendations?limit=${LIMIT}`
            );
            if (!response.ok) {
                throw new Error("Unable to load recommendations: " + response.status);
            }

            const books = await response.json();

            grid.replaceChildren(...books.map(createCard));
            emptyMessage.hidden = books.length > 0;
            section.hidden = false;
        } catch (error) {

            console.error(error);
        }
    }


    document.addEventListener("DOMContentLoaded", loadRecommendations);
})();
