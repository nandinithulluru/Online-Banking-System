async function postJson(url, body) {
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  });
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

async function putJson(url, body) {
  const res = await fetch(url, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  });
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

function getStoredUser() {
  return JSON.parse(localStorage.getItem('user') || '{}');
}

function renderUserSummary(user) {
  const welcomeText = document.getElementById('welcomeText');
  const balance = document.getElementById('balance');
  const accountNumber = document.getElementById('accountNumber');
  const customerName = document.getElementById('customerName');
  const contactInfo = document.getElementById('contactInfo');
  const accountBalance = document.getElementById('accountBalance');
  const accountNumberDisplay = document.getElementById('accountNumberDisplay');
  const accountName = document.getElementById('accountName');
  const accountContact = document.getElementById('accountContact');

  if (welcomeText) welcomeText.textContent = `Welcome ${user.fullName || 'User'}`;
  if (balance) balance.textContent = `Rs.${user.balance || 0}`;
  if (accountNumber) accountNumber.textContent = user.accountNumber || '-';
  if (customerName) customerName.textContent = user.fullName || '-';
  if (contactInfo) contactInfo.textContent = `${user.email || '-'} / ${user.phone || '-'}`;
  if (accountBalance) accountBalance.textContent = `Rs.${user.balance || 0}`;
  if (accountNumberDisplay) accountNumberDisplay.textContent = user.accountNumber || '-';
  if (accountName) accountName.textContent = user.fullName || '-';
  if (accountContact) accountContact.textContent = `${user.email || '-'} / ${user.phone || '-'}`;
}

function setupThemeToggle() {
  if (document.querySelector('.theme-toggle')) return;
  const button = document.createElement('button');
  button.className = 'theme-toggle btn secondary';
  const darkMode = localStorage.getItem('theme') === 'dark';
  document.body.classList.toggle('dark', darkMode);
  button.textContent = darkMode ? '☀️ Light' : '🌙 Dark';
  button.addEventListener('click', () => {
    const next = document.body.classList.toggle('dark');
    localStorage.setItem('theme', next ? 'dark' : 'light');
    button.textContent = next ? '☀️ Light' : '🌙 Dark';
  });
  document.body.prepend(button);
}

function showToast(message) {
  const toast = document.createElement('div');
  toast.className = 'toast';
  toast.textContent = message;
  document.body.appendChild(toast);
  setTimeout(() => toast.remove(), 2200);
}

document.addEventListener('DOMContentLoaded', () => {
  setupThemeToggle();

  const registerForm = document.getElementById('registerForm');
  if (registerForm) {
    registerForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const payload = {
        fullName: document.getElementById('fullName').value,
        email: document.getElementById('email').value,
        phone: document.getElementById('phone').value,
        address: document.getElementById('address').value,
        dateOfBirth: document.getElementById('dateOfBirth').value,
        gender: document.getElementById('gender').value,
        aadhaarNumber: document.getElementById('aadhaarNumber').value,
        panNumber: document.getElementById('panNumber').value,
        username: document.getElementById('username').value,
        password: document.getElementById('password').value,
        confirmPassword: document.getElementById('confirmPassword').value
      };
      await postJson('/api/auth/register', payload);
      showToast('Registration successful');
      window.location.href = '/login.html';
    });
  }

  const loginForm = document.getElementById('loginForm');
  if (loginForm) {
    loginForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const payload = {
        username: document.getElementById('username').value,
        password: document.getElementById('password').value
      };
      const result = await postJson('/api/auth/login', payload);
      if (result?.requiresOtp) {
        const otp = prompt(`Enter the security code. Demo OTP: ${result.otp}`);
        if (!otp) {
          showToast('OTP cancelled');
          return;
        }
        const verified = await postJson('/api/auth/login', { ...payload, otp });
        if (verified?.user) {
          localStorage.setItem('user', JSON.stringify(verified.user));
          window.location.href = '/dashboard.html';
          return;
        }
        showToast('OTP verification failed');
        return;
      }
      if (result?.user) {
        localStorage.setItem('user', JSON.stringify(result.user));
        window.location.href = '/dashboard.html';
      } else {
        showToast('Login failed');
      }
    });
  }

  const transferForm = document.getElementById('transferForm');
  if (transferForm) {
    transferForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const payload = {
        senderAccountNumber: document.getElementById('senderAccountNumber').value,
        receiverAccountNumber: document.getElementById('receiverAccountNumber').value,
        amount: Number(document.getElementById('amount').value),
        description: document.getElementById('description').value
      };
      await postJson('/api/transactions/transfer', payload);
      showToast('Transfer successful');
      window.location.reload();
    });
  }

  const depositForm = document.getElementById('depositForm');
  if (depositForm) {
    depositForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const user = getStoredUser();
      const payload = {
        accountNumber: user.accountNumber,
        amount: Number(document.getElementById('depositAmount').value),
        description: document.getElementById('depositDescription').value
      };
      await postJson('/api/transactions/deposit', payload);
      showToast('Deposit successful');
      window.location.reload();
    });
  }

  const withdrawForm = document.getElementById('withdrawForm');
  if (withdrawForm) {
    withdrawForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const user = getStoredUser();
      const payload = {
        accountNumber: user.accountNumber,
        amount: Number(document.getElementById('withdrawAmount').value),
        description: document.getElementById('withdrawDescription').value
      };
      await postJson('/api/transactions/withdraw', payload);
      showToast('Withdrawal successful');
      window.location.reload();
    });
  }

  const loanForm = document.getElementById('loanForm');
  if (loanForm) {
    loanForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const payload = {
        loanType: document.getElementById('loanType').value,
        amount: Number(document.getElementById('loanAmount').value),
        duration: Number(document.getElementById('loanDuration').value),
        reason: document.getElementById('loanReason').value
      };
      await postJson(`/api/loans?accountNumber=${document.getElementById('loanAccountNumber').value}`, payload);
      showToast('Loan request submitted');
      loanForm.reset();
    });
  }

  const profileForm = document.getElementById('profileForm');
  if (profileForm) {
    profileForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const user = getStoredUser();
      const payload = {};
      if (document.getElementById('profileAddress').value) payload.address = document.getElementById('profileAddress').value;
      if (document.getElementById('profilePhone').value) payload.phone = document.getElementById('profilePhone').value;
      if (document.getElementById('profilePassword').value) payload.password = document.getElementById('profilePassword').value;
      if (document.getElementById('profileEmail').value) payload.email = document.getElementById('profileEmail').value;
      await putJson(`/api/users/${user.userId}`, payload);
      showToast('Profile updated');
      window.location.reload();
    });
  }

  const user = getStoredUser();
  if (window.location.pathname === '/dashboard.html') {
    renderUserSummary(user);
    loadTransactions();
  }

  if (window.location.pathname === '/account.html') {
    renderUserSummary(user);
    loadTransactions();
  }

  if (window.location.pathname === '/loan.html') {
    loadLoanStatus();
  }

  if (window.location.pathname === '/admin.html') {
    loadAdminStats();
  }
});

