// Sydue Marketing Website — Config, Theme Toggle, Dual-Mode Waitlist/Play Switch & Lightbox
(() => {
  // Flip LAUNCH_MODE to "live" and set PLAY_STORE_URL when Sydue ships on Google Play.
  const CONFIG = {
    LAUNCH_MODE: "waitlist", // "waitlist" | "live"
    WAITLIST_ENDPOINT: "",   // Optional POST endpoint accepting JSON { email, source }
    PLAY_STORE_URL: "https://play.google.com/store/apps/details?id=com.aistudio.sixtyplan.kqzvnx",
  };

  // --- Theme persistence (Light / Dark) ---
  const root = document.documentElement;
  const toggleBtn = document.getElementById("themeToggle");
  const savedTheme = localStorage.getItem("sydue_theme");
  const prefersDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
  const initialTheme = savedTheme === "dark" || savedTheme === "light"
    ? savedTheme
    : (prefersDark ? "dark" : "light");

  function applyTheme(theme) {
    root.setAttribute("data-theme", theme);
    localStorage.setItem("sydue_theme", theme);
    if (toggleBtn) {
      toggleBtn.setAttribute(
        "aria-label",
        theme === "dark" ? "Switch to light mode" : "Switch to dark mode"
      );
    }
  }

  applyTheme(initialTheme);
  if (toggleBtn) {
    toggleBtn.addEventListener("click", () => {
      const next = root.getAttribute("data-theme") === "dark" ? "light" : "dark";
      applyTheme(next);
    });
  }

  // --- Dual-mode CTA switch (Waitlist vs Google Play live) ---
  document.querySelectorAll("[data-launch-slot]").forEach((slot) => {
    const form = slot.querySelector("[data-waitlist-form]");
    const status = slot.querySelector("[data-form-status]");
    const playSlot = slot.querySelector("[data-play-slot]");
    const playLink = slot.querySelector("[data-play-link]");

    if (CONFIG.LAUNCH_MODE === "live") {
      if (form) form.hidden = true;
      if (status) status.hidden = true;
      if (playSlot && playLink) {
        playSlot.hidden = false;
        playLink.href = CONFIG.PLAY_STORE_URL;
      }
      return;
    }

    if (!form || !status) return;
    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      const emailInput = form.querySelector('input[type="email"]');
      const honeypot = form.querySelector('input[name="website"]');
      if (honeypot && honeypot.value.trim() !== "") return;

      const email = emailInput ? emailInput.value.trim() : "";
      const valid = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
      if (!valid) {
        status.textContent = "Please enter a valid email address.";
        status.classList.add("error");
        return;
      }

      status.classList.remove("error");
      if (!CONFIG.WAITLIST_ENDPOINT) {
        status.textContent = "Preview mode: connect WAITLIST_ENDPOINT in script.js to store signups.";
        form.reset();
        return;
      }

      try {
        status.textContent = "Saving your spot…";
        const res = await fetch(CONFIG.WAITLIST_ENDPOINT, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ email, source: "sydue-website" }),
        });
        if (!res.ok) throw new Error("Request failed");
        status.textContent = "You're on the list — we'll email you on launch day.";
        form.reset();
      } catch (_err) {
        status.textContent = "Could not save your email right now. Please try again.";
        status.classList.add("error");
      }
    });
  });

  // --- Lightbox for preview cards ---
  const lightbox = document.getElementById("lightbox");
  const lightboxContent = document.getElementById("lightboxContent");
  const lightboxCaption = document.getElementById("lightboxCaption");

  function closeLightbox() {
    if (!lightbox) return;
    lightbox.hidden = true;
    if (lightboxContent) lightboxContent.replaceChildren();
  }

  document.querySelectorAll("[data-lightbox-src]").forEach((trigger) => {
    trigger.addEventListener("click", () => {
      if (!lightbox || !lightboxContent || !lightboxCaption) return;
      const preview = trigger.firstElementChild;
      if (!preview) return;
      const clone = preview.cloneNode(true);
      lightboxContent.replaceChildren(clone);
      lightboxCaption.textContent = trigger.getAttribute("data-lightbox-caption") || "";
      lightbox.hidden = false;
    });
  });

  document.querySelectorAll("[data-lightbox-close]").forEach((el) => {
    el.addEventListener("click", closeLightbox);
  });

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && lightbox && !lightbox.hidden) {
      closeLightbox();
    }
  });

  // Footer year
  const yearEl = document.getElementById("year");
  if (yearEl) yearEl.textContent = String(new Date().getFullYear());
})();
