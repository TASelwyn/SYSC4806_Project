const searchInput = document.getElementById("bookSearch")

searchInput.addEventListener("input", function() {
    const searchValue = this.value.toLowerCase();

    const rows = document.querySelectorAll(".book-row");

    rows.forEach(row => {
        const rowText = row.textContext.toLowerCase();

        row.style.display =
            rowText.includes(searchValue) ? "" : "none";
    });
});

document.querySelectorAll(".delete-form").forEach(form => {
    form.addEventListener("submit", function(event) {
        const button = form.querySelector(".delete-button");
        const bookTitle = button.dataset.bookTitle;

        const confirmed = confirm(
            `Are you sure you want to remove ${bookTitle} from the catalog?`
        );

        if (!confirmed) {
            event.preventDefault();
        }
    });
});