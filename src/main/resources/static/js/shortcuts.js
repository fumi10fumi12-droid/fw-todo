class ShortcutManager {
    constructor() {
        this.dialog = null;
        this.activeRow = -1;
        document.addEventListener("keydown", (event) => this.handleKeydown(event));
    }

    async showHelp() {
        if (!this.dialog) {
            this.dialog = document.createElement("dialog");
            this.dialog.className = "shortcut-dialog";
            this.dialog.setAttribute("aria-labelledby", "shortcut-title");
            const title = document.createElement("h2");
            title.id = "shortcut-title";
            title.textContent = document.documentElement.lang === "ja" ? "キーボードショートカット" : "Keyboard shortcuts";
            const content = document.createElement("div");
            content.className = "shortcut-content";
            const close = document.createElement("button");
            close.type = "button";
            close.className = "btn sub";
            close.textContent = document.documentElement.lang === "ja" ? "閉じる" : "Close";
            close.addEventListener("click", () => this.dialog.close());
            this.dialog.append(title, content, close);
            document.body.append(this.dialog);
            try {
                const response = await fetch("/api/shortcuts", { headers: { Accept: "application/json" } });
                if (!response.ok) throw new Error("Shortcut help unavailable");
                const shortcuts = await response.json();
                const list = document.createElement("dl");
                for (const shortcut of shortcuts) {
                    const keys = document.createElement("dt");
                    keys.textContent = shortcut.keys;
                    const action = document.createElement("dd");
                    action.textContent = shortcut.action;
                    list.append(keys, action);
                }
                content.replaceChildren(list);
            } catch {
                content.textContent = document.documentElement.lang === "ja"
                    ? "ショートカット一覧を読み込めませんでした。" : "Shortcut help could not be loaded.";
            }
        }
        this.dialog.showModal();
    }

    handleKeydown(event) {
        if (event.key === "Escape") {
            if (this.dialog?.open) this.dialog.close();
            else document.activeElement?.blur();
            return;
        }
        const target = event.target;
        const editing = target instanceof HTMLElement &&
            (target.matches("input, textarea, select") || target.isContentEditable);
        if (editing) return;

        if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "n") {
            event.preventDefault();
            window.location.assign("/todos/new");
        } else if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "s") {
            const isFormPage = window.location.pathname === "/todos/new" || /\/todos\/\d+\/edit$/.test(window.location.pathname);
            const form = isFormPage ? document.querySelector("main form[method='post']") : null;
            if (form) { event.preventDefault(); form.requestSubmit(); }
        } else if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "f") {
            const search = document.querySelector("#keyword");
            if (search) { event.preventDefault(); search.focus(); }
        } else if (event.key === "?") {
            event.preventDefault();
            this.showHelp();
        } else if (event.key === "ArrowDown" || event.key === "ArrowUp") {
            const rows = [...document.querySelectorAll(".todo-table tbody tr")];
            if (rows.length === 0) return;
            event.preventDefault();
            this.activeRow = Math.max(0, Math.min(rows.length - 1,
                (this.activeRow < 0 ? 0 : this.activeRow) + (event.key === "ArrowDown" ? 1 : -1)));
            rows[this.activeRow].querySelector("a.link[href]")?.focus();
        } else if (event.key === "Enter" && this.activeRow >= 0) {
            const rows = document.querySelectorAll(".todo-table tbody tr");
            rows[this.activeRow]?.querySelector("a.link[href^='/todos/']")?.click();
        } else if (event.code === "Space" && this.activeRow >= 0) {
            const rows = document.querySelectorAll(".todo-table tbody tr");
            const checkbox = rows[this.activeRow]?.querySelector('input[type="checkbox"]');
            if (checkbox) { event.preventDefault(); checkbox.click(); }
        }
    }
}

new ShortcutManager();
