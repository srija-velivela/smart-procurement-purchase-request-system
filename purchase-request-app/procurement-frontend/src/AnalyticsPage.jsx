
import { useCallback, useEffect, useState } from 'react'
import './AnalyticsPage.css'

const REPORT_TYPES = [
  { value: 'PURCHASE_REQUESTS', label: 'Purchase Requests' },
  { value: 'PURCHASE_ORDERS', label: 'Purchase Orders' },
  { value: 'SUPPLIERS', label: 'Suppliers' },
  { value: 'DEPARTMENT_SPENDING', label: 'Department-wise Spending' },
  { value: 'MONTHLY_SPENDING', label: 'Monthly Procurement Spending' }
]

const emptyFilters = {
  fromDate: '',
  toDate: '',
  department: '',
  status: '',
  category: ''
}

const chartColors = ['#197660', '#70ad98', '#e5ad58', '#7b91c9', '#bd7d91', '#8b9a91']

function formatCurrency(value) {
  return `₹${Number(value || 0).toLocaleString('en-IN', {
    minimumFractionDigits: 0,
    maximumFractionDigits: 2
  })}`
}

function formatNumber(value) {
  return Number(value || 0).toLocaleString('en-IN')
}

function ChartCard({ title, description, children, className = '' }) {
  return (
    <section className={`analytics-chart-card ${className}`}>
      <div className="analytics-chart-heading">
        <h3>{title}</h3>
        <p>{description}</p>
      </div>
      {children}
    </section>
  )
}

function MonthlySpendingLineChart({ data = [] }) {
  const entries = data
    .map(item => ({
      label: String(item.label || ''),
      value: Number(item.value || 0)
    }))
    .filter(item => item.label && Number.isFinite(item.value))
    .sort((a, b) => a.label.localeCompare(b.label))

  if (!entries.length) {
    return (
      <div className="analytics-chart-empty">
        No spending data available.
      </div>
    )
  }

  const width = 760
  const height = 300
  const left = 90
  const right = 35
  const top = 35
  const bottom = 65

  const chartWidth = width - left - right
  const chartHeight = height - top - bottom

  const maximum = Math.max(1, ...entries.map(item => item.value))
  const axisMaximum = maximum * 1.2

  const points = entries.map((item, index) => {
    const x = entries.length === 1
      ? left + chartWidth / 2
      : left + (index / (entries.length - 1)) * chartWidth

    const y = top + chartHeight -
      (item.value / axisMaximum) * chartHeight

    return { ...item, x, y }
  })

  const linePoints = points
    .map(point => `${point.x},${point.y}`)
    .join(' ')

  const monthLabel = label => {
    const match = label.match(/^(\d{4})-(\d{1,2})$/)

    if (!match) return label

    return new Date(
      Number(match[1]),
      Number(match[2]) - 1,
      1
    ).toLocaleDateString('en-IN', {
      month: 'short',
      year: 'numeric'
    })
  }

  const axisLabels = [0, 1, 2, 3]

  return (
    <div className="analytics-monthly-chart">
      <svg
        viewBox={`0 0 ${width} ${height}`}
        role="img"
        aria-label="Monthly procurement spending in Indian rupees"
      >
        {axisLabels.map(index => {
          const value = axisMaximum * (1 - index / 3)
          const y = top + (chartHeight / 3) * index

          return (
            <g key={index}>
              <line
                x1={left}
                y1={y}
                x2={width - right}
                y2={y}
                className="analytics-monthly-grid-line"
              />
              <text
                x={left - 12}
                y={y + 4}
                textAnchor="end"
                className="analytics-monthly-axis-label"
              >
                ₹{Math.round(value).toLocaleString('en-IN')}
              </text>
            </g>
          )
        })}

        {points.length > 1 && (
          <polyline
            points={linePoints}
            className="analytics-monthly-line"
          />
        )}

        {points.map((point, index) => (
          <g key={`${point.label}-${index}`}>
            <circle
              cx={point.x}
              cy={point.y}
              r="6"
              className="analytics-monthly-point"
            >
              <title>
                {monthLabel(point.label)}: {formatCurrency(point.value)}
              </title>
            </circle>

            <text
              x={point.x}
              y={point.y - 15}
              textAnchor="middle"
              className="analytics-monthly-value"
            >
              {formatCurrency(point.value)}
            </text>

            <text
              x={point.x}
              y={height - 25}
              textAnchor="middle"
              className="analytics-monthly-axis-label"
            >
              {monthLabel(point.label)}
            </text>
          </g>
        ))}
      </svg>
    </div>
  )
}

