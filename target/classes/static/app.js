const suiteList = document.getElementById('suiteList');
const runButton = document.getElementById('runButton');
const output = document.getElementById('output');
const outputMeta = document.getElementById('outputMeta');
const statusChip = document.getElementById('statusChip');
const selectedSuite = document.getElementById('selectedSuite');
const duration = document.getElementById('duration');
const tabButtons = document.querySelectorAll('.tab-button');
const tabContents = document.querySelectorAll('.tab-content');
const reportsContainer = document.getElementById('reportsContainer');
const reportModal = document.getElementById('reportModal');
const reportModalTitle = document.getElementById('reportModalTitle');
const reportModalMeta = document.getElementById('reportModalMeta');
const reportModalContent = document.getElementById('reportModalContent');

let currentSuiteId = 'all';
let suites = [];
let runStartTime = null;
let timerInterval = null;
let eventSource = null;
let loadedReports = [];

function setStatus(text, className) {
  statusChip.textContent = text;
  statusChip.className = 'status-chip' + (className ? ` status-${className}` : '');
}

function setOutput(text) {
  output.textContent = text;
  output.scrollTop = output.scrollHeight;
}

function appendOutput(text) {
  output.textContent += text;
  output.scrollTop = output.scrollHeight;
}

function startTimer() {
  runStartTime = Date.now();
  timerInterval = setInterval(() => {
    const elapsed = Math.floor((Date.now() - runStartTime) / 1000);
    const mins = Math.floor(elapsed / 60);
    const secs = elapsed % 60;
    duration.textContent = `${mins}m ${secs}s`;
  }, 1000);
}

function stopTimer() {
  clearInterval(timerInterval);
}

function renderSuites(items) {
  suiteList.innerHTML = '';
  items.forEach((suite) => {
    const button = document.createElement('button');
    button.className = `suite-button${suite.id === currentSuiteId ? ' selected' : ''}`;
    button.type = 'button';
    button.innerHTML = `<strong>${suite.label}</strong><span>${suite.description}</span>`;
    button.addEventListener('click', () => {
      currentSuiteId = suite.id;
      selectedSuite.textContent = suite.label;
      renderSuites(items);
    });
    suiteList.appendChild(button);
  });
}

function switchTab(tabName) {
  tabButtons.forEach(btn => btn.classList.remove('active'));
  tabContents.forEach(content => content.classList.remove('active'));
  
  document.querySelector(`[data-tab="${tabName}"]`).classList.add('active');
  document.getElementById(`${tabName}-tab`).classList.add('active');
  
  if (tabName === 'reports') {
    loadReports();
  }
}

function renderReports(reports) {
  loadedReports = reports;

  if (reports.length === 0) {
    reportsContainer.innerHTML = '<p class="empty-state">No test reports available yet.</p>';
    return;
  }

  reportsContainer.innerHTML = reports.map((report, idx) => {
    const parsedReport = parseReport(report.content);
    let summary = '';
    try {
      if (parsedReport.tests) {
        const total = parsedReport.tests.length;
        const passed = parsedReport.tests.filter((test) => test.status === 'passed').length;
        summary = `${passed}/${total} tests passed`;
      } else if (parsedReport.status) {
        summary = parsedReport.status;
      }
    } catch (e) {}
    
    return `
      <div class="report-item" data-report-index="${idx}" role="button" tabindex="0" aria-label="Open ${report.fileName}">
        <div class="report-item-header">
          <span class="report-item-title">Report #${reports.length - idx}</span>
          <span class="report-item-time">${formatTime(report, parsedReport)}</span>
        </div>
        <div class="report-item-content">
          📄 ${report.fileName}<br>
          ${summary ? `✓ ${summary}` : 'View detailed results'}
        </div>
      </div>
    `;
  }).join('');

  reportsContainer.querySelectorAll('.report-item').forEach((item) => {
    const openReport = () => {
      const reportIndex = Number(item.dataset.reportIndex);
      openReportModal(loadedReports[reportIndex]);
    };

    item.addEventListener('click', openReport);
    item.addEventListener('keydown', (event) => {
      if (event.key === 'Enter' || event.key === ' ') {
        event.preventDefault();
        openReport();
      }
    });
  });
}

function openReportModal(report) {
  if (!report) {
    return;
  }

  reportModalTitle.textContent = report.fileName;
  const parsed = parseReport(report.content);
  reportModalMeta.textContent = buildReportMeta(report, parsed);
  reportModalContent.innerHTML = buildReportDetails(parsed);

  reportModal.classList.add('open');
  reportModal.setAttribute('aria-hidden', 'false');
  document.body.classList.add('modal-open');
}

function parseReport(content) {
  try {
    return JSON.parse(content);
  } catch (error) {
    return null;
  }
}

function buildReportMeta(report, parsed) {
  const status = parsed?.status || 'unknown status';
  const testName = parsed?.fullName || parsed?.name || report.fileName;
  const stage = parsed?.stage ? ` • ${parsed.stage}` : '';
  return `${testName} • ${status}${stage}`;
}

