document.addEventListener("DOMContentLoaded", () => {
    for (const form of document.querySelectorAll("form")) {
        const naturalInput = form.querySelector("[data-smart-date]");
        const dateField = form.querySelector("input[type=hidden][name=dueDate]");
        const preview = form.querySelector("[data-smart-date-preview]");
        if (!naturalInput || !dateField || !preview) continue;

        let timer;
        let latestRequest = 0;
        let resolved = naturalInput.value;
        const parse = async () => {
            const value = naturalInput.value.trim();
            const requestNumber = ++latestRequest;
            if (!value) {
                resolved = "";
                preview.textContent = "";
                return true;
            }
            try {
                const response = await fetch(`/api/date/parse?input=${encodeURIComponent(value)}`);
                const result = await response.json();
                if (requestNumber !== latestRequest) return false;
                if (!result.valid || !result.date) {
                    resolved = "";
                    preview.textContent = naturalInput.dataset.invalid;
                    return false;
                }
                resolved = result.date;
                preview.textContent = `${naturalInput.dataset.preview}: ${result.date}`;
                return true;
            } catch {
                resolved = "";
                preview.textContent = naturalInput.dataset.unavailable;
                return false;
            }
        };

        naturalInput.addEventListener("input", () => {
            preview.textContent = "";
            window.clearTimeout(timer);
            timer = window.setTimeout(parse, 300);
        });
        form.addEventListener("submit", async (event) => {
            if (form.dataset.smartDateReady === "true") return;
            event.preventDefault();
            window.clearTimeout(timer);
            const valid = await parse();
            if (!valid) return;
            dateField.value = resolved;
            form.dataset.smartDateReady = "true";
            form.requestSubmit(event.submitter);
        });
    }
});
