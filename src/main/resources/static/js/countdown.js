document.addEventListener("DOMContentLoaded", () => {
    const cards = [...document.querySelectorAll("[data-countdown]")];
    const toast = document.getElementById("countdown-toast");
    const notified = new Set();
    const render = () => {
        const now = Date.now();
        for (const card of cards) {
            const remaining = Date.parse(card.dataset.deadline) - now;
            const secondsLeft = Math.max(0, Math.floor(remaining / 1000));
            const days = Math.floor(secondsLeft / 86400);
            const hours = Math.floor(secondsLeft % 86400 / 3600);
            const minutes = Math.floor(secondsLeft % 3600 / 60);
            const seconds = secondsLeft % 60;
            card.querySelector("[data-countdown-value]").textContent =
                `${days}${card.dataset.day} ${String(hours).padStart(2, "0")}:${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`;
            card.dataset.urgency = remaining <= 86400000 ? "red" : remaining <= 259200000 ? "yellow" : "green";
            if (remaining <= 0 && !notified.has(card.dataset.todoId)) {
                notified.add(card.dataset.todoId);
                toast.textContent = `${card.dataset.title}: ${card.dataset.expired}`;
                toast.hidden = false;
                requestAnimationFrame(() => toast.classList.add("countdown-toast-visible"));
                window.setTimeout(() => { toast.classList.remove("countdown-toast-visible"); toast.hidden = true; }, 5000);
            }
        }
    };
    render();
    window.setInterval(render, 1000);
});
