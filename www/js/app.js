const questions = [
  "Quelle compétence aimerais-tu apprendre aujourd'hui ?",
  "Quel est ton plus grand projet actuellement ?",
  "Quelle destination aimerais-tu découvrir ?",
  "Quelle innovation technologique te fascine ?",
  "Quel livre ou film recommanderais-tu ?",
  "Comment imagines-tu le futur de l'intelligence artificielle ?",
  "Quelle langue aimerais-tu apprendre ?",
  "Quel est ton objectif cette semaine ?"
];

let currentPage = "home";

function page(name) {
  document.querySelectorAll(".screen").forEach(s => s.classList.add("hidden"));
  const target = document.getElementById(name);
  if (target) target.classList.remove("hidden");

  document.querySelectorAll("nav button").forEach(b => b.classList.remove("selected"));
  const selected = document.querySelector(`[data-page="${name}"]`);
  if (selected) selected.classList.add("selected");

  currentPage = name;
}

function refresh() {
  const shuffled = [...questions].sort(() => Math.random() - 0.5);
  const html = shuffled.slice(0, 3).map((q, i) =>
    `<div class="question" onclick="useQuestion(this)">
      <b>0${i + 1}</b> ${q}
    </div>`
  ).join("");

  ["questions", "suggestions", "previewQuestions"].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.innerHTML = html;
  });
}

function useQuestion(element) {
  const input = document.getElementById("messageInput");
  if (input) {
    input.value = element.innerText.replace(/^0[1-3]\s*/, "");
    page("assistant");
    input.focus();
  }
}

function suggest() {
  refresh();
}

function toggleBubble() {
  if (!window.cordova || !cordova.plugins || !cordova.plugins.overlay) {
    alert("Cette fonction nécessite la version Android de Chat-IA.");
    return;
  }

  cordova.plugins.overlay.show(
    () => {
      document.getElementById("status").textContent = "Bulle activée";
      document.getElementById("bubbleButton").textContent = "DÉSACTIVER LA BULLE";
    },
    error => alert("Erreur : " + error)
  );
}

function hideBubble() {
  if (window.cordova && cordova.plugins && cordova.plugins.overlay) {
    cordova.plugins.overlay.hide(
      () => {
        document.getElementById("status").textContent = "Bulle désactivée";
        document.getElementById("bubbleButton").textContent = "ACTIVER LA BULLE";
      },
      error => alert(error)
    );
  }
}

function togglePreview() {
  document.getElementById("preview").classList.toggle("hidden");
}

function changeTheme(theme) {
  document.body.dataset.theme = theme;
  localStorage.setItem("chatia-theme", theme);
}

function toggleSound(enabled) {
  localStorage.setItem("chatia-sound", enabled ? "on" : "off");
}

function sendMessage() {
  const input = document.getElementById("messageInput");
  const messages = document.getElementById("chatMessages");
  if (!input || !messages || !input.value.trim()) return;

  const message = document.createElement("div");
  message.className = "question";
  message.textContent = input.value.trim();
  messages.appendChild(message);
  input.value = "";
}

document.addEventListener("deviceready", () => {
  console.log("Chat-IA Android prêt");
});

document.addEventListener("DOMContentLoaded", () => {
  refresh();
  const saved = localStorage.getItem("chatia-theme");
  if (saved) changeTheme(saved);
});

function changeSound(value) {
  localStorage.setItem("chatia-sound-type", value);
}

function changeIcon(value) {
  localStorage.setItem("chatia-icon", value);
}

function toggleBubble() {
  const button = document.getElementById("bubbleButton");
  if (!window.cordova || !cordova.plugins?.overlay) {
    alert("Disponible dans la version Android.");
    return;
  }

  const enabled = button.dataset.enabled === "true";

  if (enabled) {
    cordova.plugins.overlay.hide(() => {
      button.dataset.enabled = "false";
      button.textContent = "ACTIVER LA BULLE";
      document.getElementById("status").textContent = "Bulle désactivée";
    }, error => alert(String(error)));
  } else {
    cordova.plugins.overlay.show(() => {
      button.dataset.enabled = "true";
      button.textContent = "DÉSACTIVER LA BULLE";
      document.getElementById("status").textContent = "Bulle activée";
    }, error => alert(String(error)));
  }
}

document.addEventListener("DOMContentLoaded", () => {
  page("home");

  const sound = document.getElementById("soundToggle");
  const theme = document.getElementById("themeSelect");
  const icon = document.getElementById("iconSelect");
  const soundSelect = document.getElementById("soundSelect");

  if (sound) sound.checked = localStorage.getItem("chatia-sound") === "on";
  if (theme) theme.value = localStorage.getItem("chatia-theme") || "dark";
  if (icon) icon.value = localStorage.getItem("chatia-icon") || "✦";
  if (soundSelect) soundSelect.value = localStorage.getItem("chatia-sound-type") || "default";
});