function EmptyChart() {
  return <div className="analytics-chart-empty">No data available yet.</div>
}

function DonutChart({ data = [], currency = false, statusChart = false }) {
  const entries = data.filter(item => Number(item.value) > 0)
  const total = entries.reduce((sum, item) => sum + Number(item.value), 0)

  if (!entries.length || total <= 0) return <EmptyChart />

  const radius = 62
  const circumference = 2 * Math.PI * radius
  let offset = 0

  return (
    <div className="analytics-donut-layout">
      <div className="analytics-donut-visual">
        <svg viewBox="0 0 160 160" role="img" aria-label="Data distribution donut chart">
          <circle
            cx="80"
            cy="80"
            r={radius}
            fill="none"
            stroke="#edf2ef"
            strokeWidth="18"
          />
          {entries.map((item, index) => {
            const portion = (Number(item.value) / total) * circumference
            const currentOffset = offset
            offset += portion

            return (
              <circle
                key={`${item.label}-${index}`}
                cx="80"
                cy="80"
                r={radius}
                fill="none"
                stroke={
                    statusChart
                        ? ({
                            APPROVED: '#218653',
                            PENDING: '#E7AD3F',
                            REJECTED: '#D95C5C'
                        }[String(item.label).toUpperCase()] || '#8B9A91')
                        : chartColors[index % chartColors.length]
                    }
                strokeWidth="18"
                strokeDasharray={`${portion} ${circumference - portion}`}
                strokeDashoffset={-currentOffset}
                transform="rotate(-90 80 80)"
              >
                <title>
                  {item.label}: {currency ? formatCurrency(item.value) : formatNumber(item.value)}
                </title>
              </circle>
            )
          })}
          <text x="80" y="76" textAnchor="middle" className="analytics-donut-total">
            {formatNumber(total)}
          </text>
          <text x="80" y="94" textAnchor="middle" className="analytics-donut-caption">
            {currency ? 'Total value' : 'Total'}
          </text>
        </svg>
      </div>

      <div className="analytics-donut-legend">
        {entries.map((item, index) => {
          const percentage = (Number(item.value) / total) * 100

          return (
            <div className="analytics-legend-row" key={`${item.label}-${index}`}>
              <span
                className="analytics-legend-dot"
                style={{
                    background: statusChart
                        ? ({
                            APPROVED: '#218653',
                            PENDING: '#E7AD3F',
                            REJECTED: '#D95C5C'
                        }[String(item.label).toUpperCase()] || '#8B9A91')
                        : chartColors[index % chartColors.length]
                    }}
              />
              <span className="analytics-legend-label" title={item.label}>
                {item.label}
              </span>
              <strong>{percentage.toFixed(1)}%</strong>
            </div>
          )
        })}
      </div>
    </div>
  )
}

function VerticalBarChart({ data = [], currency = false }) {
  if (!data.length) return <EmptyChart />

  const maximum = Math.max(1, ...data.map(item => Number(item.value || 0)))

  return (
    <div className="analytics-column-chart">
      {data.map((item, index) => {
        const value = Number(item.value || 0)
        const height = value > 0 ? Math.max(3, (value / maximum) * 100) : 0

        return (
          <div className="analytics-column-item" key={`${item.label}-${index}`}>
            <div className="analytics-column-value">
              {currency ? formatCurrency(value) : formatNumber(value)}
            </div>
            <div className="analytics-column-track">
              <div
                className="analytics-column-fill"
                style={{
                  height: `${height}%`,
                  background: chartColors[index % chartColors.length]
                }}
                title={`${item.label}: ${value}`}
              />
            </div>
            <div className="analytics-column-label" title={item.label}>
              {item.label}
            </div>
          </div>
        )
      })}
    </div>
  )
}

