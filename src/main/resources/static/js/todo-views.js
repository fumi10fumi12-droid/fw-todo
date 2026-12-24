document.addEventListener("DOMContentLoaded", () => {
    const buttons = [...document.querySelectorAll(".view-switch-button")];
    if (!buttons.length) return;

    const storageKey = "todo-list-view";
    const mobile = window.matchMedia("(max-width: 480px)");
    let selected = document.documentElement.dataset.todoView || "list";

    function applyView() {
        const effective = mobile.matches && selected === "table" ? "list" : selected;
        document.documentElement.dataset.todoView = effective;
        buttons.forEach((button) => {
            const active = button.dataset.view === effective;
            button.setAttribute("aria-pressed", String(active));
            button.disabled = mobile.matches && button.dataset.view === "table";
        });
    }

    buttons.forEach((button) => {
        button.addEventListener("click", () => {
            if (button.disabled) return;
            selected = button.dataset.view;
            try { localStorage.setItem(storageKey, selected); } catch (error) { }
            applyView();
        });
    });

    mobile.addEventListener("change", applyView);
    applyView();
});