function formatTime(report, parsed) {
  if (!parsed?.start) {
    return '—';
  }

  return new Date(parsed.start).toLocaleTimeString();
}

function buildReportDetails(parsed) {
  if (!parsed) {
    return '<div class="report-detail-empty">Unable to parse the test report JSON.</div>';
  }

  const labels = Array.isArray(parsed.labels) ? parsed.labels : [];
  const status = parsed.status || 'unknown';
  const message = parsed.statusDetails?.message || 'No failure message provided.';
  const trace = parsed.statusDetails?.trace || 'No stack trace available.';
  const steps = Array.isArray(parsed.steps) ? parsed.steps : [];

  return `
    <div class="report-detail-grid">
      <div class="report-detail-card">
        <span class="report-detail-label">Status</span>
        <strong>${escapeHtml(status)}</strong>
      </div>
      <div class="report-detail-card">
        <span class="report-detail-label">Test</span>
        <strong>${escapeHtml(parsed.fullName || parsed.name || 'Unknown test')}</strong>
      </div>
      <div class="report-detail-card">
        <span class="report-detail-label">Stage</span>
        <strong>${escapeHtml(parsed.stage || 'unknown')}</strong>
      </div>
      <div class="report-detail-card">
        <span class="report-detail-label">Duration</span>
        <strong>${formatDuration(parsed.start, parsed.stop)}</strong>
      </div>
    </div>
    <section class="report-detail-section">
      <h3>Failure Message</h3>
      <p>${escapeHtml(message)}</p>
    </section>
    <section class="report-detail-section">
      <h3>Stack Trace</h3>
      <pre>${escapeHtml(trace)}</pre>
    </section>
    <section class="report-detail-section">
      <h3>Labels</h3>
      <div class="report-label-list">
        ${labels.map((label) => `<span class="report-label-pill">${escapeHtml(label.name)}: ${escapeHtml(label.value)}</span>`).join('') || '<span class="report-detail-empty">No labels found.</span>'}
      </div>
    </section>
    <section class="report-detail-section">
      <h3>Steps</h3>
      ${steps.length > 0 ? `<pre>${escapeHtml(JSON.stringify(steps, null, 2))}</pre>` : '<p>No steps were recorded.</p>'}
    </section>
  `;
}

function formatDuration(start, stop) {
  if (typeof start !== 'number' || typeof stop !== 'number') {
    return '—';
  }

  return `${Math.max(0, stop - start)} ms`;
}

function escapeHtml(value) {
  return String(value)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

function closeReportModal() {
  reportModal.classList.remove('open');
  reportModal.setAttribute('aria-hidden', 'true');
  document.body.classList.remove('modal-open');
}

async function loadReports() {
  try {
    const response = await fetch('/api/tests/reports');
    const reports = await response.json();
    renderReports(reports);
  } catch (error) {
    reportsContainer.innerHTML = `<p class="empty-state">Error loading reports: ${error.message}</p>`;
  }
}

async function runTestsWithStreaming() {
  const suite = suites.find((item) => item.id === currentSuiteId) || suites[0];
  runButton.disabled = true;
  setStatus('Running', 'running');
  outputMeta.textContent = `Running ${suite.label}... 🚀`;
  setOutput('');
  duration.textContent = '0m 0s';
  switchTab('logs');
  
  startTimer();
  
  if (eventSource) {
    eventSource.close();
  }
  
  eventSource = new EventSource(`/api/tests/run-stream?suiteId=${currentSuiteId}`);
  
  eventSource.onmessage = (event) => {
    appendOutput(event.data);
  };
  
  eventSource.onerror = () => {
    stopTimer();
    eventSource.close();
    setStatus('Completed', 'success');
    outputMeta.textContent = `${suite.label} completed. Check Reports tab for details.`;
    runButton.disabled = false;
    loadReports();
  };
}

async function loadSuites() {
  try {
    const response = await fetch('/api/tests/suites');
    suites = await response.json();
    renderSuites(suites);
    const initial = suites.find((suite) => suite.id === currentSuiteId) || suites[0];
    selectedSuite.textContent = initial ? initial.label : 'All Tests';
  } catch (error) {
    setStatus('Error loading suites', 'error');
    console.error('Error:', error);
  }
}

tabButtons.forEach(btn => {
  btn.addEventListener('click', () => {
    switchTab(btn.dataset.tab);
  });
});

runButton.addEventListener('click', runTestsWithStreaming);

reportModal.querySelectorAll('[data-close-report-modal]').forEach((button) => {
  button.addEventListener('click', closeReportModal);
});

document.addEventListener('keydown', (event) => {
  if (event.key === 'Escape' && reportModal.classList.contains('open')) {
    closeReportModal();
  }
});

loadSuites().catch((error) => {
  setStatus('Error', 'error');
  setOutput(error.message);
});