function LineChart({ data = [] }) {
  if (!data.length) return <EmptyChart />

  const values = data.map(item => Number(item.value || 0))
  const maximum = Math.max(1, ...values)
  const width = 520
  const height = 190
  const left = 42
  const right = 12
  const top = 16
  const bottom = 38
  const chartWidth = width - left - right
  const chartHeight = height - top - bottom

  const points = values.map((value, index) => {
    const x = data.length === 1
      ? left + chartWidth / 2
      : left + (index / (data.length - 1)) * chartWidth
    const y = top + chartHeight - (value / maximum) * chartHeight
    return { x, y, value }
  })

  const pointString = points.map(point => `${point.x},${point.y}`).join(' ')
  const areaString = `${left},${top + chartHeight} ${pointString} ${left + chartWidth},${top + chartHeight}`

  return (
    <div className="analytics-line-chart">
      <svg viewBox={`0 0 ${width} ${height}`} role="img" aria-label="Monthly procurement spending trend">
        {[0, 1, 2, 3].map(index => {
          const y = top + (chartHeight / 3) * index
          return (
            <g key={index}>
              <line x1={left} y1={y} x2={width - right} y2={y} className="analytics-grid-line" />
              <text x="2" y={y + 4} className="analytics-axis-label">
                {formatCurrency(maximum * (1 - index / 3))}
              </text>
            </g>
          )
        })}

        <polygon points={areaString} className="analytics-line-area" />
        <polyline points={pointString} className="analytics-line-path" />

        {points.map((point, index) => (
          <g key={`${data[index].label}-${index}`}>
            <circle cx={point.x} cy={point.y} r="4" className="analytics-line-point">
              <title>{data[index].label}: {formatCurrency(point.value)}</title>
            </circle>
            <text
              x={point.x}
              y={height - 12}
              textAnchor="middle"
              className="analytics-axis-label"
            >
              {data[index].label}
            </text>
          </g>
        ))}
      </svg>
    </div>
  )
}

function HorizontalBarChart({ data = [], currency = false }) {
  if (!data.length) return <EmptyChart />

  const maximum = Math.max(1, ...data.map(item => Number(item.value || 0)))

  return (
    <div className="analytics-horizontal-bars">
      {data.map((item, index) => {
        const value = Number(item.value || 0)
        const width = value > 0 ? Math.max(2, (value / maximum) * 100) : 0

        return (
          <div className="analytics-horizontal-row" key={`${item.label}-${index}`}>
            <span className="analytics-horizontal-label" title={item.label}>
              {item.label}
            </span>
            <div className="analytics-horizontal-track">
              <div
                className="analytics-horizontal-fill"
                style={{
                  width: `${width}%`,
                  background: chartColors[index % chartColors.length]
                }}
              />
            </div>
            <strong className="analytics-horizontal-value">
              {currency ? formatCurrency(value) : formatNumber(value)}
            </strong>
          </div>
        )
      })}
    </div>
  )
}

