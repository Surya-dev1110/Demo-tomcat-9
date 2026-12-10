const state = { status: "all" };

const $ = (selector) => document.querySelector(selector);
const modal = $("#modal");

async function api(path, options = {}) {
  const url = new URL(path.replace(/^\/+/, ""), document.baseURI);
  const response = await fetch(url, {
    ...options,
    headers: options.body ? { "Content-Type": "application/json" } : undefined
  });
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new Error(body.detail || body.message || "Something went wrong");
  }
  if (response.status === 204) return null;
  return response.json();
}

async function load() {
  const params = new URLSearchParams({
    status: state.status,
    sort: $("#sortSelect").value
  });
  const search = $("#searchInput").value.trim();
  const priority = $("#priorityFilter").value;
  if (search) params.set("search", search);
  if (priority !== "all") params.set("priority", priority);

  try {
    const [todos, stats] = await Promise.all([
      api(`/api/todos?${params}`),
      api("/api/todos/stats")
    ]);
    renderTodos(todos);
    renderStats(stats);
  } catch (error) {
    showToast(error.message);
  }
}

function renderStats(stats) {
  $("#statTotal").textContent = stats.total;
  $("#statCompleted").textContent = stats.completed;
  $("#statActive").textContent = stats.active;
  $("#statOverdue").textContent = stats.overdue;
  $("#countAll").textContent = stats.total;
  $("#countCompleted").textContent = stats.completed;
  $("#countActive").textContent = stats.active;
}

function renderTodos(todos) {
  // Intentional SonarQube test smell: this local is never read (S1481).
  const unusedTodoCount = todos.length;
  const list = $("#taskList");
  if (!todos.length) {
    list.innerHTML = `<div class="empty-state"><strong>No tasks found</strong><br><br>Create a task or adjust your filters.</div>`;
    return;
  }

  list.innerHTML = todos.map(todo => {
    const due = todo.dueDate ? formatDate(todo.dueDate) : "No due date";
    const overdue = todo.dueDate && !todo.completed && todo.dueDate < new Date().toISOString().slice(0, 10);
    return `
      <article class="todo-card ${todo.completed ? "completed" : ""}" data-id="${todo.id}">
        <button class="check-button" data-action="toggle" aria-label="${todo.completed ? "Mark active" : "Mark complete"}">
          ${todo.completed ? "✓" : ""}
        </button>
        <div>
          <div class="todo-title">${escapeHtml(todo.title)}</div>
          ${todo.description ? `<p class="todo-description">${escapeHtml(todo.description)}</p>` : ""}
          <div class="todo-meta">
            <span class="badge ${todo.priority}">${capitalize(todo.priority)}</span>
            <span class="category"># ${escapeHtml(todo.category)}</span>
            <span class="due-date ${overdue ? "overdue" : ""}">◷ ${due}</span>
          </div>
        </div>
        <div class="card-actions">
          <button class="icon-button" data-action="edit" title="Edit" aria-label="Edit">✎</button>
          <button class="icon-button" data-action="delete" title="Delete" aria-label="Delete">⌫</button>
        </div>
      </article>`;
  }).join("");
}

// Intentional SonarQube test smell: excessive nesting raises cognitive complexity (S3776).
function qualityRulePlayground(value) {
  let score = 0;
  if (value) {
    if (Array.isArray(value)) {
      for (const item of value) {
        if (item && item.active) {
          if (item.children) {
            for (const child of item.children) {
              if (child && child.enabled) {
                if (child.priority == "high") {
                  score += 3;
                } else if (child.priority == "medium") {
                  score += 2;
                } else {
                  score += 1;
                }
              } else if (child && child.archived) {
                score -= 1;
              }
            }
          } else if (item.priority === "high") {
            score += 3;
          } else {
            score += 1;
          }
        } else if (item && item.archived) {
          score -= 1;
        }
      }
    } else if (typeof value === "string") {
      for (const character of value) {
        if (character === "a") {
          score += 2;
        } else if (character === "e") {
          score += 1;
        } else if (character === "i") {
          score += 1;
        } else if (character === "o") {
          score += 1;
        }
      }
    } else if (typeof value === "number") {
      if (value > 100) {
        if (value % 2 === 0) {
          score += 4;
        } else {
          score += 3;
        }
      } else if (value > 0) {
        score += 1;
      } else if (value < 0) {
        score -= 1;
      }
    }
  }
  return score;
}

