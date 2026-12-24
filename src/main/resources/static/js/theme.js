document.addEventListener("DOMContentLoaded", () => {
    const button = document.getElementById("theme-toggle");
    if (!button) return;
    const icon = button.querySelector(".material-icons");
    const update = (theme) => {
        document.documentElement.dataset.theme = theme;
        icon.textContent = theme === "dark" ? "light_mode" : "dark_mode";
        button.setAttribute("aria-label", theme === "dark" ? button.dataset.lightLabel : button.dataset.darkLabel);
        button.setAttribute("aria-pressed", String(theme === "dark"));
    };
    update(document.documentElement.dataset.theme || "light");
    const colorScheme = window.matchMedia("(prefers-color-scheme: dark)");
    colorScheme.addEventListener("change", (event) => {
        let saved = null;
        try { saved = localStorage.getItem("todo-theme"); } catch (error) { }
        if (!saved) update(event.matches ? "dark" : "light");
    });
    button.addEventListener("click", () => {
        const theme = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
        try { localStorage.setItem("todo-theme", theme); } catch (error) { }
        update(theme);
    });
});