function AnalyticsPage({ authHeader }) {
  const [dashboard, setDashboard] = useState(null)
  const [dashboardLoading, setDashboardLoading] = useState(true)
  const [dashboardError, setDashboardError] = useState('')

  const [reportType, setReportType] = useState('PURCHASE_REQUESTS')
  const [filters, setFilters] = useState(emptyFilters)
  const [report, setReport] = useState(null)
  const [reportLoading, setReportLoading] = useState(false)
  const [reportError, setReportError] = useState('')
  const [exporting, setExporting] = useState('')

  const getErrorMessage = async response => {
    const responseText = await response.text()

    if (!responseText) return `Request failed (${response.status})`

    try {
      const data = JSON.parse(responseText)
      return data.message || data.error || responseText
    } catch {
      return responseText
    }
  }

  const buildReportQuery = useCallback(() => {
    const params = new URLSearchParams()
    params.set('reportType', reportType)

    Object.entries(filters).forEach(([key, value]) => {
      if (value.trim()) params.set(key, value.trim())
    })

    return params
  }, [reportType, filters])

  const loadDashboard = useCallback(async () => {
    setDashboardLoading(true)
    setDashboardError('')

    try {
      const response = await fetch('/api/analytics/dashboard', {
        headers: { Authorization: authHeader }
      })

      if (!response.ok) throw new Error(await getErrorMessage(response))

      setDashboard(await response.json())
    } catch (error) {
      setDashboardError(error.message || 'Unable to load analytics dashboard.')
    } finally {
      setDashboardLoading(false)
    }
  }, [authHeader])

  const loadReport = useCallback(async () => {
    setReportLoading(true)
    setReportError('')

    try {
      const response = await fetch(
        `/api/analytics/reports?${buildReportQuery().toString()}`,
        { headers: { Authorization: authHeader } }
      )

      if (!response.ok) throw new Error(await getErrorMessage(response))

      setReport(await response.json())
    } catch (error) {
      setReport(null)
      setReportError(error.message || 'Unable to generate report.')
    } finally {
      setReportLoading(false)
    }
  }, [authHeader, buildReportQuery])

  useEffect(() => {
    loadDashboard()
  }, [loadDashboard])

  function updateFilter(event) {
    const { name, value } = event.target
    setFilters(previous => ({ ...previous, [name]: value }))
  }

  function resetFilters() {
    setFilters(emptyFilters)
    setReport(null)
    setReportError('')
  }

  async function downloadReport(format) {
    setExporting(format)
    setReportError('')

    try {
      const params = buildReportQuery()
      params.set('format', format)

      const response = await fetch(
        `/api/analytics/reports/export?${params.toString()}`,
        { headers: { Authorization: authHeader } }
      )

      if (!response.ok) throw new Error(await getErrorMessage(response))

      const blob = await response.blob()
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')

      link.href = url
      link.download = `${reportType.toLowerCase()}-report.${format === 'excel' ? 'xlsx' : 'pdf'}`

      document.body.appendChild(link)
      link.click()
      link.remove()
      window.setTimeout(() => window.URL.revokeObjectURL(url), 1000)
    } catch (error) {
      setReportError(error.message || `Unable to download ${format} report.`)
    } finally {
      setExporting('')
    }
  }

  const summaryCards = [
    { label: 'Total Requests', value: formatNumber(dashboard?.totalRequests), icon: '▤', tone: 'purple' },
    { label: 'Approved Requests', value: formatNumber(dashboard?.approvedRequests), icon: '✓', tone: 'green' },
    { label: 'Pending Requests', value: formatNumber(dashboard?.pendingRequests), icon: '◷', tone: 'orange' },
    { label: 'Procurement Spend', value: formatCurrency(dashboard?.totalProcurementSpend), icon: '₹', tone: 'blue' },
    { label: 'Rejected Requests', value: formatNumber(dashboard?.rejectedRequests), icon: '×', tone: 'red' },
    { label: 'Purchase Orders', value: formatNumber(dashboard?.totalPurchaseOrders), icon: '▣', tone: 'teal' }
  ]

  return (
    <div className="analytics-page">
      <div className="welcome-section analytics-welcome">
        <div>
          <h1>Analytics &amp; Reporting</h1>
          <p>Monitor procurement activity, spending and purchase order performance.</p>
        </div>
        <button
          type="button"
          className="refresh-button"
          onClick={loadDashboard}
          disabled={dashboardLoading}
        >
          {dashboardLoading ? 'Refreshing...' : 'Refresh Analytics'}
        </button>
      </div>

      {dashboardError && <div className="login-error analytics-alert">{dashboardError}</div>}

      <div className="analytics-section-title">
        <div>
          <h2>Procurement Overview</h2>
          <p>Key figures from the records currently available in the system.</p>
        </div>
      </div>

      {dashboardLoading && !dashboard ? (
        <div className="content-card analytics-loading">Loading analytics from the server...</div>
      ) : (
        <div className="analytics-summary-grid">
          {summaryCards.map(card => (
            <div className="analytics-summary-card" key={card.label}>
              <div className="analytics-summary-top">
                <span>{card.label}</span>
                <span className={`analytics-summary-icon ${card.tone}`}>{card.icon}</span>
              </div>
              <strong>{card.value}</strong>
            </div>
          ))}
        </div>
      )}

      <div className="analytics-section-title analytics-chart-title">
        <div>
          <h2>Procurement Insights</h2>
          <p>Visual breakdown of requests, orders and spending.</p>
        </div>
      </div>

      {dashboard && (
        <div className="analytics-chart-grid">
          <ChartCard
            title="Requests by Department"
            description="Compare request volumes across departments."
          >
            <VerticalBarChart data={dashboard.requestsByDepartment} />
          </ChartCard>

          <ChartCard
            title="Requests by Approval Status"
            description="Share of approved, pending and rejected requests."
            >
            <DonutChart data={dashboard.requestsByStatus} statusChart />
            </ChartCard>

          <div className="analytics-chart-card analytics-monthly-wide">
            <div className="analytics-chart-heading">
                <div>
                <h3>Monthly Procurement Spending</h3>
                <p>Monthly purchase-order spending in Indian rupees.</p>
                </div>
            </div>

            <MonthlySpendingLineChart
                data={dashboard.monthlySpending || []}
            />
            </div>

          <ChartCard
            title="Spending by Category"
            description="Share of purchase order value by category."
          >
            <DonutChart data={dashboard.spendingByCategory} currency />
          </ChartCard>

          <ChartCard
            title="Purchase Orders by Status"
            description="Number of orders at each lifecycle stage."
          >
            <HorizontalBarChart data={dashboard.purchaseOrdersByStatus} />
          </ChartCard>

          <ChartCard
            title="Supplier-wise Procurement Value"
            description="Compare total purchase order value by supplier."
            className="analytics-chart-wide"
          >
            <HorizontalBarChart data={dashboard.supplierSpending} currency />
          </ChartCard>
        </div>
      )}

      <div className="analytics-section-title analytics-report-title">
        <div>
          <h2>Reports</h2>
          <p>Generate a filtered report and export it for review.</p>
        </div>
      </div>

      <div className="content-card analytics-report-card">
        <div className="analytics-report-toolbar">
          <div className="analytics-report-select">
            <label htmlFor="analytics-report-type">Report Type</label>
            <select
              id="analytics-report-type"
              value={reportType}
              onChange={event => {
                setReportType(event.target.value)
                setReport(null)
              }}
            >
              {REPORT_TYPES.map(type => (
                <option value={type.value} key={type.value}>{type.label}</option>
              ))}
            </select>
          </div>

          <div className="analytics-export-actions">
            <button
              type="button"
              className="refresh-button"
              onClick={() => downloadReport('excel')}
              disabled={Boolean(exporting)}
            >
              {exporting === 'excel' ? 'Preparing Excel...' : 'Export Excel'}
            </button>
            <button
              type="button"
              className="primary-button"
              onClick={() => downloadReport('pdf')}
              disabled={Boolean(exporting)}
            >
              {exporting === 'pdf' ? 'Preparing PDF...' : 'Export PDF'}
            </button>
          </div>
        </div>

        <div className="analytics-filters">
          <div className="form-field">
            <label htmlFor="analytics-from-date">From Date</label>
            <input
              id="analytics-from-date"
              type="date"
              name="fromDate"
              value={filters.fromDate}
              onChange={updateFilter}
              max={filters.toDate || undefined}
            />
          </div>

          <div className="form-field">
            <label htmlFor="analytics-to-date">To Date</label>
            <input
              id="analytics-to-date"
              type="date"
              name="toDate"
              value={filters.toDate}
              onChange={updateFilter}
              min={filters.fromDate || undefined}
            />
          </div>

          <div className="form-field">
            <label htmlFor="analytics-department">Department</label>
            <input
              id="analytics-department"
              type="text"
              name="department"
              value={filters.department}
              onChange={updateFilter}
              placeholder="All departments"
            />
          </div>

          <div className="form-field">
            <label htmlFor="analytics-status">Status</label>
            <input
              id="analytics-status"
              type="text"
              name="status"
              value={filters.status}
              onChange={updateFilter}
              placeholder="e.g. APPROVED"
            />
          </div>

          <div className="form-field">
            <label htmlFor="analytics-category">Category</label>
            <input
              id="analytics-category"
              type="text"
              name="category"
              value={filters.category}
              onChange={updateFilter}
              placeholder="All categories"
            />
          </div>
        </div>

        <div className="analytics-report-actions">
          <button
            type="button"
            className="primary-button"
            onClick={loadReport}
            disabled={reportLoading}
          >
            {reportLoading ? 'Generating...' : 'Generate Report'}
          </button>
          <button type="button" className="view-button" onClick={resetFilters}>
            Clear Filters
          </button>
        </div>

        {reportError && <div className="login-error analytics-alert">{reportError}</div>}

        <div className="analytics-report-result">
          <div className="analytics-report-result-heading">
            <div>
              <h3>{report?.reportType?.replaceAll('_', ' ') || 'Report Preview'}</h3>
              <p>
                {report
                  ? `${report.rows?.length || 0} record(s) · Generated ${new Date(report.generatedAt).toLocaleString('en-IN')}`
                  : 'Choose a report type and filters, then generate your report.'}
              </p>
            </div>
          </div>

          {reportLoading ? (
            <div className="analytics-chart-empty">Generating report...</div>
          ) : report && report.rows?.length > 0 ? (
            <div className="table-wrapper analytics-table-scroll">
              <table className="request-table analytics-report-table">
                <thead>
                  <tr>
                    {report.columns.map((column, index) => (
                      <th key={`${column}-${index}`}>{column}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {report.rows.map((row, rowIndex) => (
                    <tr key={rowIndex}>
                      {row.map((cell, cellIndex) => (
                        <td key={`${rowIndex}-${cellIndex}`}>{cell || '—'}</td>
                      ))}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : report ? (
            <div className="analytics-chart-empty">
              No records match the selected report and filters.
            </div>
          ) : null}
        </div>
      </div>
    </div>
  )
}

export default AnalyticsPage