async function loadTransactions() {
  const accountNumber = document.getElementById('accountNumberInput')?.value || getStoredUser().accountNumber;
  if (!accountNumber) return;
  const res = await fetch(`/api/transactions/${accountNumber}`);
  const data = await res.json();
  const list = document.getElementById('transactionsHistory') || document.getElementById('transactionsList') || document.getElementById('accountTransactions');
  if (list) {
    list.innerHTML = '';
    if (!data.length) {
      list.innerHTML = '<li>No transactions yet</li>';
      return;
    }
    data.forEach(tx => {
      const item = document.createElement('li');
      item.textContent = `${tx.type} - Rs.${tx.amount} - ${tx.description} (${tx.status})`;
      list.appendChild(item);
    });
  }
}

async function loadAdminStats() {
  const res = await fetch('/api/admin/stats');
  const data = await res.json();
  document.getElementById('adminStats').innerHTML = `<div class="card-grid"><div class="card accent"><h3>Total Users</h3><p class="metric">${data.totalUsers}</p></div><div class="card accent"><h3>Accounts</h3><p class="metric">${data.totalAccounts}</p></div><div class="card accent"><h3>Loans</h3><p class="metric">${data.totalLoans}</p></div><div class="card accent"><h3>Deposits</h3><p class="metric">Rs.${data.totalDeposits}</p></div></div>`;
  const chart = document.getElementById('statsChart');
  const bars = [data.totalUsers, data.totalAccounts, data.totalLoans, Math.round(data.totalDeposits / 1000) || 1];
  const max = Math.max(...bars, 1);
  chart.innerHTML = `<div class="chart-bars">${bars.map((value, index) => `<div class="chart-bar" style="--bar-height:${Math.max(18, (value / max) * 100)}%;"></div>`).join('')}</div>`;
  loadAdminUsers();
  loadAdminLoans();
}

async function loadAdminUsers() {
  const res = await fetch('/api/users');
  const users = await res.json();
  const list = document.getElementById('userList');
  if (!list) return;
  list.innerHTML = '';
  users.forEach(user => {
    const item = document.createElement('li');
    item.innerHTML = `<strong>${user.fullName}</strong> • ${user.accountNumber} • ${user.role}`;
    list.appendChild(item);
  });
}

async function loadAdminLoans() {
  const res = await fetch('/api/loans');
  const loans = await res.json();
  const list = document.getElementById('loanList');
  if (!list) return;
  list.innerHTML = '';
  loans.forEach(loan => {
    const item = document.createElement('li');
    item.innerHTML = `<strong>${loan.loanType}</strong> • Rs.${loan.amount} • <span>${loan.status}</span><br/><button class="btn secondary" onclick="approveLoan('${loan.loanId}')">Approve</button> <button class="btn secondary" onclick="rejectLoan('${loan.loanId}')">Reject</button>`;
    list.appendChild(item);
  });
}

async function loadLoanStatus() {
  const res = await fetch('/api/loans');
  const loans = await res.json();
  const list = document.getElementById('loanStatusList');
  if (!list) return;
  list.innerHTML = '';
  loans.forEach(loan => {
    const item = document.createElement('li');
    item.textContent = `${loan.loanType} • Rs.${loan.amount} • ${loan.status}`;
    list.appendChild(item);
  });
}

async function approveLoan(loanId) {
  await fetch(`/api/loans/${loanId}/approve`, { method: 'PATCH' });
  showToast('Loan approved');
  loadAdminStats();
}

async function rejectLoan(loanId) {
  await fetch(`/api/loans/${loanId}/reject`, { method: 'PATCH' });
  showToast('Loan rejected');
  loadAdminStats();
}
