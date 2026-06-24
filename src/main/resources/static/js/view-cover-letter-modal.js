document.addEventListener("DOMContentLoaded", () => {
    document.addEventListener("click", (event) => {
        const openBtn = event.target.closest(".viewCoverLetterBtn");
        if (openBtn) {
            const targetId = openBtn.getAttribute("data-target");
            const modal = document.getElementById(targetId);
            if (modal) {
                modal.classList.remove("hidden");
            }
            return;
        }

        const closeBtn = event.target.closest(".modalClose");
        if (closeBtn) {
            const modal = closeBtn.closest(".cover-letter-modal");
            if (modal) {
                modal.classList.add("hidden");
            }
            return;
        }
        if (event.target.closest(".cover-letter-modal-card")) {
            return;
        }

        const modal = event.target.closest(".cover-letter-modal");
        if (modal) {
            modal.classList.add("hidden");
        }
    });
});