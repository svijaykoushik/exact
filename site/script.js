(() => {
  const modeTabs = document.querySelectorAll(".mode-tab");
  const modePanels = document.querySelectorAll(".mode-panel");
  const themeButtons = document.querySelectorAll(".toggle-btn");
  const modeImages = document.querySelectorAll(".mode-img");

  let activeTheme = "light";

  function setMode(mode) {
    modeTabs.forEach((tab) => {
      const selected = tab.dataset.mode === mode;
      tab.classList.toggle("is-active", selected);
      tab.setAttribute("aria-selected", String(selected));
    });
    modePanels.forEach((panel) => {
      const match = panel.id === `panel-${mode}`;
      panel.classList.toggle("is-active", match);
      panel.hidden = !match;
    });
  }

  function setTheme(theme) {
    activeTheme = theme;
    themeButtons.forEach((btn) => {
      const selected = btn.dataset.theme === theme;
      btn.classList.toggle("is-active", selected);
      btn.setAttribute("aria-pressed", String(selected));
    });
    modeImages.forEach((img) => {
      const src = img.dataset[activeTheme];
      if (!src) return;
      img.style.display = "block";
      if (img.nextElementSibling) {
        img.nextElementSibling.style.display = "none";
        img.nextElementSibling.classList.toggle("dark", activeTheme === "dark");
        const small = img.nextElementSibling.querySelector("small");
        if (small) small.textContent = `site/${src}`;
      }
      img.src = src;
    });
  }

  modeTabs.forEach((tab) => {
    tab.addEventListener("click", () => setMode(tab.dataset.mode));
  });

  themeButtons.forEach((btn) => {
    btn.addEventListener("click", () => setTheme(btn.dataset.theme));
  });
})();
