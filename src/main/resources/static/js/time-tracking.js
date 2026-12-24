document.addEventListener("DOMContentLoaded", () => {
    const estimateField = document.getElementById("estimatedMinutes");
    const estimateForm = estimateField?.closest("form");
    if (estimateForm) {
        const hours = document.getElementById("estimateHours");
        const minutes = document.getElementById("estimateMinutes");
        const total = document.getElementById("estimatedMinutes");
        const updateEstimate = () => {
            const hourValue = Math.max(0, Number.parseInt(hours.value, 10) || 0);
            const minuteValue = Math.min(59, Math.max(0, Number.parseInt(minutes.value, 10) || 0));
            total.value = hourValue * 60 + minuteValue || "";
        };
        hours.addEventListener("input", updateEstimate);
        minutes.addEventListener("input", updateEstimate);
        estimateForm.addEventListener("submit", updateEstimate);
    }

    const timer = document.getElementById("task-timer");
    if (!timer) return;
    const button = document.getElementById("timer-toggle");
    const display = document.getElementById("timer-display");
    let startedAt = 0;
    let interval;
    let running = false;
    const draw = () => {
        const elapsed = Math.floor((Date.now() - startedAt) / 1000);
        display.textContent = `${String(Math.floor(elapsed / 3600)).padStart(2, "0")}:${String(Math.floor(elapsed / 60) % 60).padStart(2, "0")}:${String(elapsed % 60).padStart(2, "0")}`;
    };
    button.addEventListener("click", async () => {
        if (!running) {
            running = true;
            startedAt = Date.now();
            interval = window.setInterval(draw, 1000);
            button.textContent = button.dataset.stop;
            return;
        }
        running = false;
        window.clearInterval(interval);
        const minutes = Math.max(1, Math.ceil((Date.now() - startedAt) / 60000));
        button.disabled = true;
        try {
            const response = await fetch(`/api/todos/${timer.dataset.todoId}/time`, {
                method: "POST",
                headers: { "Content-Type": "application/json", "X-CSRF-TOKEN": timer.dataset.csrf },
                body: JSON.stringify({ minutes })
            });
            if (!response.ok) throw new Error("Could not save time");
            window.location.reload();
        } catch {
            button.disabled = false;
            button.textContent = button.dataset.start;
            window.alert(button.dataset.error);
        }
    });
    window.addEventListener("beforeunload", (event) => {
        if (!running) return;
        event.preventDefault();
        event.returnValue = "";
    });
});
