document.addEventListener("DOMContentLoaded", () => {
    if (document.getElementById("profileWrapper") != null) {
        const btn = document.getElementById("pfpBtn");
        const dropdown = document.getElementById("profileDropdown");
        const wrapper = document.getElementById("profileWrapper");

        btn.addEventListener("click", (e) => {
            e.stopPropagation();
            dropdown.classList.toggle("hidden");
        });

        document.addEventListener("click", (e) => {
            if (!wrapper.contains(e.target)) {
                dropdown.classList.add("hidden");
            }
        });
    }
});