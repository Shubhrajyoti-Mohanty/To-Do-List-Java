const API_BASE = 'http://localhost:8080/api';

// Utility to encode form data
function encodeFormData(data) {
    return Object.keys(data)
        .map(key => encodeURIComponent(key) + '=' + encodeURIComponent(data[key]))
        .join('&');
}

// Authentication Check
function checkAuth(requireLogin = true) {
    const userId = localStorage.getItem('userId');
    if (requireLogin && !userId) {
        window.location.href = 'login.html';
    } else if (!requireLogin && userId) {
        window.location.href = 'dashboard.html';
    }
    return userId;
}

// Login & Register Form Handler
function handleAuthForm(e, action) {
    e.preventDefault();
    const errorDiv = document.getElementById('error-msg');
    const username = document.getElementById('username').value.trim();
    const password = document.getElementById('password').value.trim();

    if (!username || !password) {
        errorDiv.textContent = "Please fill in all fields.";
        errorDiv.classList.remove('hidden');
        return;
    }

    fetch(`${API_BASE}/auth`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: encodeFormData({ action, username, password })
    })
    .then(res => res.json().then(data => ({status: res.status, body: data})))
    .then(result => {
        if (result.status === 200 || result.status === 201) {
            if (action === 'login') {
                localStorage.setItem('userId', result.body.userId);
                window.location.href = 'dashboard.html';
            } else {
                window.location.href = 'login.html?registered=true';
            }
        } else {
            errorDiv.textContent = result.body.error || "Authentication failed.";
            errorDiv.classList.remove('hidden');
        }
    })
    .catch(err => {
        console.error(err);
        errorDiv.textContent = "Server error. Please make sure the Java backend is running.";
        errorDiv.classList.remove('hidden');
    });
}

function logout() {
    localStorage.removeItem('userId');
    window.location.href = 'login.html';
}

// Load Tasks for Dashboard
function loadTasks() {
    const userId = checkAuth();
    const tasksGrid = document.getElementById('tasks-grid');
    if (!tasksGrid) return; // Not on dashboard

    tasksGrid.innerHTML = '<p>Loading tasks...</p>';

    fetch(`${API_BASE}/tasks?userId=${userId}`)
    .then(res => res.json())
    .then(tasks => {
        if (tasks.length === 0) {
            tasksGrid.innerHTML = '<p style="grid-column: 1/-1; text-align:center; color: var(--gray);">No tasks found. Create one!</p>';
            return;
        }

        tasksGrid.innerHTML = '';
        tasks.forEach(task => {
            const card = document.createElement('div');
            card.className = `task-card ${task.status}`;
            
            const isCompleted = task.status === 'completed';
            
            card.innerHTML = `
                <div class="task-title">${escapeHTML(task.title)}</div>
                <div class="task-desc">${escapeHTML(task.description)}</div>
                <div class="task-meta">
                    <span class="task-date">📅 ${task.deadline || 'No deadline'}</span>
                    <span class="task-status status-${task.status}">${task.status}</span>
                </div>
                <div class="task-actions">
                    ${!isCompleted ? `<button class="btn" onclick="updateTaskStatus(${task.id}, 'completed')">✓ Complete</button>` : `<button class="btn btn-secondary" onclick="updateTaskStatus(${task.id}, 'pending')">⟲ Undo</button>`}
                    <button class="btn btn-secondary" onclick="editTask(${task.id})">✎ Edit</button>
                    <button class="btn btn-danger" onclick="deleteTask(${task.id})">✗ Delete</button>
                </div>
            `;
            tasksGrid.appendChild(card);
        });
    })
    .catch(err => {
        console.error(err);
        tasksGrid.innerHTML = '<p style="color:red">Failed to load tasks. Backend might be down.</p>';
    });
}

// Add or Edit Task Handler
function handleTaskForm(e) {
    e.preventDefault();
    const userId = checkAuth();
    const errorDiv = document.getElementById('error-msg');
    
    const id = document.getElementById('task-id').value;
    const title = document.getElementById('title').value.trim();
    const description = document.getElementById('description').value.trim();
    const deadline = document.getElementById('deadline').value;
    const status = document.getElementById('status').value;

    if (!title) {
        errorDiv.textContent = "Title is required.";
        errorDiv.classList.remove('hidden');
        return;
    }

    const method = id ? 'PUT' : 'POST';
    const payload = { userId, title, description, deadline, status };
    if (id) payload.id = id;

    fetch(`${API_BASE}/tasks`, {
        method: method,
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: encodeFormData(payload)
    })
    .then(res => {
        if (res.ok) {
            window.location.href = 'dashboard.html';
        } else {
            return res.json().then(data => { throw new Error(data.error); });
        }
    })
    .catch(err => {
        errorDiv.textContent = err.message || "Failed to save task.";
        errorDiv.classList.remove('hidden');
    });
}

function updateTaskStatus(taskId, status) {
    const userId = checkAuth();
    fetch(`${API_BASE}/tasks`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: encodeFormData({ userId, id: taskId, statusUpdateOnly: 'true', status })
    })
    .then(res => {
        if (res.ok) loadTasks();
        else alert('Failed to update status');
    });
}

function deleteTask(taskId) {
    if (!confirm('Are you sure you want to delete this task?')) return;
    
    const userId = checkAuth();
    fetch(`${API_BASE}/tasks`, {
        method: 'DELETE',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: encodeFormData({ userId, id: taskId })
    })
    .then(res => {
        if (res.ok) loadTasks();
        else alert('Failed to delete task');
    });
}

function editTask(taskId) {
    // Basic approach: redirect to add-task with URL param, or store in localStorage
    window.location.href = `add-task.html?edit=${taskId}`;
}

// Prefill form if editing
function prefillTaskForm() {
    const urlParams = new URLSearchParams(window.location.search);
    const editId = urlParams.get('edit');
    if (!editId) return;

    const userId = checkAuth();
    document.getElementById('form-title').textContent = "Edit Task";
    document.getElementById('task-id').value = editId;

    fetch(`${API_BASE}/tasks?userId=${userId}`)
    .then(res => res.json())
    .then(tasks => {
        const task = tasks.find(t => t.id == editId);
        if (task) {
            document.getElementById('title').value = task.title;
            document.getElementById('description').value = task.description;
            document.getElementById('deadline').value = task.deadline || '';
            document.getElementById('status').value = task.status;
        }
    });
}

function escapeHTML(str) {
    if (!str) return '';
    const div = document.createElement('div');
    div.textContent = str;
    return div.innerHTML;
}