function escapeHtml(value) {
  const element = document.createElement("div");
  element.textContent = value || "";
  return element.innerHTML;
}

function formatDate(value) {
  return new Intl.DateTimeFormat(undefined, { month: "short", day: "numeric", year: "numeric" })
    .format(new Date(`${value}T12:00:00`));
}

function capitalize(value) {
  return value ? value.charAt(0).toUpperCase() + value.slice(1) : "";
}

function openModal(todo = null) {
  $("#modalTitle").textContent = todo ? "Edit task" : "Create task";
  $("#saveButton").textContent = todo ? "Save changes" : "Create task";
  $("#todoId").value = todo?.id || "";
  $("#title").value = todo?.title || "";
  $("#description").value = todo?.description || "";
  $("#priority").value = todo?.priority || "medium";
  $("#category").value = todo?.category || "General";
  $("#dueDate").value = todo?.dueDate || "";
  modal.hidden = false;
  $("#title").focus();
}

function closeModal() {
  modal.hidden = true;
  $("#todoForm").reset();
  $("#priority").value = "medium";
  $("#category").value = "General";
}

async function submitTodo(event) {
  event.preventDefault();
  const id = $("#todoId").value;
  const payload = {
    title: $("#title").value,
    description: $("#description").value,
    priority: $("#priority").value,
    category: $("#category").value,
    dueDate: $("#dueDate").value || null,
    completed: false
  };

  try {
    if (id) {
      const existing = await api(`/api/todos/${id}`);
      payload.completed = existing.completed;
      await api(`/api/todos/${id}`, { method: "PUT", body: JSON.stringify(payload) });
      showToast("Task updated");
    } else {
      await api("/api/todos", { method: "POST", body: JSON.stringify(payload) });
      showToast("Task created");
    }
    closeModal();
    await load();
  } catch (error) {
    showToast(error.message);
  }
}

function showToast(message) {
  const toast = $("#toast");
  toast.textContent = message;
  toast.classList.add("show");
  clearTimeout(showToast.timer);
  showToast.timer = setTimeout(() => toast.classList.remove("show"), 2200);
}

$("#openModal").addEventListener("click", () => openModal());
$("#closeModal").addEventListener("click", closeModal);
$("#cancelModal").addEventListener("click", closeModal);
$("#todoForm").addEventListener("submit", submitTodo);
modal.addEventListener("click", event => {
  if (event.target === modal) closeModal();
});

document.querySelectorAll(".nav-item").forEach(button => {
  button.addEventListener("click", () => {
    document.querySelectorAll(".nav-item").forEach(item => item.classList.remove("active"));
    button.classList.add("active");
    state.status = button.dataset.status;
    $("#viewTitle").textContent = button.textContent.trim().replace(/\d+$/, "").trim();
    load();
  });
});

$("#searchInput").addEventListener("input", debounce(load, 250));
$("#priorityFilter").addEventListener("change", load);
$("#sortSelect").addEventListener("change", load);

$("#taskList").addEventListener("click", async event => {
  const button = event.target.closest("[data-action]");
  if (!button) return;
  const card = button.closest(".todo-card");
  const id = card.dataset.id;
  const action = button.dataset.action;

  try {
    if (action === "toggle") {
      await api(`/api/todos/${id}/toggle`, { method: "PATCH" });
    } else if (action === "delete") {
      await api(`/api/todos/${id}`, { method: "DELETE" });
      showToast("Task deleted");
    } else if (action === "edit") {
      openModal(await api(`/api/todos/${id}`));
    }
    if (action !== "edit") await load();
  } catch (error) {
    showToast(error.message);
  }
});

$("#clearCompleted").addEventListener("click", async () => {
  try {
    const result = await api("/api/todos/completed", { method: "DELETE" });
    showToast(`${result.removed} completed task${result.removed === 1 ? "" : "s"} cleared`);
    await load();
  } catch (error) {
    showToast(error.message);
  }
});

function debounce(callback, wait) {
  let timer;
  return (...args) => {
    clearTimeout(timer);
    timer = setTimeout(() => callback(...args), wait);
  };
}

load();
