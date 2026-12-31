import { useEffect, useState } from 'react'
import './App.css'
import AnalyticsPage from './AnalyticsPage'
import SupplierPortal from './SupplierPortal'
import BudgetPanel from './BudgetPanel'
function getTodayDateString() {
  const today = new Date()
  const month = String(today.getMonth() + 1).padStart(2, '0')
  const day = String(today.getDate()).padStart(2, '0')
  return `${today.getFullYear()}-${month}-${day}`
}

const emptyForm = {
  requesterName: '',
  department: '',
  itemName: '',
  category: '',
  quantity: '1',
  estimatedPrice: '',
  requiredDeliveryDate: '',
  justification: ''
}

const emptySupplierForm = {
  supplierName: '',
  contactPerson: '',
  email: '',
  phone: '',
  address: '',
  category: ''
}

function PasswordInput({ value, onChange, ...props }) {
  const [visible, setVisible] = useState(false)
  return (
    <div className="password-input-wrap">
      <input
        {...props}
        type={visible ? 'text' : 'password'}
        value={value}
        onChange={onChange}
        autoComplete={props.autoComplete || 'current-password'}
      />
      <button
        type="button"
        className="password-visibility-toggle"
        onClick={() => setVisible(current => !current)}
        aria-label={visible ? 'Hide password' : 'Show password'}
        title={visible ? 'Hide password' : 'Show password'}
      >
        {visible ? (
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 3l18 18M10.6 10.6a2 2 0 002.8 2.8"/><path d="M9.9 5.2A10.8 10.8 0 0112 5c5.5 0 9 7 9 7a15.5 15.5 0 01-3.1 3.8M6.2 6.2C3.9 7.8 3 12 3 12s3.5 7 9 7a9.8 9.8 0 004-.8"/></svg>
        ) : (
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M2.5 12s3.5-7 9.5-7 9.5 7 9.5 7-3.5 7-9.5 7-9.5-7-9.5-7z"/><circle cx="12" cy="12" r="3"/></svg>
        )}
      </button>
    </div>
  )
}

function App() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showSignup, setShowSignup] = useState(false)
  const [signupForm, setSignupForm] = useState({
    fullName: '',
    email: '',
    department: '',
    password: '',
    confirmPassword: ''
  })
  const [signupMessage, setSignupMessage] = useState('')
  const [signupError, setSignupError] = useState('')
  const [signupLoading, setSignupLoading] = useState(false)
  const [signupType, setSignupType] = useState('EMPLOYEE')
  const [supplierSignupForm, setSupplierSignupForm] = useState({
    supplierName: '',
    contactPerson: '',
    email: '',
    phone: '',
    address: '',
    category: '',
    password: '',
    confirmPassword: ''
  })
  const [authHeader, setAuthHeader] = useState('')
  const [currentUser, setCurrentUser] = useState(null)
  const [requests, setRequests] = useState([])
  const [suppliers, setSuppliers] = useState([])
  const [supplierPerformance, setSupplierPerformance] = useState([])
  const [supplierPerformanceError, setSupplierPerformanceError] = useState('')
  const [supplierReviewHistory, setSupplierReviewHistory] = useState([])
  const [selectedReviewSupplier, setSelectedReviewSupplier] = useState(null)
  const [reviewHistoryLoading, setReviewHistoryLoading] = useState(false)
  const [reviewHistoryError, setReviewHistoryError] = useState('')
  const [activePage, setActivePage] = useState('Dashboard')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  // Notification bell
  const [notifications, setNotifications] = useState([])
  const [actionRequired, setActionRequired] = useState([])
  const [notificationView, setNotificationView] = useState('RECENT')
  const [unreadNotificationCount, setUnreadNotificationCount] = useState(0)
  const [showNotificationPanel, setShowNotificationPanel] = useState(false)
  const [notificationLoading, setNotificationLoading] = useState(false)
  const [notificationError, setNotificationError] = useState('')
  // Purchase request states
  const [form, setForm] = useState(emptyForm)
  const [editingId, setEditingId] = useState(null)
  const [showForm, setShowForm] = useState(false)
  const [message, setMessage] = useState('')
  const [formError, setFormError] = useState('')
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [departmentFilter, setDepartmentFilter] = useState('ALL')
  const [sort, setSort] = useState('newest')
  const [selectedRequest, setSelectedRequest] = useState(null)

  // Supplier states
  const [supplierForm, setSupplierForm] = useState(emptySupplierForm)
  const [editingSupplierId, setEditingSupplierId] = useState(null)
  const [showSupplierForm, setShowSupplierForm] = useState(false)
  const [supplierMessage, setSupplierMessage] = useState('')
  const [supplierError, setSupplierError] = useState('')
  const [supplierSearch, setSupplierSearch] = useState('')
  const [supplierStatusFilter, setSupplierStatusFilter] = useState('ALL')
  const [selectedSupplier, setSelectedSupplier] = useState(null)
  const [supplierSection, setSupplierSection] = useState('ALL')
  const [supplierApplications, setSupplierApplications] = useState([])
  const [supplierApplicationsLoading, setSupplierApplicationsLoading] = useState(false)
  const [supplierApplicationError, setSupplierApplicationError] = useState('')
  const [supplierApplicationMessage, setSupplierApplicationMessage] = useState('')
  const [rejectingSupplier, setRejectingSupplier] = useState(null)
  const [supplierRejectionReason, setSupplierRejectionReason] = useState('')
  const [supplierVerificationSaving, setSupplierVerificationSaving] = useState(false)

  // Supplier assignment (Procurement Manager only)
  const [assignmentRequest, setAssignmentRequest] = useState(null)
  const [assignmentSupplierId, setAssignmentSupplierId] = useState('')
  const [assignmentHistory, setAssignmentHistory] = useState([])
  const [assignmentLoading, setAssignmentLoading] = useState(false)
  const [assignmentSaving, setAssignmentSaving] = useState(false)
  const [assignmentError, setAssignmentError] = useState('')
  const [assignmentMessage, setAssignmentMessage] = useState('')

  // Purchase Order Management states
  const [purchaseOrders, setPurchaseOrders] = useState([])
  const [myReviewedPOs, setMyReviewedPOs] = useState([])
  const [reviewingPO, setReviewingPO] = useState(null)
  const [reviewRating, setReviewRating] = useState(5)
  const [reviewComments, setReviewComments] = useState('')
  const [reviewSaving, setReviewSaving] = useState(false)
  const [reviewError, setReviewError] = useState('')
  const [reviewMessage, setReviewMessage] = useState('')
  const [poLoading, setPoLoading] = useState(false)
  const [poError, setPoError] = useState('')
  const [poMessage, setPoMessage] = useState('')
  const [poHistory, setPoHistory] = useState([])
  const [selectedPO, setSelectedPO] = useState(null)
  const [poHistoryLoading, setPoHistoryLoading] = useState(false)
  const [poExpectedDeliveryDate, setPoExpectedDeliveryDate] = useState('')
  const [poGenerateNotes, setPoGenerateNotes] = useState('')
  const [poGenerateSaving, setPoGenerateSaving] = useState(false)
  const [poStatusComments, setPoStatusComments] = useState('')
  const [poStatusSavingId, setPoStatusSavingId] = useState(null)
  const [poGeneratedModal, setPoGeneratedModal] = useState(null)
  const [billPO, setBillPO] = useState(null)

  // User management states (Admin only)
  const emptyUserForm = {
    fullName: '',
    email: '',
    password: '',
    department: '',
    role: 'EMPLOYEE'
  }
  const [users, setUsers] = useState([])
  const [userForm, setUserForm] = useState(emptyUserForm)
  const [editingUserId, setEditingUserId] = useState(null)
  const [showUserForm, setShowUserForm] = useState(false)
  const [userMessage, setUserMessage] = useState('')
  const [userError, setUserError] = useState('')
  const [userSearch, setUserSearch] = useState('')
  const [userRoleFilter, setUserRoleFilter] = useState('ALL')
  const [userStatusFilter, setUserStatusFilter] = useState('ALL')

  // Approval states
  const [approvalMessage, setApprovalMessage] = useState('')
  const [approvalError, setApprovalError] = useState('')
  const [selectedApprovalRequest, setSelectedApprovalRequest] = useState(null)
  const [approvalHistory, setApprovalHistory] = useState([])
  const [approvalDetailsRequest, setApprovalDetailsRequest] = useState(null)
  const [decisionModal, setDecisionModal] = useState(null)
  const [decisionComments, setDecisionComments] = useState('')
  const [decisionSubmitting, setDecisionSubmitting] = useState(false)
  // Employee request tracking states
  const [trackingRequest, setTrackingRequest] = useState(null)
  const [trackingHistory, setTrackingHistory] = useState([])
  const [trackingPO, setTrackingPO] = useState(null)
  const [trackingPOHistory, setTrackingPOHistory] = useState([])
  const [trackingAssignment, setTrackingAssignment] = useState(null)
  const [poDraftRequest, setPoDraftRequest] = useState(null)
  const [poDraftAssignment, setPoDraftAssignment] = useState(null)
  const [trackingLoading, setTrackingLoading] = useState(false)
  const [trackingError, setTrackingError] = useState('')
  // Help and support states
  const emptySupportForm = { subject: '', category: '', description: '' }
  const [supportQueries, setSupportQueries] = useState([])
  const [supportForm, setSupportForm] = useState(emptySupportForm)
  const [supportResponseForms, setSupportResponseForms] = useState({})
  const [selectedSupportQueryId, setSelectedSupportQueryId] = useState(null)
  const [supportSavingId, setSupportSavingId] = useState(null)
  const [supportLoading, setSupportLoading] = useState(false)
  const [supportSubmitting, setSupportSubmitting] = useState(false)
  const [supportError, setSupportError] = useState('')
  const [supportMessage, setSupportMessage] = useState('')
  const roleMenus = {
    ADMIN: [
      { name: 'Dashboard', icon: '▦' },
      { name: 'Analytics', icon: '▥' },
      { name: 'Purchase Requests', icon: '▤' },
      { name: 'Purchase Orders', icon: '▣' },
      { name: 'Suppliers', icon: '♧' },
      { name: 'Approvals', label: 'Request Tracking', icon: '◷' },
      { name: 'User Management', icon: '♙' },
      { name: 'Help', icon: '?' }
    ],

    EMPLOYEE: [
      { name: 'Dashboard', icon: '▦' },
      { name: 'Create Request', icon: '＋' },
      { name: 'Purchase Requests', label: 'My Requests', icon: '▤' },
      { name: 'Track Requests', icon: '◷' },
      { name: 'Help', icon: '?' }
    ],

    DEPARTMENT_MANAGER: [
      { name: 'Dashboard', icon: '▦' },
      { name: 'Purchase Requests', label: 'Department Requests', icon: '▤' },
      { name: 'Approvals', icon: '✓' },
      { name: 'Track Requests', icon: '◷' },
      { name: 'Help', icon: '?' }
    ],

    PROCUREMENT_MANAGER: [
      { name: 'Dashboard', icon: '▦' },
      { name: 'Analytics', icon: '▥' },
      { name: 'Purchase Requests', label: 'Procurement Requests', icon: '▤' },
      { name: 'Suppliers', icon: '♧' },
      { name: 'Approvals', icon: '✓' },
      { name: 'Purchase Orders', icon: '▣' },
      { name: 'Help', icon: '?' }
    ],

    SUPPLIER: [
      { name: 'Dashboard', icon: '▦' },
      { name: 'Product Catalogue', icon: '▤' },
      { name: 'Purchase Orders', icon: '▣' },
      { name: 'Shipment Updates', icon: '↗' },
      { name: 'Profile', icon: '♙' }
    ]
  }

const menuItems = roleMenus[currentUser?.role] || []

  async function getErrorMessage(response) {
    const responseText = await response.text()

    if (!responseText) {
      return `Request failed (${response.status})`
    }

    try {
      const data = JSON.parse(responseText)
      return data.message || data.error || responseText
    } catch {
      return responseText
    }
  }

  // LOGIN
  async function handleLogin(e) {
    e.preventDefault()
    setError('')
    setLoading(true)

    try {
      const credentials = btoa(`${email.trim()}:${password}`)
      const header = `Basic ${credentials}`

      const response = await fetch('/api/requests', {
        headers: { Authorization: header }
      })

      if (response.status === 401) {
        throw new Error(
          'Incorrect email or password, or your account is inactive.'
        )
      }

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      const data = await response.json()

      if (!Array.isArray(data)) {
        throw new Error('Unexpected response from server.')
      }

      // Fetch the logged-in user's profile
      const profileResponse = await fetch('/api/users/me', {
        headers: { Authorization: header }
      })

      if (!profileResponse.ok) {
        throw new Error(await getErrorMessage(profileResponse))
      }

      const profile = await profileResponse.json()
      setForm({
        ...emptyForm,
        requesterName: profile.fullName || '',
        department: profile.department || ''
      })
      setRequests(data)
      setCurrentUser(profile)
      setAuthHeader(header)
      setPassword('')
      setActivePage('Dashboard')
    } catch (err) {
      setError(err.message || 'Unable to connect to the server.')
    } finally {
      setLoading(false)
    }
  }
  // SIGNUP
  async function handleSignup(e) {
    e.preventDefault()

    setSignupError('')
    setSignupMessage('')

    const payload = {
      fullName: signupForm.fullName.trim(),
      email: signupForm.email.trim(),
      department: signupForm.department.trim(),
      password: signupForm.password
    }

    if (
      !payload.fullName ||
      !payload.email ||
      !payload.department ||
      !payload.password
    ) {
      setSignupError('Please fill in all fields.')
      return
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(payload.email)) {
      setSignupError('Please enter a valid email address.')
      return
    }

    if (payload.password.length < 8) {
      setSignupError('Password must contain at least 8 characters.')
      return
    }

    if (payload.password !== signupForm.confirmPassword) {
      setSignupError('Passwords do not match.')
      return
    }

    setSignupLoading(true)

    try {
      const response = await fetch('/api/auth/signup', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(payload)
      })

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      setSignupMessage(
        'Account created successfully! Your account is waiting for Admin approval.'
      )

      setEmail(payload.email)
      setPassword('')

      setSignupForm({
        fullName: '',
        email: '',
        department: '',
        password: '',
        confirmPassword: ''
      })

      setShowSignup(false)
      setError('')
    } catch (err) {
      setSignupError(err.message || 'Unable to create your account.')
    } finally {
      setSignupLoading(false)
    }
  }
  async function handleSupplierSignup(e) {
    e.preventDefault()
    setSignupError('')
    setSignupMessage('')

    const payload = {
      supplierName: supplierSignupForm.supplierName.trim(),
      contactPerson: supplierSignupForm.contactPerson.trim(),
      email: supplierSignupForm.email.trim(),
      phone: supplierSignupForm.phone.trim(),
      address: supplierSignupForm.address.trim(),
      category: supplierSignupForm.category.trim(),
      password: supplierSignupForm.password
    }

    if (Object.values(payload).some(value => !String(value).trim())) {
      setSignupError('Please fill in all supplier registration fields.')
      return
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(payload.email)) {
      setSignupError('Please enter a valid email address.')
      return
    }
    if (payload.password.length < 8) {
      setSignupError('Password must contain at least 8 characters.')
      return
    }
    if (payload.password !== supplierSignupForm.confirmPassword) {
      setSignupError('Passwords do not match.')
      return
    }

    setSignupLoading(true)
    try {
      const response = await fetch('/api/auth/supplier-signup', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      })
      if (!response.ok) throw new Error(await getErrorMessage(response))
      setSignupMessage('Supplier application submitted. You can sign in after Admin verification.')
      setSupplierSignupForm({
        supplierName: '', contactPerson: '', email: '', phone: '',
        address: '', category: '', password: '', confirmPassword: ''
      })
      setEmail(payload.email)
      setSignupType('EMPLOYEE')
      setShowSignup(false)
    } catch (err) {
      setSignupError(err.message || 'Unable to submit supplier registration.')
    } finally {
      setSignupLoading(false)
    }
  }

  // LOGOUT
  function handleLogout() {
    setAuthHeader('')
    setRequests([])
    setSuppliers([])
    setUsers([])
    setEmail('')
    setPassword('')
    setError('')
    setActivePage('Dashboard')
    setCurrentUser(null)
    resetForm()
    resetSupplierForm()
  } 
  // NOTIFICATIONS
  async function loadNotifications(showLoading = false) {
    if (!authHeader) return
    if (showLoading) setNotificationLoading(true)

    try {
      const [listResponse, countResponse, actionsResponse] = await Promise.all([
        fetch('/api/notifications', {
          headers: { Authorization: authHeader }
        }),
        fetch('/api/notifications/unread-count', {
          headers: { Authorization: authHeader }
        }),
        fetch('/api/notifications/action-required', {
          headers: { Authorization: authHeader }
        })
      ])

      if (listResponse.status === 401 || countResponse.status === 401 || actionsResponse.status === 401) {
        handleLogout()
        return
      }

      if (!listResponse.ok) {
        throw new Error(await getErrorMessage(listResponse))
      }

      if (!countResponse.ok) {
        throw new Error(await getErrorMessage(countResponse))
      }
      if (!actionsResponse.ok) {
        throw new Error(await getErrorMessage(actionsResponse))
      }

      const list = await listResponse.json()
      const countData = await countResponse.json()
      const actionList = await actionsResponse.json()

      const count = typeof countData === 'number'
        ? countData
        : Number(countData?.unreadCount ?? countData?.count ?? 0)

      setNotifications(Array.isArray(list) ? list : [])
      setActionRequired(Array.isArray(actionList) ? actionList : [])
      setUnreadNotificationCount(Number.isFinite(count) ? count : 0)
      setNotificationError('')
    } catch (err) {
      setNotificationError(
        err.message || 'Unable to load notifications.'
      )
    } finally {
      if (showLoading) setNotificationLoading(false)
    }
  }

  // Refresh notifications every 20 seconds and when the user returns to the tab.
  useEffect(() => {
    if (!authHeader) {
      setNotifications([])
      setActionRequired([])
      setUnreadNotificationCount(0)
      setShowNotificationPanel(false)
      return undefined
    }

    loadNotifications()

    const intervalId = window.setInterval(
      () => loadNotifications(),
      20000
    )

    const refreshOnFocus = () => {
      if (document.visibilityState === 'visible') {
        loadNotifications()
      }
    }

    document.addEventListener('visibilitychange', refreshOnFocus)

    return () => {
      window.clearInterval(intervalId)
      document.removeEventListener('visibilitychange', refreshOnFocus)
    }
  }, [authHeader])

  async function markNotificationAsRead(notificationId) {
    try {
      const response = await fetch(
        `/api/notifications/${notificationId}/read`,
        {
          method: 'PATCH',
          headers: { Authorization: authHeader }
        }
      )

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      setNotifications(previous =>
        previous.map(item =>
          item.notificationId === notificationId
            ? { ...item, unread: false }
            : item
        )
      )

      setUnreadNotificationCount(previous => Math.max(0, previous - 1))
    } catch (err) {
      setNotificationError(
        err.message || 'Unable to update notification.'
      )
    }
  }
  async function markAllNotificationsAsRead() {
    try {
      const response = await fetch('/api/notifications/read-all', {
        method: 'PATCH',
        headers: { Authorization: authHeader }
      })

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      setNotifications(previous =>
        previous.map(item => ({ ...item, unread: false }))
      )

      setUnreadNotificationCount(0)
      setNotificationError('')
    } catch (err) {
      setNotificationError(
        err.message || 'Unable to mark notifications as read.'
      )
    }
  }
  async function openNotification(notification) {
    if (notification.unread) {
      await markNotificationAsRead(notification.notificationId)
    }

    const pageAliases = {
      DASHBOARD: 'Dashboard',
      PURCHASE_REQUESTS: 'Purchase Requests',
      REQUESTS: 'Purchase Requests',
      APPROVALS: 'Approvals',
      PURCHASE_ORDERS: 'Purchase Orders',
      SUPPLIERS: 'Suppliers',
      SUPPLIER_APPLICATIONS: 'Suppliers',
      TRACK_REQUESTS: 'Track Requests',
      USER_MANAGEMENT: 'User Management',
      HELP: 'Help',
      ANALYTICS: 'Analytics'
    }
    const requestedPage = notification.targetPage || 'Dashboard'

    const page =
      pageAliases[
        String(requestedPage).toUpperCase().replaceAll(' ', '_')
      ] || requestedPage

    const permittedPage = menuItems.some(
      item => item.name === page || item.label === page
    )

    setActivePage(permittedPage ? page : 'Dashboard')
    if (String(requestedPage).toUpperCase().replaceAll(' ', '_') === 'SUPPLIER_APPLICATIONS') {
      setSupplierSection('APPLICATIONS')
      loadSupplierApplications()
    }
    setShowNotificationPanel(false)

    if (
      page === 'Purchase Requests' ||
      page === 'Approvals' ||
      page === 'Track Requests'
    ) {
      loadRequests()
    }

    if (page === 'Purchase Orders' || page === 'Track Requests') loadPurchaseOrders()
    if (page === 'Suppliers') loadSuppliers()
    if (page === 'User Management') loadUsers()
    if (page === 'Help') loadSupportQueries()
  }

  async function openRequiredAction(action) {
    const page = action.targetPage || 'Dashboard'
    setActivePage(page)
    setShowNotificationPanel(false)

    if (page === 'Purchase Requests' || page === 'Approvals' || page === 'Track Requests') {
      await loadRequests()
    }
    if (page === 'Purchase Orders' || page === 'Track Requests') {
      await loadPurchaseOrders()
    }
    if (page === 'Suppliers') await loadSuppliers()
  }

  function formatNotificationTime(value) {
    if (!value) return ''

    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return ''

    return date.toLocaleString('en-IN', {
      day: '2-digit',
      month: 'short',
      hour: '2-digit',
      minute: '2-digit'
    })
  }
  // PURCHASE REQUESTS
  async function loadRequests() {
    try {
      const response = await fetch('/api/requests', {
        headers: { Authorization: authHeader }
      })

      if (response.status === 401) {
        handleLogout()
        return
      }

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      const data = await response.json()
      setRequests(Array.isArray(data) ? data : [])
      setFormError('')
    } catch (err) {
      setFormError(err.message || 'Unable to load purchase requests.')
    }
  }

  function resetForm() {
    setForm({
      ...emptyForm,
      requesterName: currentUser?.fullName || '',
      department: currentUser?.department || ''
    })

    setEditingId(null)
    setShowForm(false)
    setFormError('')
  }

  function handleFormChange(e) {
    const { name, value } = e.target
    setForm(previous => ({
      ...previous,
      [name]: value
    }))
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setFormError('')
    setMessage('')

    const payload = {
      ...form,
      quantity: Number(form.quantity),
      estimatedPrice: Number(form.estimatedPrice),
      requiredDeliveryDate: form.requiredDeliveryDate
    }

    if (
      !payload.requesterName.trim() ||
      !payload.department.trim() ||
      !payload.itemName.trim() ||
      !payload.category.trim() ||
      !payload.justification.trim() ||
      !payload.requiredDeliveryDate ||
      payload.requiredDeliveryDate < getTodayDateString() ||
      payload.quantity <= 0 ||
      payload.estimatedPrice <= 0
    ) {
      setFormError('Please enter valid values in all fields.')
      return
    }

    try {
      const response = await fetch(
        editingId
          ? `/api/requests/${editingId}`
          : '/api/requests',
        {
          method: editingId ? 'PUT' : 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: authHeader
          },
          body: JSON.stringify(payload)
        }
      )

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      setMessage(
        editingId
          ? 'Purchase request updated successfully.'
          : 'Purchase request created successfully.'
      )

      resetForm()
      await loadRequests()
    } catch (err) {
      setFormError(err.message || 'Unable to save the request.')
    }
  }

  function startEdit(request) {
    setEditingId(request.requestId)

    setForm({
      requesterName: request.requesterName || '',
      department: request.department || '',
      itemName: request.itemName || '',
      category: request.category || '',
      quantity: String(request.quantity ?? 1),
      estimatedPrice: String(request.estimatedPrice ?? ''),
      requiredDeliveryDate: request.requiredDeliveryDate || '',
      justification: request.justification || ''
    })

    setShowForm(true)
    setSelectedRequest(null)
    setFormError('')
    setMessage('')
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const departments = [
    ...new Set(requests.map(r => r.department).filter(Boolean))
  ].sort()

  const filteredRequests = requests
    .filter(request => {
      const term = search.toLowerCase()

      const matchesSearch =
        String(request.requestNumber ?? '').includes(term) || String(request.requestId ?? '').includes(term) ||
        (request.requesterName || '').toLowerCase().includes(term) ||
        (request.itemName || '').toLowerCase().includes(term) ||
        ((currentUser?.role === 'ADMIN' || currentUser?.role === 'PROCUREMENT_MANAGER') &&
          (request.department || '').toLowerCase().includes(term))

      const matchesStatus =
        statusFilter === 'ALL' || request.status === statusFilter

      const matchesDepartment =
        (currentUser?.role !== 'ADMIN' && currentUser?.role !== 'PROCUREMENT_MANAGER') ||
        departmentFilter === 'ALL' ||
        request.department === departmentFilter

      return matchesSearch && matchesStatus && matchesDepartment
    })
    .sort((a, b) => {
      if (sort === 'oldest') return (a.requestNumber ?? a.requestId) - (b.requestNumber ?? b.requestId)
      if (sort === 'newest') return (b.requestNumber ?? b.requestId) - (a.requestNumber ?? a.requestId)
      if (sort === 'quantityAsc') return a.quantity - b.quantity
      if (sort === 'quantityDesc') return b.quantity - a.quantity
      if (sort === 'priceAsc') return a.estimatedPrice - b.estimatedPrice
      if (sort === 'priceDesc') return b.estimatedPrice - a.estimatedPrice
      return 0
    })

  const pending = requests.filter(r => r.status === 'PENDING').length
  const approved = requests.filter(r => r.status === 'APPROVED').length
  const rejected = requests.filter(r => r.status === 'REJECTED').length
  async function loadSupplierReviewHistory(supplier) {
    setSelectedReviewSupplier(supplier)
    setSupplierReviewHistory([])
    setReviewHistoryError('')
    setReviewHistoryLoading(true)

    try {
      const response = await fetch('/api/supplier-reviews', {
        headers: { Authorization: authHeader }
      })

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      const data = await response.json()

      const filteredReviews = (Array.isArray(data) ? data : [])
        .filter(review =>
          Number(review.supplierId) === Number(supplier.supplierId)
        )
        .sort((a, b) =>
          new Date(b.createdAt) - new Date(a.createdAt)
        )

      setSupplierReviewHistory(filteredReviews)
    } catch (err) {
      setReviewHistoryError(
        err.message || 'Unable to load review history.'
      )
    } finally {
      setReviewHistoryLoading(false)
    }
  }
  // SUPPLIERS
  async function loadSuppliers() {
    try {
      setSupplierError('')

      const response = await fetch('/api/suppliers', {
        headers: { Authorization: authHeader }
      })

      if (response.status === 401) {
        handleLogout()
        return
      }

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      const data = await response.json()
      setSuppliers(Array.isArray(data) ? data : [])
      if (currentUser?.role === 'PROCUREMENT_MANAGER' || currentUser?.role === 'ADMIN') {
        try {
          const performanceResponse = await fetch('/api/supplier-reviews/performance', {
            headers: { Authorization: authHeader }
          })
          if (performanceResponse.ok) {
            const performanceData = await performanceResponse.json()
            setSupplierPerformance(Array.isArray(performanceData) ? performanceData : [])
            setSupplierPerformanceError('')
          } else {
            setSupplierPerformance([])
            setSupplierPerformanceError(await getErrorMessage(performanceResponse))
          }
        } catch (performanceErr) {
          setSupplierPerformanceError(performanceErr.message || 'Unable to load supplier performance.')
        }
      }
    } catch (err) {
      setSupplierError(err.message || 'Unable to load suppliers.')
    }
  }

  async function loadSupplierApplications() {
    try {
      setSupplierApplicationsLoading(true)
      setSupplierApplicationError('')
      const response = await fetch('/api/suppliers/applications', {
        headers: { Authorization: authHeader }
      })
      if (!response.ok) throw new Error(await getErrorMessage(response))
      const data = await response.json()
      setSupplierApplications(Array.isArray(data) ? data : [])
    } catch (err) {
      setSupplierApplicationError(err.message || 'Unable to load applications.')
    } finally {
      setSupplierApplicationsLoading(false)
    }
  }

  async function verifySupplierApplication(supplierId, decision, reason = '') {
    if (decision === 'REJECT' && !reason.trim()) {
      setSupplierApplicationError('Please enter a rejection reason.')
      return
    }
    try {
      setSupplierVerificationSaving(true)
      setSupplierApplicationError('')
      setSupplierApplicationMessage('')
      const response = await fetch(`/api/suppliers/${supplierId}/verification`, {
        method: 'PATCH',
        headers: {
          Authorization: authHeader,
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({ decision, reason: reason.trim() })
      })
      if (!response.ok) throw new Error(await getErrorMessage(response))
      setSupplierApplicationMessage(
        decision === 'APPROVE'
          ? 'Supplier application approved successfully.'
          : 'Supplier application rejected.'
      )
      setRejectingSupplier(null)
      setSupplierRejectionReason('')
      await Promise.all([loadSupplierApplications(), loadSuppliers()])
    } catch (err) {
      setSupplierApplicationError(err.message || 'Unable to update application.')
    } finally {
      setSupplierVerificationSaving(false)
    }
  }

  function resetSupplierForm() {
    setSupplierForm(emptySupplierForm)
    setEditingSupplierId(null)
    setShowSupplierForm(false)
    setSupplierError('')
  }

  function handleSupplierChange(e) {
    const { name, value } = e.target

    setSupplierForm(previous => ({
      ...previous,
      [name]: value
    }))
  }

  function startSupplierEdit(supplier) {
    setEditingSupplierId(supplier.supplierId)

    setSupplierForm({
      supplierName: supplier.supplierName || '',
      contactPerson: supplier.contactPerson || '',
      email: supplier.email || '',
      phone: supplier.phone || '',
      address: supplier.address || '',
      category: supplier.category || ''
    })

    setShowSupplierForm(true)
    setSelectedSupplier(null)
    setSupplierMessage('')
    setSupplierError('')
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  async function handleSupplierSubmit(e) {
    e.preventDefault()
    setSupplierError('')
    setSupplierMessage('')

    const payload = {
      supplierName: supplierForm.supplierName.trim(),
      contactPerson: supplierForm.contactPerson.trim(),
      email: supplierForm.email.trim(),
      phone: supplierForm.phone.trim(),
      address: supplierForm.address.trim(),
      category: supplierForm.category.trim()
    }

    if (Object.values(payload).some(value => !value)) {
      setSupplierError('Please fill in all supplier fields.')
      return
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(payload.email)) {
      setSupplierError('Please enter a valid email address.')
      return
    }
    const indianPhonePattern = /^(?:(?:\+91|91)[ -]?)?[6-9][0-9]{9}$/

    if (!indianPhonePattern.test(payload.phone)) {
      setSupplierError(
        'Enter a valid mobile number (10 digits, optionally with +91).'
      )
      return
    }
    try {
      const response = await fetch(
        editingSupplierId
          ? `/api/suppliers/${editingSupplierId}`
          : '/api/suppliers',
        {
          method: editingSupplierId ? 'PUT' : 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: authHeader
          },
          body: JSON.stringify(payload)
        }
      )

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      setSupplierMessage(
        editingSupplierId
          ? 'Supplier updated successfully.'
          : 'Supplier added successfully.'
      )

      resetSupplierForm()
      await loadSuppliers()
    } catch (err) {
      setSupplierError(err.message || 'Unable to save supplier.')
    }
  }

  async function changeSupplierStatus(supplier) {
    const newStatus =
      supplier.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'

    const confirmed = window.confirm(
      `Are you sure you want to ${newStatus.toLowerCase()} ${supplier.supplierName}?`
    )

    if (!confirmed) return

    try {
      const response = await fetch(
        `/api/suppliers/${supplier.supplierId}/status?status=${newStatus}`,
        {
          method: 'PATCH',
          headers: { Authorization: authHeader }
        }
      )

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      setSupplierMessage(
        `Supplier ${newStatus.toLowerCase()} successfully.`
      )

      setSelectedSupplier(null)
      await loadSuppliers()
    } catch (err) {
      setSupplierError(err.message || 'Unable to change supplier status.')
    }
  }

  const filteredSuppliers = suppliers.filter(supplier => {
    const term = supplierSearch.toLowerCase()

    const matchesSearch =
      String(supplier.supplierId).includes(term) ||
      (supplier.supplierName || '').toLowerCase().includes(term) ||
      (supplier.contactPerson || '').toLowerCase().includes(term) ||
      (supplier.email || '').toLowerCase().includes(term) ||
      (supplier.category || '').toLowerCase().includes(term)

    const matchesStatus =
      supplierStatusFilter === 'ALL' ||
      supplier.status === supplierStatusFilter

    return matchesSearch && matchesStatus
  })

  // SUPPLIER ASSIGNMENT (PROCUREMENT MANAGER ONLY) 
  async function loadAssignmentHistory(request) {
    setAssignmentRequest(request)
    setAssignmentHistory([])
    setAssignmentError('')
    setAssignmentMessage('')
    setAssignmentSupplierId('')
    setPoMessage('')
    setPoError('')
    setAssignmentLoading(true)
    try {
      const response = await fetch(
        `/api/requests/${request.requestId}/supplier-assignments`,
        { headers: { Authorization: authHeader } }
      )
      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }
      const data = await response.json()
      setAssignmentHistory(Array.isArray(data) ? data : data ? [data] : [])
    } catch (err) {
      setAssignmentError(
        err.message || 'Unable to load supplier assignment history.'
      )
    } finally {
      setAssignmentLoading(false)
    }
  }
  async function submitSupplierAssignment(e) {
    e.preventDefault()
    if (!assignmentRequest || !assignmentSupplierId) {
      setAssignmentError('Please select an active supplier.')
      return
    }
    setAssignmentSaving(true)
    setAssignmentError('')
    setAssignmentMessage('')
    try {
      const response = await fetch(
        `/api/requests/${assignmentRequest.requestId}/supplier-assignments`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: authHeader
          },
          body: JSON.stringify({ supplierId: Number(assignmentSupplierId) })
        }
      )
      if (!response.ok) throw new Error(await getErrorMessage(response))
      setAssignmentMessage('Supplier assigned successfully to this purchase request.')
      setAssignmentSupplierId('')
      await loadAssignmentHistory(assignmentRequest)
      setAssignmentMessage('Supplier assigned successfully to this purchase request.')
      await loadRequests()
    } catch (err) {
      setAssignmentError(err.message || 'Unable to assign the supplier.')
    } finally {
      setAssignmentSaving(false)
    }
  }

  const currentAssignment = assignmentHistory.find(item => item.active) || assignmentHistory[0] || null

  // PURCHASE ORDER MANAGEMENT
  const poStatusOrder = ['GENERATED', 'ACKNOWLEDGED', 'PLACED', 'SHIPPED', 'DELIVERY_REPORTED', 'DELIVERED', 'COMPLETED']

  async function loadPurchaseOrders() {
    setPoLoading(true)
    setPoError('')
    try {
      const response = await fetch('/api/purchase-orders', {
        headers: { Authorization: authHeader }
      })
      if (response.status === 401) {
        handleLogout()
        return
      }
      if (!response.ok) throw new Error(await getErrorMessage(response))
      const data = await response.json()
      setPurchaseOrders(Array.isArray(data) ? data : [])
      if (['EMPLOYEE', 'DEPARTMENT_MANAGER'].includes(currentUser?.role)) {
        const reviewedResponse = await fetch('/api/supplier-reviews/my-purchase-orders', {
          headers: { Authorization: authHeader }
        })
        if (reviewedResponse.ok) {
          const reviewedIds = await reviewedResponse.json()
          setMyReviewedPOs(Array.isArray(reviewedIds) ? reviewedIds : [])
        }
      }
    } catch (err) {
      setPoError(err.message || 'Unable to load purchase orders.')
    } finally {
      setPoLoading(false)
    }
  }

  async function submitSupplierProductReview(event) {
    event.preventDefault()
    if (!reviewingPO) return
    setReviewSaving(true)
    setReviewError('')
    setReviewMessage('')
    try {
      const response = await fetch(`/api/supplier-reviews/purchase-orders/${reviewingPO.purchaseOrderId}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: authHeader },
        body: JSON.stringify({ rating: Number(reviewRating), comments: reviewComments.trim() || null })
      })
      if (!response.ok) throw new Error(await getErrorMessage(response))
      setMyReviewedPOs(ids => [...ids, reviewingPO.purchaseOrderId])
      setReviewMessage(`Your review for ${reviewingPO.itemName} has been submitted.`)
      setReviewingPO(null)
      setReviewComments('')
      setReviewRating(5)
    } catch (err) {
      setReviewError(err.message || 'Unable to submit review.')
    } finally {
      setReviewSaving(false)
    }
  }

  async function generatePurchaseOrder(requestId) {
    setPoGenerateSaving(true)
    setPoError('')
    setPoMessage('')
    try {
      const payload = {
        expectedDeliveryDate: poExpectedDeliveryDate || null,
        notes: poGenerateNotes.trim() || null
      }
      const response = await fetch(`/api/purchase-orders/requests/${requestId}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: authHeader },
        body: JSON.stringify(payload)
      })
      if (!response.ok) throw new Error(await getErrorMessage(response))
      const created = await response.json()
      setPoMessage(`Purchase order ${created.poNumber} generated successfully.`)
      setPoGeneratedModal(created)
      setPoExpectedDeliveryDate('')
      setPoGenerateNotes('')
      setPoDraftRequest(null)
      setPoDraftAssignment(null)
      await loadPurchaseOrders()
      await loadRequests()
    } catch (err) {
      setPoError(err.message || 'Unable to generate the purchase order.')
    } finally {
      setPoGenerateSaving(false)
    }
  }

  async function loadPOHistory(po) {
    setSelectedPO(po)
    setPoHistory([])
    setPoHistoryLoading(true)
    setPoError('')
    try {
      const response = await fetch(`/api/purchase-orders/${po.purchaseOrderId}/history`, {
        headers: { Authorization: authHeader }
      })
      if (!response.ok) throw new Error(await getErrorMessage(response))
      const data = await response.json()
      setPoHistory(Array.isArray(data) ? data : [])
    } catch (err) {
      setPoError(err.message || 'Unable to load purchase order history.')
    } finally {
      setPoHistoryLoading(false)
    }
  }

  async function initiateSupplierPayment(po) {
    setPoStatusSavingId(po.purchaseOrderId)
    setPoError('')
    setPoMessage('')
    try {
      const response = await fetch(`/api/purchase-orders/${po.purchaseOrderId}/payment/initiate`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: authHeader },
        body: JSON.stringify({ transactionReference: null, comments: null })
      })
      if (!response.ok) throw new Error(await getErrorMessage(response))
      setPoMessage(`Payment for ${po.poNumber} has been initiated. Waiting for supplier confirmation.`)
      setSelectedPO(previous => previous?.purchaseOrderId === po.purchaseOrderId ? { ...previous, paymentStatus: 'INITIATED' } : previous)
      await loadPurchaseOrders()
      return true
    } catch (err) {
      setPoError(err.message || 'Unable to initiate supplier payment.')
      return false
    } finally {
      setPoStatusSavingId(null)
    }
  }

  async function advancePurchaseOrder(po) {
    const currentIndex = poStatusOrder.indexOf(po.status)
    const nextStatus = poStatusOrder[currentIndex + 1]
    if (!nextStatus) return
    setPoStatusSavingId(po.purchaseOrderId)
    setPoError('')
    setPoMessage('')
    try {
      const response = await fetch(`/api/purchase-orders/${po.purchaseOrderId}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json', Authorization: authHeader },
        body: JSON.stringify({ status: nextStatus, comments: poStatusComments.trim() || null })
      })
      if (!response.ok) throw new Error(await getErrorMessage(response))
      setPoMessage(`${po.poNumber} moved to ${nextStatus}.`)
      setPoStatusComments('')
      await loadPurchaseOrders()
      if (selectedPO?.purchaseOrderId === po.purchaseOrderId) {
        const refreshed = await response.json().catch(() => null)
        if (refreshed) await loadPOHistory(refreshed)
      } else if (trackingPO?.purchaseOrderId === po.purchaseOrderId && trackingRequest) {
        await loadTrackingDetails(trackingRequest)
      }
    } catch (err) {
      setPoError(err.message || 'Unable to update purchase order status.')
    } finally {
      setPoStatusSavingId(null)
    }
  }

  // USER MANAGEMENT (ADMIN ONLY)
  async function loadUsers() {
    try {
      setUserError('')
      const response = await fetch('/api/users', {
        headers: { Authorization: authHeader }
      })

      if (response.status === 401) {
        handleLogout()
        return
      }

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      const data = await response.json()
      setUsers(Array.isArray(data) ? data : [])
    } catch (err) {
      setUserError(err.message || 'Unable to load users.')
    }
  }

  function resetUserForm() {
    setUserForm(emptyUserForm)
    setEditingUserId(null)
    setShowUserForm(false)
    setUserError('')
  }

  function handleUserChange(e) {
    const { name, value } = e.target
    setUserForm(previous => ({
      ...previous,
      [name]: value
    }))
  }

  function startUserEdit(user) {
    setEditingUserId(user.userId)
    setUserForm({
      fullName: user.fullName || '',
      email: user.email || '',
      password: '',
      department: user.department || '',
      role: user.role || 'EMPLOYEE'
    })
    setShowUserForm(true)
    setUserMessage('')
    setUserError('')
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  async function handleUserSubmit(e) {
    e.preventDefault()
    setUserError('')
    setUserMessage('')

    const payload = {
      fullName: userForm.fullName.trim(),
      email: userForm.email.trim(),
      role: userForm.role,
      department: ['ADMIN', 'PROCUREMENT_MANAGER'].includes(userForm.role)
        ? null
        : userForm.department.trim()
    }

    if (!payload.fullName || !payload.email) {
      setUserError('Please enter the users name and a valid email address.')
      return
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(payload.email)) {
      setUserError('Please enter a valid email address.')
      return
    }

    if (!editingUserId && userForm.password.length < 8) {
      setUserError('Password must contain at least 8 characters.')
      return
    }

    if (userForm.password) {
      if (userForm.password.length < 8) {
        setUserError('Password must contain at least 8 characters.')
        return
      }
      payload.password = userForm.password
    }

    if (!payload.department && ['EMPLOYEE', 'DEPARTMENT_MANAGER'].includes(payload.role)) {
      setUserError('Department is required for Employees and Department Managers.')
      return
    }

    try {
      const response = await fetch(
        editingUserId ? `/api/users/${editingUserId}` : '/api/users',
        {
          method: editingUserId ? 'PUT' : 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: authHeader
          },
          body: JSON.stringify(payload)
        }
      )

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      setUserMessage(
        editingUserId
          ? 'User details updated successfully.'
          : 'User created successfully.'
      )
      resetUserForm()
      await loadUsers()
    } catch (err) {
      setUserError(err.message || 'Unable to save user.')
    }
  }

  async function changeUserStatus(user) {
    const newStatus = user.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'

    if (user.userId === currentUser?.userId && newStatus === 'INACTIVE') {
      setUserError('You cannot deactivate your own account while signed in.')
      return
    }

    const confirmed = window.confirm(
      `Are you sure you want to ${newStatus.toLowerCase()} ${user.fullName}'s account?`
    )
    if (!confirmed) return

    try {
      const response = await fetch(
        `/api/users/${user.userId}/status?status=${newStatus}`,
        {
          method: 'PATCH',
          headers: { Authorization: authHeader }
        }
      )

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      setUserMessage(`${user.fullName}'s account is now ${newStatus.toLowerCase()}.`)
      await loadUsers()
    } catch (err) {
      setUserError(err.message || 'Unable to update user status.')
    }
  }

  const filteredUsers = users.filter(user => {
    const term = userSearch.toLowerCase()
    const matchesSearch =
      String(user.userId).includes(term) ||
      (user.fullName || '').toLowerCase().includes(term) ||
      (user.email || '').toLowerCase().includes(term) ||
      (user.department || '').toLowerCase().includes(term)

    const matchesRole = userRoleFilter === 'ALL' || user.role === userRoleFilter
    const matchesStatus = userStatusFilter === 'ALL' || user.status === userStatusFilter

    return matchesSearch && matchesRole && matchesStatus
  })

  // HELP AND SUPPORT
  async function loadSupportQueries() {
    setSupportLoading(true)
    setSupportError('')
    try {
      const response = await fetch('/api/support-queries', {
        headers: { Authorization: authHeader }
      })
      if (response.status === 401) {
        handleLogout()
        return
      }
      if (!response.ok) throw new Error(await getErrorMessage(response))
      const data = await response.json()
      setSupportQueries(Array.isArray(data) ? data : [])
    } catch (err) {
      setSupportError(err.message || 'Unable to load support queries.')
    } finally {
      setSupportLoading(false)
    }
  }

  async function submitSupportQuery(e) {
    e.preventDefault()
    setSupportError('')
    setSupportMessage('')
    const payload = {
      subject: supportForm.subject.trim(),
      category: supportForm.category,
      description: supportForm.description.trim()
    }
    if (!payload.subject || !payload.category || !payload.description) {
      setSupportError('Please complete all fields.')
      return
    }
    setSupportSubmitting(true)
    try {
      const response = await fetch('/api/support-queries', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: authHeader
        },
        body: JSON.stringify(payload)
      })
      if (!response.ok) throw new Error(await getErrorMessage(response))
      setSupportForm(emptySupportForm)
      setSupportMessage('Your query has been submitted successfully.')
      await loadSupportQueries()
    } catch (err) {
      setSupportError(err.message || 'Unable to submit your query.')
    } finally {
      setSupportSubmitting(false)
    }
  }

  async function submitSupportResponse(query) {
    const form = supportResponseForms[query.queryId] || {
      adminResponse: query.adminResponse || '',
      status: query.status || 'OPEN'
    }
    if (form.status === 'RESOLVED' && !form.adminResponse.trim()) {
      setSupportError('Add a reply before marking this query as resolved.')
      return
    }
    setSupportError('')
    setSupportMessage('')
    setSupportSavingId(query.queryId)
    try {
      const response = await fetch(
        `/api/support-queries/${query.queryId}/response`,
        {
          method: 'PUT',
          headers: {
            'Content-Type': 'application/json',
            Authorization: authHeader
          },
          body: JSON.stringify({
            adminResponse: form.adminResponse.trim(),
            status: form.status
          })
        }
      )
      if (!response.ok) throw new Error(await getErrorMessage(response))
      setSupportMessage(`Changes to query #${query.queryId} were saved.`)
      setSelectedSupportQueryId(null)
      await loadSupportQueries()
    } catch (err) {
      setSupportError(err.message || 'Unable to save the query changes.')
    } finally {
      setSupportSavingId(null)
    }
  }

  function updateSupportResponseForm(queryId, field, value) {
    setSupportResponseForms(previous => ({
      ...previous,
      [queryId]: {
        ...(previous[queryId] || {}),
        [field]: value
      }
    }))
  }

  // APPROVAL MANAGEMENT
  async function submitApprovalDecision() {
    if (!decisionModal) return

    const { request, decision } = decisionModal
    setApprovalError('')
    setApprovalMessage('')

    if (decision === 'REJECTED' && !decisionComments.trim()) {
      setApprovalError('A rejection reason is required.')
      return
    }

    setDecisionSubmitting(true)

    try {
      const response = await fetch(
        `/api/approvals/${request.requestId}/decision`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: authHeader
          },
          body: JSON.stringify({
            decision,
            comments: decisionComments.trim()
          })
        }
      )

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      setApprovalMessage(
        `Request PR-${String(request.requestNumber).padStart(4, '0')} has been ${decision.toLowerCase()}.`
      )
      setDecisionModal(null)
      setDecisionComments('')
      setApprovalDetailsRequest(null)
      setSelectedApprovalRequest(null)
      setApprovalHistory([])
      await loadRequests()
    } catch (err) {
      setApprovalError(err.message || 'Unable to process the approval.')
    } finally {
      setDecisionSubmitting(false)
    }
  }

  async function loadApprovalHistory(request) {
    setApprovalError('')
    setApprovalHistory([])
    setSelectedApprovalRequest(request)

    try {
      const response = await fetch(
        `/api/approvals/${request.requestId}`,
        {
          headers: { Authorization: authHeader }
        }
      )

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      const data = await response.json()
      setApprovalHistory(Array.isArray(data) ? data : [])
    } catch (err) {
      setApprovalError(err.message || 'Unable to load approval history.')
    }
  }
  // EMPLOYEE REQUEST TRACKING
  async function loadTrackingDetails(request) {
    setTrackingRequest(request)
    setTrackingHistory([])
    setTrackingError('')
    setTrackingLoading(true)

    try {
      const response = await fetch(
        `/api/approvals/${request.requestId}`,
        {
          headers: { Authorization: authHeader }
        }
      )

      if (!response.ok) {
        throw new Error(await getErrorMessage(response))
      }

      const data = await response.json()
      setTrackingHistory(Array.isArray(data) ? data : [])

      const [poResponse, assignmentResponse] = await Promise.all([
        fetch('/api/purchase-orders', { headers: { Authorization: authHeader } }),
        fetch(`/api/requests/${request.requestId}/supplier-assignments`, { headers: { Authorization: authHeader } })
      ])
      let matchingPO = null
      if (poResponse.ok) {
        const orders = await poResponse.json()
        matchingPO = (Array.isArray(orders) ? orders : []).find(po => Number(po.requestId) === Number(request.requestId)) || null
      }
      setTrackingPO(matchingPO)
      if (assignmentResponse.ok) {
        const assignments = await assignmentResponse.json()
        const rows = Array.isArray(assignments) ? assignments : assignments ? [assignments] : []
        setTrackingAssignment(rows.find(row => row.active) || rows[0] || null)
      } else {
        setTrackingAssignment(null)
      }
      if (matchingPO) {
        const historyResponse = await fetch(`/api/purchase-orders/${matchingPO.purchaseOrderId}/history`, { headers: { Authorization: authHeader } })
        if (historyResponse.ok) {
          const history = await historyResponse.json()
          setTrackingPOHistory(Array.isArray(history) ? history : [])
        } else setTrackingPOHistory([])
      } else setTrackingPOHistory([])
    } catch (err) {
      setTrackingError(
        err.message || 'Unable to load request tracking information.'
      )
    } finally {
      setTrackingLoading(false)
    }
  }
  // Approval queues contain only requests pending at the signed-in
  // manager's stage. Completed decisions remain available in tracking.
  const approvalPageRequests = requests.filter(request => {
    if (currentUser?.role === 'ADMIN') return true
    if (request.status !== 'PENDING') return false

    if (currentUser?.role === 'DEPARTMENT_MANAGER') {
      return (
        request.approvalStage === 'DEPARTMENT_MANAGER' &&
        request.department?.toLowerCase() === currentUser.department?.toLowerCase()
      )
    }

    if (currentUser?.role === 'PROCUREMENT_MANAGER') {
      return request.approvalStage === 'PROCUREMENT_MANAGER'
    }

    return false
  })
  // LOGIN AND SIGNUP SCREEN
  if (!authHeader) {
    return (
      <div className="login-page">
        <div className="login-card">
          <div className="login-brand-icon">P</div>
          <h1>ProcurePro</h1>
          <p className="login-subtitle">SMART PROCUREMENT MANAGEMENT</p>

          {!showSignup ? (
            <>
              <h2>Welcome Back!</h2>
              <p className="login-description">
                Sign in to access your procurement dashboard.
              </p>

              {signupMessage && (
                <div className="success-message">
                  {signupMessage}
                </div>
              )}

              <form onSubmit={handleLogin}>
                <label>Email Address</label>
                <input
                  type="email"
                  placeholder="Enter your registered email"
                  value={email}
                  onChange={e => setEmail(e.target.value)}
                  required
                />

                <label>Password</label>
                <PasswordInput
                  placeholder="Enter your password"
                  value={password}
                  onChange={e => setPassword(e.target.value)}
                  required
                />

                {error && (
                  <div className="login-error">{error}</div>
                )}

                <button
                  className="login-button"
                  type="submit"
                  disabled={loading}
                >
                  {loading ? 'Signing in...' : 'Sign In'}
                </button>
              </form>

              <p className="login-description">
                Don't have an account?
              </p>

              <button
                type="button"
                className="view-button"
                onClick={() => {
                  setShowSignup(true)
                  setError('')
                  setSignupError('')
                  setSignupMessage('')
                }}
              >
                Create an Account
              </button>
            </>
          ) : (
            <>
              <h2>Create Account</h2>
              <div className="supplier-section-tabs signup-type-tabs">
                <button type="button" className={signupType === 'EMPLOYEE' ? 'active' : ''}
                  onClick={() => { setSignupType('EMPLOYEE'); setSignupError('') }}>Employee</button>
                <button type="button" className={signupType === 'SUPPLIER' ? 'active' : ''}
                  onClick={() => { setSignupType('SUPPLIER'); setSignupError('') }}>Supplier</button>
              </div>
              <p className="login-description">
                {signupType === 'EMPLOYEE'
                  ? 'Register as an employee to access ProcurePro.'
                  : 'Register your business to become a ProcurePro supplier.'}
              </p>
             
              <form onSubmit={signupType === 'EMPLOYEE' ? handleSignup : handleSupplierSignup}>
                {signupType === 'EMPLOYEE' ? (
                  <>
                    <div className="signup-field">
                      <label>Full Name</label>
                      <input type="text" placeholder="Enter your full name" value={signupForm.fullName}
                        onChange={e => setSignupForm({ ...signupForm, fullName: e.target.value })} required />
                    </div>

                    <div className="signup-field">
                      <label>Email Address</label>
                      <input type="email" placeholder="Enter your email" value={signupForm.email}
                        onChange={e => setSignupForm({ ...signupForm, email: e.target.value })} required />
                    </div>

                    <div className="signup-field">
                      <label>Department</label>
                      <input type="text" placeholder="e.g. IT, Finance, HR" value={signupForm.department}
                        onChange={e => setSignupForm({ ...signupForm, department: e.target.value })} required />
                    </div>

                    <div className="signup-field">
                      <label>Password</label>
                      <PasswordInput placeholder="At least 8 characters" minLength="8" value={signupForm.password}
                        onChange={e => setSignupForm({ ...signupForm, password: e.target.value })} required autoComplete="new-password" />
                    </div>

                    <div className="signup-field">
                      <label>Confirm Password</label>
                      <PasswordInput placeholder="Re-enter your password" minLength="8" value={signupForm.confirmPassword}
                        onChange={e => setSignupForm({ ...signupForm, confirmPassword: e.target.value })} required autoComplete="new-password" />
                    </div>

                    <p className="form-hint">Your account will be registered as an Employee and will wait for Admin approval.</p>
                  </>
                ) : (
                  <>
                    <div className="signup-field">
                      <label>Company / Supplier Name</label>
                      <input value={supplierSignupForm.supplierName} onChange={e => setSupplierSignupForm({ ...supplierSignupForm, supplierName: e.target.value })} required />
                    </div>

                    <div className="signup-field">
                      <label>Contact Person</label>
                      <input value={supplierSignupForm.contactPerson} onChange={e => setSupplierSignupForm({ ...supplierSignupForm, contactPerson: e.target.value })} required />
                    </div>

                    <div className="signup-field">
                      <label>Email Address</label>
                      <input type="email" value={supplierSignupForm.email} onChange={e => setSupplierSignupForm({ ...supplierSignupForm, email: e.target.value })} required />
                    </div>

                    <div className="signup-field">
                      <label>Phone Number</label>
                      <input type="tel" value={supplierSignupForm.phone} onChange={e => setSupplierSignupForm({ ...supplierSignupForm, phone: e.target.value })} required />
                    </div>

                    <div className="signup-field">
                      <label>Business Category</label>
                      <input value={supplierSignupForm.category} onChange={e => setSupplierSignupForm({ ...supplierSignupForm, category: e.target.value })} required />
                    </div>

                    <div className="signup-field">
                      <label>Business Address</label>
                      <input value={supplierSignupForm.address} onChange={e => setSupplierSignupForm({ ...supplierSignupForm, address: e.target.value })} required />
                    </div>

                    <div className="signup-field">
                      <label>Password</label>
                      <PasswordInput minLength="8" value={supplierSignupForm.password} onChange={e => setSupplierSignupForm({ ...supplierSignupForm, password: e.target.value })} required autoComplete="new-password" placeholder="At least 8 characters" />
                    </div>

                    <div className="signup-field">
                      <label>Confirm Password</label>
                      <PasswordInput minLength="8" value={supplierSignupForm.confirmPassword} onChange={e => setSupplierSignupForm({ ...supplierSignupForm, confirmPassword: e.target.value })} required autoComplete="new-password" placeholder="Re-enter your password" />
                    </div>

                    <p className="form-hint">Your account remains pending until Admin verifies your business.</p>
                  </>
                )}

                {signupError && <div className="login-error">{signupError}</div>}

                <button className="login-button" type="submit" disabled={signupLoading}>
                  {signupLoading ? 'Submitting...' : signupType === 'EMPLOYEE' ? 'Sign Up' : 'Submit Supplier Application'}
                </button>
              </form>
              <p className="login-description">
                Already have an account?
              </p>

              <button
                type="button"
                className="view-button"
                onClick={() => {
                  setShowSignup(false)
                  setSignupError('')
                }}
              >
                Back to Sign In
              </button>
            </>
          )}

          <p className="login-footer">
            Secure access for authorised users
          </p>
        </div>
      </div>
    )
  }
  // MAIN APPLICATION
  return (
    <div className="app-container">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-icon">P</div>
          <div>
            <h2>ProcurePro</h2>
            <span>SMART PROCUREMENT</span>
          </div>
        </div>

        <div className="menu-label">MAIN MENU</div>

        <nav className="navigation">
          {menuItems.map(item => (
            <button
              key={item.name}
              className={`nav-item ${
                item.name === 'Create Request'
                  ? activePage === 'Purchase Requests' && showForm && !editingId
                    ? 'active'
                    : ''
                  : activePage === item.name
                    ? 'active'
                    : ''
              }`}
              onClick={() => {
                if (item.name === 'Create Request') {
                  setActivePage('Purchase Requests')
                  resetForm()
                  setShowForm(true)
                  setMessage('')
                  setSelectedRequest(null)
                  return
                }

                setActivePage(item.name)
                setMessage('')
                setFormError('')
                setSelectedRequest(null)

                if (item.name === 'Purchase Requests') {
                  loadRequests()
                }
                if (item.name === 'Purchase Orders') {
                  setPoMessage('')
                  setPoError('')
                  setSelectedPO(null)
                  setPoHistory([])
                  loadPurchaseOrders()
                }
                if (item.name === 'Track Requests') {
                  setTrackingRequest(null)
                  setTrackingHistory([])
                  setTrackingPO(null)
                  setTrackingPOHistory([])
                  setTrackingAssignment(null)
                  setTrackingError('')
                  loadRequests()
                }
                if (item.name === 'Approvals') {
                  setApprovalMessage('')
                  setApprovalError('')
                  setSelectedApprovalRequest(null)
                  setApprovalHistory([])
                  loadRequests()
                }
                if (item.name === 'Suppliers') {
                  resetSupplierForm()
                  setSupplierMessage('')
                  setSelectedSupplier(null)
                  loadSuppliers()
                }

                if (item.name === 'User Management') {
                  resetUserForm()
                  setUserMessage('')
                  setUserError('')
                  loadUsers()
                }
                if (item.name === 'Help') {
                  setSupportMessage('')
                  setSupportError('')
                  setSupportForm(emptySupportForm)
                  loadSupportQueries()
                }
              }}
            >
              <span className="nav-icon">{item.icon}</span>
              {item.label || item.name}
            </button>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="profile-avatar">
            {email.charAt(0).toUpperCase()}
          </div>
          <div className="profile-info">
            <strong>{currentUser?.fullName || 'Logged In'}</strong>
            <span>{currentUser?.role || 'User'}</span>
            <span>{currentUser?.email || email}</span>
          </div>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div>
            <h3>{activePage}</h3>
            <p>ProcurePro / {activePage}</p>
          </div>
          <div className="topbar-right">
            <div className="notification-wrap">
              <button
                type="button"
                className={`notification-bell ${showNotificationPanel ? 'is-open' : ''}`}
                aria-label={`Notifications${actionRequired.length ? `, ${actionRequired.length} pending actions` : ''}${unreadNotificationCount ? `, ${unreadNotificationCount} unread` : ''}`}
                aria-expanded={showNotificationPanel}
                onClick={() => {
                  const nextOpen = !showNotificationPanel
                  setShowNotificationPanel(nextOpen)

                  if (nextOpen) loadNotifications(true)
                }}
              >
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M10 21h4" />
                </svg>

                {(actionRequired.length > 0 || unreadNotificationCount > 0) && (
                  <span className="notification-count">
                    {(actionRequired.length || unreadNotificationCount) > 99
                      ? '99+'
                      : (actionRequired.length || unreadNotificationCount)}
                  </span>
                )}
              </button>

              {showNotificationPanel && (
                <>
                  <button
                    className="notification-backdrop"
                    aria-label="Close notifications"
                    onClick={() => setShowNotificationPanel(false)}
                  />

                  <div className="notification-panel">
                    <div className="notification-panel-header">
                      <div>
                        <strong>Notifications</strong>
                        <span>
                          {unreadNotificationCount
                            ? `${unreadNotificationCount} unread`
                            : 'You are all caught up'}
                        </span>
                      </div>

                      <button
                        type="button"
                        className="notification-mark-all"
                        onClick={markAllNotificationsAsRead}
                        disabled={unreadNotificationCount === 0}
                      >
                        Mark all read
                      </button>
                    </div>

                    <div className="notification-view-tabs" role="tablist" aria-label="Notification views">
                      <button type="button" role="tab" aria-selected={notificationView === 'RECENT'} className={notificationView === 'RECENT' ? 'active' : ''} onClick={() => setNotificationView('RECENT')}>
                        Recent
                      </button>
                      <button type="button" role="tab" aria-selected={notificationView === 'ACTIONS'} className={notificationView === 'ACTIONS' ? 'active' : ''} onClick={() => setNotificationView('ACTIONS')}>
                        Action required <span>{actionRequired.length}</span>
                      </button>
                    </div>

                    {notificationError && (
                      <p className="notification-error">
                        {notificationError}
                      </p>
                    )}

                    {notificationLoading ? (
                      <div className="notification-empty">Loading notifications…</div>
                    ) : notificationView === 'ACTIONS' ? (
                      actionRequired.length === 0 ? (
                        <div className="notification-empty">
                          <span className="notification-empty-icon">✓</span>
                          <strong>No pending actions</strong>
                          <span>You're all caught up. Unresolved tasks will stay here until their workflow is completed.</span>
                        </div>
                      ) : (
                        <div className="notification-list">
                          {actionRequired.map(action => (
                            <button type="button" key={action.actionKey} className="notification-item notification-action-item" onClick={() => openRequiredAction(action)}>
                              <span className="notification-action-marker" />
                              <span className="notification-item-content">
                                <strong>{action.title}</strong>
                                <span>{action.message}</span>
                                <small>{action.status} · {action.ageDays === 0 ? 'Today' : `${action.ageDays} day${action.ageDays === 1 ? '' : 's'} open`}</small>
                              </span>
                              <span className="notification-action-arrow">›</span>
                            </button>
                          ))}
                        </div>
                      )
                    ) : notifications.length === 0 ? (
                      <div className="notification-empty">
                        <span className="notification-empty-icon">♧</span>
                        <strong>No recent notifications</strong>
                        <span>New procurement updates will appear here.</span>
                      </div>
                    ) : (
                      <div className="notification-list">
                        {notifications.map(notification => (
                          <button type="button" key={notification.notificationId} className={`notification-item ${notification.unread ? 'unread' : ''}`} onClick={() => openNotification(notification)}>
                            <span className="notification-item-dot" />
                            <span className="notification-item-content">
                              <strong>{notification.title}</strong>
                              <span>{notification.message}</span>
                              <small>{formatNotificationTime(notification.createdAt)}</small>
                            </span>
                          </button>
                        ))}
                      </div>
                    )}
                  </div>
                </>
              )}
            </div>

            <span className="system-status">
              <span className="status-dot"></span>
              Connected
            </span>

            <button className="logout-button" onClick={handleLogout}>
              Logout
            </button>
          </div>
        </header>

        <section className="page-content">
          {currentUser?.role === 'SUPPLIER' ? (
            <SupplierPortal authHeader={authHeader} currentUser={currentUser} activePage={activePage} setActivePage={setActivePage} />
          ) : (
            <>

          {/* DASHBOARD */}
          {activePage === 'Dashboard' && (
            <>
              <div className="welcome-section">
                <div>
                  <h1>Welcome to ProcurePro</h1>
                  <p>Overview of your procurement activities.</p>
                </div>

                <button className="refresh-button" onClick={loadRequests}>
                  Refresh Data
                </button>
              </div>

              <div className="stats-grid">
                <div className="stat-card">
                  <div className="stat-top">
                    <span>Total Requests</span>
                    <span className="stat-icon purple">▤</span>
                  </div>
                  <h2>{requests.length}</h2>
                  <p>All purchase requests</p>
                </div>

                <div className="stat-card">
                  <div className="stat-top">
                    <span>Pending Requests</span>
                    <span className="stat-icon orange">◷</span>
                  </div>
                  <h2>{pending}</h2>
                  <p>Awaiting approval</p>
                </div>

                <div className="stat-card">
                  <div className="stat-top">
                    <span>Approved Requests</span>
                    <span className="stat-icon green">✓</span>
                  </div>
                  <h2>{approved}</h2>
                  <p>Successfully approved</p>
                </div>

                <div className="stat-card">
                  <div className="stat-top">
                    <span>Rejected Requests</span>
                    <span className="stat-icon red">×</span>
                  </div>
                  <h2>{rejected}</h2>
                  <p>Requests not approved</p>
                </div>
              </div>

              {['ADMIN', 'PROCUREMENT_MANAGER'].includes(currentUser?.role) && (
                <BudgetPanel authHeader={authHeader} role={currentUser.role} />
              )}

              <div className="content-card">
                <div className="card-heading">
                  <div>
                    <h3>Recent Purchase Requests</h3>
                    <p>Latest records from your backend</p>
                  </div>

                  <button
                    className="view-button"
                    onClick={() => {
                      setActivePage('Purchase Requests')
                      loadRequests()
                    }}
                  >
                    View All →
                  </button>
                </div>

                {requests.length === 0 ? (
                  <div className="empty-state">
                    <div className="empty-icon">▤</div>
                    <h3>No purchase requests yet</h3>
                    <p>Your purchase requests will appear here.</p>
                  </div>
                ) : (
                  <div className="table-wrapper">
                    <table className="request-table">
                      <thead>
                        <tr>
                          <th>Request Number</th>
                          <th>Requester</th>
                          <th>Department</th>
                          <th>Item</th>
                          <th>Quantity</th>
                          <th>Status</th>
                        </tr>
                      </thead>

                      <tbody>
                        {requests.slice(0, 5).map(request => (
                          <tr key={request.requestId}>
                            <td>PR-{String(request.requestNumber).padStart(4, '0')}</td>
                            <td>{request.requesterName}</td>
                            <td>{request.department}</td>
                            <td>{request.itemName}</td>
                            <td>{request.quantity}</td>
                            <td>{request.status}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </>
          )}
          {/* ANALYTICS AND REPORTING */}
          {activePage === 'Analytics' &&
            ['ADMIN', 'PROCUREMENT_MANAGER'].includes(currentUser?.role) && (
              <AnalyticsPage authHeader={authHeader} />
            )}
          {/* PURCHASE REQUESTS */}
          {activePage === 'Purchase Requests' && (
            <>
              <div className="welcome-section">
                <div>
                  <h1>Purchase Requests</h1>
                  <p>Create and manage procurement requests.</p>
                </div>

                {(currentUser?.role === 'EMPLOYEE' ||
                  currentUser?.role === 'DEPARTMENT_MANAGER') && (
                  <button
                    className="primary-button"
                    onClick={() => {
                      resetForm()
                      setShowForm(true)
                      setMessage('')
                    }}
                  >
                    + New Request
                  </button>
                )}
              </div>

              {message && (
                <div className="success-message">{message}</div>
              )}

              {showForm && (
                <div className="content-card request-form-card">
                  <div className="card-heading">
                    <div>
                      <h3>
                        {editingId
                          ? 'Edit Purchase Request'
                          : 'Create Purchase Request'}
                      </h3>
                      <p>Enter the purchase request information below.</p>
                    </div>

                    <button className="view-button" onClick={resetForm}>
                      Cancel
                    </button>
                  </div>

                  <form className="request-form" onSubmit={handleSubmit}>
                    <div className="form-grid">
                      <div className="form-field">
                        <label>Requester Name *</label>
                        <input
                          name="requesterName"
                          value={form.requesterName}
                          readOnly
                          required
                        />
                      </div>

                      <div className="form-field">
                        <label>Department *</label>
                        <input
                          name="department"
                          value={form.department}
                          readOnly
                          required
                        />
                      </div>

                      <div className="form-field">
                        <label>Item Name *</label>
                        <input
                          name="itemName"
                          value={form.itemName}
                          onChange={handleFormChange}
                          required
                        />
                      </div>

                      <div className="form-field">
                        <label>Category *</label>
                        <input
                          name="category"
                          value={form.category}
                          onChange={handleFormChange}
                          required
                        />
                      </div>

                      <div className="form-field">
                        <label>Quantity *</label>
                        <input
                          type="number"
                          name="quantity"
                          min="1"
                          step="1"
                          value={form.quantity}
                          onChange={handleFormChange}
                          required
                        />
                      </div>

                      <div className="form-field">
                        <label>Estimated Price per Unit *</label>
                        <input
                          type="number"
                          name="estimatedPrice"
                          min="0.01"
                          step="0.01"
                          value={form.estimatedPrice}
                          onChange={handleFormChange}
                          required
                        />
                      </div>
                    </div>

                    <div className="form-field">
                      <label>Required Delivery Date *</label>
                      <input
                        type="date"
                        name="requiredDeliveryDate"
                        min={getTodayDateString()}
                        value={form.requiredDeliveryDate || ''}
                        onChange={handleFormChange}
                        required
                      />
                      <small className="field-hint">Enter the latest date by which the items must arrive.</small>
                    </div>

                    <div className="form-field">
                      <label>Justification *</label>
                      <textarea
                        name="justification"
                        rows="4"
                        value={form.justification}
                        onChange={handleFormChange}
                        required
                      />
                    </div>

                    {form.quantity > 0 && form.estimatedPrice > 0 && (
                      <p className="total-preview">
                        Estimated Total: ₹
                        {(
                          Number(form.quantity) *
                          Number(form.estimatedPrice)
                        ).toFixed(2)}
                      </p>
                    )}

                    {formError && (
                      <div className="login-error">{formError}</div>
                    )}

                    <button className="primary-button" type="submit">
                      {editingId ? 'Update Request' : 'Submit Request'}
                    </button>
                  </form>
                </div>
              )}

              {selectedRequest && (
                <div className="content-card details-card">
                  <div className="card-heading">
                    <h3>Request Details — PR-{String(selectedRequest.requestNumber).padStart(4, '0')}</h3>
                    <button
                      className="view-button"
                      onClick={() => setSelectedRequest(null)}
                    >
                      Close
                    </button>
                  </div>

                  <div className="details-grid">
                    <p><strong>Requester:</strong> {selectedRequest.requesterName}</p>
                    <p><strong>Email:</strong> {selectedRequest.requesterEmail}</p>
                    <p><strong>Department:</strong> {selectedRequest.department}</p>
                    <p><strong>Item:</strong> {selectedRequest.itemName}</p>
                    <p><strong>Category:</strong> {selectedRequest.category}</p>
                    <p><strong>Quantity:</strong> {selectedRequest.quantity}</p>
                    <p><strong>Unit Price:</strong> ₹{selectedRequest.estimatedPrice}</p>
                    <p><strong>Required Delivery Date:</strong> {selectedRequest.requiredDeliveryDate || 'Not specified'}</p>
                    {selectedRequest.sourcingStatus === 'REVIEW_REQUIRED' && <p><strong>Sourcing:</strong> Procurement Manager review required</p>}
                    <p>
                      <strong>Total Price:</strong> ₹
                      {(
                        Number(selectedRequest.quantity) *
                        Number(selectedRequest.estimatedPrice)
                      ).toFixed(2)}
                    </p>
                    <p><strong>Status:</strong> {selectedRequest.status}</p>
                    <p><strong>Approval Stage:</strong> {selectedRequest.approvalStage}</p>
                    <p className="detail-justification">
                      <strong>Justification:</strong> {selectedRequest.justification}
                    </p>
                  </div>
                </div>
              )}

              {assignmentRequest && currentUser?.role === 'PROCUREMENT_MANAGER' && (
                <div className="content-card assignment-card">
                  <div className="card-heading">
                    <div>
                      <h3>Supplier Assignment — Request PR-{String(assignmentRequest.requestNumber).padStart(4, '0')}</h3>
                      <p>{assignmentRequest.itemName} · {assignmentRequest.department} · {assignmentRequest.status}</p>
                    </div>
                    <button className="view-button" onClick={() => { setAssignmentRequest(null); setAssignmentHistory([]); setAssignmentError(''); setAssignmentMessage('') }}>Close</button>
                  </div>
                  {assignmentMessage && <div className="success-message">{assignmentMessage}</div>}
                  {assignmentError && <div className="login-error">{assignmentError}</div>}
                  {assignmentLoading ? <div className="empty-state"><p>Loading assignment details...</p></div> : (
                    <>
                      {currentAssignment ? (
                        <div className="assignment-current">
                          <strong>Currently assigned supplier</strong>
                          <p>{currentAssignment.supplierName} · {currentAssignment.supplierEmail || ''}</p>
                          <small>Assigned by {currentAssignment.assignedByName || currentAssignment.assignedByEmail || 'Procurement Manager'} on {currentAssignment.assignedAt ? new Date(currentAssignment.assignedAt).toLocaleString() : '—'}</small>
                        </div>
                      ) : (
                        <p className="assignment-hint">No supplier has been assigned yet. Select an active supplier below.</p>
                      )}
                      {!currentAssignment && (
                        <form className="assignment-form" onSubmit={submitSupplierAssignment}>
                          <div className="form-field">
                            <label>Select Active Supplier *</label>
                            <select value={assignmentSupplierId} onChange={e => setAssignmentSupplierId(e.target.value)} required>
                              <option value="">Choose a supplier</option>
                              {suppliers.filter(supplier => supplier.status === 'ACTIVE').map(supplier => (
                                <option key={supplier.supplierId} value={supplier.supplierId}>{supplier.supplierName} — {supplier.category}</option>
                              ))}
                            </select>
                          </div>
                          <button className="primary-button" type="submit" disabled={assignmentSaving || suppliers.filter(s => s.status === 'ACTIVE').length === 0}>
                            {assignmentSaving ? 'Assigning...' : 'Confirm Supplier Assignment'}
                          </button>
                          {suppliers.filter(s => s.status === 'ACTIVE').length === 0 && <p className="assignment-hint">No active suppliers are available. Contact Admin to add or activate a supplier.</p>}
                        </form>
                      )}
                      {currentAssignment && (
                        <div className="po-generate-panel">
                          <div>
                            <strong>Supplier assignment completed</strong>
                            <p>The selected supplier and purchase order details will appear in the Purchase Orders workspace.</p>
                          </div>
                          {purchaseOrders.some(po => Number(po.requestId) === Number(assignmentRequest.requestId)) ? (
                            <button className="primary-button" type="button" onClick={async () => {
                              const existingPO = purchaseOrders.find(po => Number(po.requestId) === Number(assignmentRequest.requestId))
                              setActivePage('Purchase Orders')
                              setPoMessage('')
                              setPoError('')
                              await loadPOHistory(existingPO)
                              await loadPurchaseOrders()
                            }}>View Existing Purchase Order</button>
                          ) : (
                            <button className="primary-button" type="button" onClick={() => {
                              setPoDraftRequest(assignmentRequest)
                              setPoDraftAssignment(currentAssignment)
                              setActivePage('Purchase Orders')
                              setPoMessage('')
                              setPoError('')
                              loadPurchaseOrders()
                            }}>Continue to Purchase Order</button>
                          )}
                        </div>
                      )}
                      {assignmentHistory.length > 0 && (
                        <div className="assignment-history">
                          <strong>Assignment History</strong>
                          {assignmentHistory.map(item => (
                            <div className="assignment-history-row" key={item.assignmentId}>
                              <span>{item.supplierName}</span>
                              <span>{item.active ? 'Active' : 'Inactive'}</span>
                              <small>{item.assignedAt ? new Date(item.assignedAt).toLocaleString() : '—'}</small>
                            </div>
                          ))}
                        </div>
                      )}
                    </>
                  )}
                </div>
              )}

              <div className="content-card">
                <div className="card-heading">
                  <div>
                    <h3>All Purchase Requests</h3>
                    <p>{filteredRequests.length} request(s) found</p>
                  </div>

                  <button className="refresh-button" onClick={loadRequests}>
                    Refresh
                  </button>
                </div>

                {formError && !showForm && (
                  <div className="login-error">{formError}</div>
                )}

                <div className={`request-filters ${currentUser?.role === 'DEPARTMENT_MANAGER' || currentUser?.role === 'EMPLOYEE' ? 'request-filters-scoped' : ''}`}>
                  <input
                    placeholder={currentUser?.role === 'DEPARTMENT_MANAGER' ? 'Search by ID, requester or item...' : currentUser?.role === 'EMPLOYEE' ? 'Search your requests by ID or item...' : 'Search by ID, requester, item or department...'}
                    value={search}
                    onChange={e => setSearch(e.target.value)}
                  />

                  <select
                    value={statusFilter}
                    onChange={e => setStatusFilter(e.target.value)}
                  >
                    <option value="ALL">All Statuses</option>
                    <option value="PENDING">Pending</option>
                    <option value="APPROVED">Approved</option>
                    <option value="REJECTED">Rejected</option>
                  </select>

                  {(currentUser?.role === 'ADMIN' ||
                    currentUser?.role === 'PROCUREMENT_MANAGER') && (
                    <select
                      value={departmentFilter}
                      onChange={e => setDepartmentFilter(e.target.value)}
                    >
                      <option value="ALL">All Departments</option>
                      {departments.map(dept => (
                        <option key={dept} value={dept}>{dept}</option>
                      ))}
                    </select>
                  )}

                  <select
                    value={sort}
                    onChange={e => setSort(e.target.value)}
                  >
                    <option value="newest">Newest First</option>
                    <option value="oldest">Oldest First</option>
                    <option value="quantityAsc">Quantity: Low to High</option>
                    <option value="quantityDesc">Quantity: High to Low</option>
                    <option value="priceAsc">Unit Price: Low to High</option>
                    <option value="priceDesc">Unit Price: High to Low</option>
                  </select>
                </div>

                <div className="table-wrapper">
                  <table className="request-table">
                    <thead>
                      <tr>
                        <th>Request Number</th>
                        <th>Requester</th>
                        <th>Department</th>
                        <th>Item</th>
                        <th>Quantity</th>
                        <th>Unit Price</th>
                        <th>Required By</th>
                        <th>Sourcing</th>
                        <th>Status</th>
                        <th>Actions</th>
                      </tr>
                    </thead>

                    <tbody>
                      {filteredRequests.map(request => (
                        <tr key={request.requestId}>
                          <td>PR-{String(request.requestNumber).padStart(4, '0')}</td>
                          <td>{request.requesterName}</td>
                          <td>{request.department}</td>
                          <td>{request.itemName}</td>
                          <td>{request.quantity}</td>
                          <td>₹{request.estimatedPrice}</td>
                          <td>{request.requiredDeliveryDate || '—'}</td>
                          <td>{request.sourcingStatus === 'REVIEW_REQUIRED' ? <span className="request-status pending">Review Required</span> : request.sourcingStatus === 'AUTO_ASSIGNED' ? <span className="request-status approved">Supplier selected</span> : <span className="request-status pending">{request.sourcingStatus === 'AWAITING_APPROVAL' ? 'Awaiting approval' : request.sourcingStatus || 'Awaiting approval'}</span>}</td>
                          <td>
                            <span
                              className={`request-status ${
                                (request.status || '').toLowerCase()
                              }`}
                            >
                              {request.status}
                            </span>
                          </td>
                          <td>
                            <div className="table-actions">
                              <button
                                onClick={() => setSelectedRequest(request)}
                              >
                                View
                              </button>

                              {currentUser?.role === 'PROCUREMENT_MANAGER' &&
                                request.status === 'APPROVED' &&
                                request.approvalStage === 'COMPLETED' &&
                                request.sourcingStatus !== 'AUTO_ASSIGNED' &&
                                !purchaseOrders.some(po => Number(po.requestId) === Number(request.requestId)) && ( 
                                  <button onClick={() => { loadSuppliers(); loadPurchaseOrders(); loadAssignmentHistory(request) }}>
                                    Assign Supplier
                                  </button>
                                )}

                              {request.status === 'PENDING' &&
                                request.approvalStage === 'DEPARTMENT_MANAGER' &&
                                (request.requesterEmail?.toLowerCase() ===
                                  currentUser?.email?.toLowerCase()) && (
                                  <button onClick={() => startEdit(request)}>
                                    Edit
                                  </button>
                                )}
                            </div>
                          </td>
                        </tr>
                      ))}

                      {filteredRequests.length === 0 && (
                        <tr>
                          <td colSpan="8" className="no-records">
                            No matching purchase requests found.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </>
          )}

          {/* SUPPLIERS */}
          {activePage === 'Suppliers' && (
            <>
              <div className="welcome-section">
                <div>
                  <h1>Supplier Management</h1>
                  <p>{currentUser?.role === 'ADMIN' ? 'Review supplier applications and manage approved supplier records.' : 'Compare active suppliers, product ratings and procurement performance.'}</p>
                </div>


              </div>

              {currentUser?.role === 'PROCUREMENT_MANAGER' && (
                <div className="content-card supplier-performance-card">
                  <div className="card-heading">
                    <div>
                      <h3>Supplier Performance & Product Reviews</h3>
                      <p>Verified ratings from completed purchase orders. Suppliers without reviews are shown as not yet rated.</p>
                    </div>
                    <button className="refresh-button" onClick={loadSuppliers}>Refresh</button>
                  </div>
                  {supplierPerformanceError && <div className="login-error">{supplierPerformanceError}</div>}                
                  <div className="table-wrapper">
                  <table className="request-table">
                    <thead>
                      <tr>
                        <th>Supplier</th>
                        <th>Total Reviews</th>
                        <th>Overall Rating</th>
                        <th>Action</th>
                      </tr>
                    </thead>

                    <tbody>
                      {supplierPerformance.map(item => (
                        <tr key={item.supplierId}>
                          <td>{item.supplierName}</td>

                          <td>{item.reviewCount}</td>

                          <td>
                            {item.reviewCount
                              ? `★ ${Number(item.averageRating).toFixed(2)} / 5`
                              : 'Not yet rated'}
                          </td>

                          <td>
                            <button
                              type="button"
                              className="review-history-button"
                              onClick={() => loadSupplierReviewHistory(item)}
                            >
                              View Review History
                            </button>
                          </td>
                        </tr>
                      ))}

                      {supplierPerformance.length === 0 && (
                        <tr>
                          <td colSpan="4" className="no-records">
                            No supplier performance records available.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
                </div>
              )}
              {selectedReviewSupplier && (
                <div
                  className="review-history-overlay"
                  onClick={() => setSelectedReviewSupplier(null)}
                >
                  <div
                    className="review-history-modal"
                    onClick={e => e.stopPropagation()}
                  >
                    <div className="review-history-header">
                      <div>
                        <h2>Review History</h2>
                        <p>{selectedReviewSupplier.supplierName}</p>
                      </div>

                      <button
                        type="button"
                        className="review-history-close"
                        onClick={() => setSelectedReviewSupplier(null)}
                      >
                        ×
                      </button>
                    </div>

                    {reviewHistoryLoading && (
                      <p className="no-records">Loading review history...</p>
                    )}

                    {reviewHistoryError && (
                      <div className="login-error">{reviewHistoryError}</div>
                    )}

                    {!reviewHistoryLoading &&
                      !reviewHistoryError &&
                      supplierReviewHistory.length === 0 && (
                        <p className="no-records">
                          No reviews have been submitted for this supplier yet.
                        </p>
                      )}

                    {!reviewHistoryLoading &&
                      supplierReviewHistory.length > 0 && (
                        <div className="review-history-list">
                          {supplierReviewHistory.map(review => (
                            <div className="review-history-item" key={review.reviewId}>
                              <div className="review-history-item-top">
                                <div>
                                  <h4>{review.productName}</h4>
                                  <p>PO: {review.poNumber || '—'}</p>
                                </div>

                                <span className="review-history-rating">
                                  ★ {review.rating}/5
                                </span>
                              </div>

                              <p>
                                <strong>Reviewer:</strong> {review.reviewerName || '—'}
                              </p>

                              <p>
                                <strong>Date:</strong>{' '}
                                {review.createdAt
                                  ? new Date(review.createdAt).toLocaleDateString('en-IN')
                                  : '—'}
                              </p>

                              {review.comments && (
                                <p className="review-history-comments">
                                  {review.comments}
                                </p>
                              )}
                            </div>
                          ))}
                        </div>
                      )}
                  </div>
                </div>
              )}
              {supplierMessage && (
                <div className="success-message">{supplierMessage}</div>
              )}

              {supplierError && !showSupplierForm && (
                <div className="login-error">{supplierError}</div>
              )}

              {currentUser?.role === 'ADMIN' && (
                <div className="supplier-section-tabs">
                  <button type="button" className={supplierSection === 'ALL' ? 'active' : ''}
                    onClick={() => { setSupplierSection('ALL'); setSupplierApplicationError(''); setSupplierApplicationMessage('') }}>
                    All Suppliers
                  </button>
                  <button type="button" className={supplierSection === 'APPLICATIONS' ? 'active' : ''}
                    onClick={() => { setSupplierSection('APPLICATIONS'); setSupplierApplicationMessage(''); loadSupplierApplications() }}>
                    Applications {supplierApplications.length > 0 && <span className="supplier-tab-count">{supplierApplications.length}</span>}
                  </button>
                </div>
              )}

              {(currentUser?.role !== 'ADMIN' || supplierSection === 'ALL') && <>

              <div className="stats-grid">
                <div className="stat-card">
                  <div className="stat-top">
                    <span>Total Suppliers</span>
                    <span className="stat-icon purple">♧</span>
                  </div>
                  <h2>{suppliers.length}</h2>
                  <p>Registered suppliers</p>
                </div>

                <div className="stat-card">
                  <div className="stat-top">
                    <span>Active Suppliers</span>
                    <span className="stat-icon green">✓</span>
                  </div>
                  <h2>
                    {suppliers.filter(s => s.status === 'ACTIVE').length}
                  </h2>
                  <p>Currently active</p>
                </div>

                <div className="stat-card">
                  <div className="stat-top">
                    <span>Inactive Suppliers</span>
                    <span className="stat-icon red">×</span>
                  </div>
                  <h2>
                    {suppliers.filter(s => s.status === 'INACTIVE').length}
                  </h2>
                  <p>Currently inactive</p>
                </div>
              </div>

              {selectedSupplier && (
                <div className="content-card details-card">
                  <div className="card-heading">
                    <h3>
                      Supplier Details — #{selectedSupplier.supplierId}
                    </h3>

                    <button
                      className="view-button"
                      onClick={() => setSelectedSupplier(null)}
                    >
                      Close
                    </button>
                  </div>

                  <div className="details-grid">
                    <p><strong>Supplier:</strong> {selectedSupplier.supplierName}</p>
                    <p><strong>Contact Person:</strong> {selectedSupplier.contactPerson}</p>
                    <p><strong>Email:</strong> {selectedSupplier.email}</p>
                    <p><strong>Phone:</strong> {selectedSupplier.phone}</p>
                    <p><strong>Category:</strong> {selectedSupplier.category}</p>
                    <p><strong>Address:</strong> {selectedSupplier.address}</p>
                    <p><strong>Status:</strong> {selectedSupplier.status}</p>
                    <p><strong>Created:</strong> {selectedSupplier.createdAt}</p>
                  </div>
                </div>
              )}

              <div className="content-card">
                <div className="card-heading">
                  <div>
                    <h3>All Suppliers</h3>
                    <p>{filteredSuppliers.length} supplier(s) found</p>
                  </div>

                  <button className="refresh-button" onClick={loadSuppliers}>
                    Refresh
                  </button>
                </div>

                <div className="request-filters">
                  <input
                    placeholder="Search by name, email, category or ID..."
                    value={supplierSearch}
                    onChange={e => setSupplierSearch(e.target.value)}
                  />

                  <select
                    value={supplierStatusFilter}
                    onChange={e => setSupplierStatusFilter(e.target.value)}
                  >
                    <option value="ALL">All Statuses</option>
                    <option value="ACTIVE">Active</option>
                    <option value="INACTIVE">Inactive</option>
                  </select>
                </div>

                <div className="table-wrapper">
                  <table className="request-table">
                    <thead>
                      <tr>
                        <th>Supplier ID</th>
                        <th>Supplier Name</th>
                        <th>Contact Person</th>
                        <th>Email</th>
                        <th>Phone</th>
                        <th>Category</th>
                        <th>Status</th>
                        <th>Actions</th>
                      </tr>
                    </thead>

                    <tbody>
                      {filteredSuppliers.map(supplier => (
                        <tr key={supplier.supplierId}>
                          <td>#{supplier.supplierId}</td>
                          <td>{supplier.supplierName}</td>
                          <td>{supplier.contactPerson}</td>
                          <td>{supplier.email}</td>
                          <td>{supplier.phone}</td>
                          <td>{supplier.category}</td>
                          <td>
                            <span
                              className={`request-status ${
                                supplier.status === 'ACTIVE'
                                  ? 'approved'
                                  : 'rejected'
                              }`}
                            >
                              {supplier.status}
                            </span>
                          </td>
                          <td>
                            <div className="table-actions">
                              <button
                                onClick={() => setSelectedSupplier(supplier)}
                              >
                                View
                              </button>

                              {currentUser?.role === 'ADMIN' && (
                                <>
                                  {['ACTIVE', 'INACTIVE'].includes(supplier.status) && (
                                    <button onClick={() => changeSupplierStatus(supplier)}>
                                      {supplier.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                                    </button>
                                  )}
                                </>
                              )}
                            </div>
                          </td>
                        </tr>
                      ))}

                      {filteredSuppliers.length === 0 && (
                        <tr>
                          <td colSpan="8" className="no-records">
                            No matching suppliers found.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
              </>}

              {currentUser?.role === 'ADMIN' && supplierSection === 'APPLICATIONS' && (
                <div className="content-card">
                  <div className="card-heading">
                    <div><h3>Supplier Applications</h3><p>Review and verify newly registered suppliers.</p></div>
                    <button className="refresh-button" onClick={loadSupplierApplications} disabled={supplierApplicationsLoading}>
                      {supplierApplicationsLoading ? 'Loading...' : 'Refresh'}
                    </button>
                  </div>
                  {supplierApplicationMessage && <div className="success-message">{supplierApplicationMessage}</div>}
                  {supplierApplicationError && <div className="login-error">{supplierApplicationError}</div>}
                  {supplierApplicationsLoading ? <p className="no-records">Loading applications...</p> :
                    supplierApplications.length === 0 ? <p className="no-records">No pending supplier applications.</p> : (
                      <div className="table-wrapper">
                        <table className="request-table">
                          <thead><tr><th>Request Number</th><th>Supplier</th><th>Contact Person</th><th>Email</th><th>Phone</th><th>Category</th><th>Address</th><th>Actions</th></tr></thead>
                          <tbody>{supplierApplications.map(application => (
                            <tr key={application.supplierId}>
                              <td>#{application.supplierId}</td><td>{application.supplierName}</td><td>{application.contactPerson}</td>
                              <td>{application.email}</td><td>{application.phone}</td><td>{application.category}</td><td>{application.address}</td>
                              <td><div className="table-actions">
                                <button disabled={supplierVerificationSaving} onClick={() => verifySupplierApplication(application.supplierId, 'APPROVE')}>Approve</button>
                                <button disabled={supplierVerificationSaving} onClick={() => { setRejectingSupplier(application); setSupplierRejectionReason(''); setSupplierApplicationError('') }}>Reject</button>
                              </div></td>
                            </tr>
                          ))}</tbody>
                        </table>
                      </div>
                    )}
                </div>
              )}

              {rejectingSupplier && currentUser?.role === 'ADMIN' && (
                <div className="supplier-rejection-backdrop">
                  <div className="content-card supplier-rejection-modal">
                    <div className="card-heading"><div><h3>Reject Supplier Application</h3><p>{rejectingSupplier.supplierName}</p></div>
                      <button className="view-button" onClick={() => setRejectingSupplier(null)}>Cancel</button>
                    </div>
                    <label>Reason for rejection *</label>
                    <textarea rows={4} value={supplierRejectionReason} onChange={e => setSupplierRejectionReason(e.target.value)} placeholder="Enter the reason for rejection..." />
                    <button className="primary-button" disabled={supplierVerificationSaving || !supplierRejectionReason.trim()}
                      onClick={() => verifySupplierApplication(rejectingSupplier.supplierId, 'REJECT', supplierRejectionReason)}>
                      {supplierVerificationSaving ? 'Submitting...' : 'Confirm Rejection'}
                    </button>
                  </div>
                </div>
              )}

            </>
          )}

          {/* USER MANAGEMENT */}
          {activePage === 'User Management' && currentUser?.role === 'ADMIN' && (
            <>
              <div className="welcome-section">
                <div>
                  <h1>User Management</h1>
                  <p>Create accounts, assign roles and manage account access.</p>
                </div>
                <button
                  className="primary-button"
                  onClick={() => {
                    resetUserForm()
                    setShowUserForm(true)
                    setUserMessage('')
                    setUserError('')
                  }}
                >
                  + Add User
                </button>
              </div>

              {userMessage && <div className="success-message">{userMessage}</div>}
              {userError && <div className="login-error">{userError}</div>}

              {showUserForm && (
                <div className="content-card request-form-card">
                  <div className="card-heading">
                    <div>
                      <h3>{editingUserId ? 'Edit User' : 'Create New User'}</h3>
                      <p>
                        {editingUserId
                          ? 'Update the users details, role or department.'
                          : 'Create an account for a new system user.'}
                      </p>
                    </div>
                    <button className="view-button" onClick={resetUserForm}>
                      Cancel
                    </button>
                  </div>

                  <form className="request-form" onSubmit={handleUserSubmit}>
                    <div className="form-grid">
                      <div className="form-field">
                        <label>Full Name *</label>
                        <input
                          name="fullName"
                          value={userForm.fullName}
                          onChange={handleUserChange}
                          required
                        />
                      </div>

                      <div className="form-field">
                        <label>Email Address *</label>
                        <input
                          type="email"
                          name="email"
                          value={userForm.email}
                          onChange={handleUserChange}
                          required
                        />
                      </div>

                      <div className="form-field">
                        <label>{editingUserId ? 'New Password (optional)' : 'Password *'}</label>
                        <PasswordInput
                          name="password"
                          value={userForm.password}
                          onChange={handleUserChange}
                          minLength="8"
                          required={!editingUserId}
                          placeholder={editingUserId ? 'Leave blank to keep current password' : 'At least 8 characters'}
                          autoComplete="new-password"
                        />
                      </div>

                      <div className="form-field">
                        <label>Role *</label>
                        <select
                          name="role"
                          value={userForm.role}
                          onChange={handleUserChange}
                          disabled={editingUserId === currentUser?.userId}
                          required
                        >
                          <option value="EMPLOYEE">Employee</option>
                          <option value="DEPARTMENT_MANAGER">Department Manager</option>
                          <option value="PROCUREMENT_MANAGER">Procurement Manager</option>
                          <option value="ADMIN">Admin</option>
                        </select>
                      </div>

                      {['EMPLOYEE', 'DEPARTMENT_MANAGER'].includes(userForm.role) && (
                        <div className="form-field">
                          <label>Department *</label>
                          <input
                            name="department"
                            value={userForm.department}
                            onChange={handleUserChange}
                            required
                            placeholder="e.g. IT, Finance, HR"
                          />
                        </div>
                      )}
                    </div>

                    <p className="form-hint">
                      Employees and Department Managers must have a department.
                      Admins and Procurement Managers do not need one.
                    </p>

                    <button className="primary-button" type="submit">
                      {editingUserId ? 'Save Changes' : 'Create User'}
                    </button>
                  </form>
                </div>
              )}

              <div className="stats-grid">
                <div className="stat-card">
                  <div className="stat-top"><span>Total Users</span><span className="stat-icon purple">♙</span></div>
                  <h2>{users.length}</h2>
                  <p>Registered accounts</p>
                </div>
                <div className="stat-card">
                  <div className="stat-top"><span>Active Users</span><span className="stat-icon green">✓</span></div>
                  <h2>{users.filter(user => user.status === 'ACTIVE').length}</h2>
                  <p>Accounts with access</p>
                </div>
                <div className="stat-card">
                  <div className="stat-top"><span>Inactive Users</span><span className="stat-icon red">×</span></div>
                  <h2>{users.filter(user => user.status === 'INACTIVE').length}</h2>
                  <p>Accounts without access</p>
                </div>
                <div className="stat-card">
                  <div className="stat-top">
                    <span>Pending Approval</span>
                    <span className="stat-icon orange">◷</span>
                  </div>
                  <h2>{users.filter(user => user.status === 'PENDING').length}</h2>
                  <p>Waiting for Admin approval</p>
                </div>
              </div>

              <div className="content-card">
                <div className="card-heading">
                  <div>
                    <h3>Registered Users</h3>
                    <p>{filteredUsers.length} user(s) found</p>
                  </div>
                  <button className="refresh-button" onClick={loadUsers}>Refresh</button>
                </div>

                <div className="request-filters">
                  <input
                    placeholder="Search by ID, name, email or department..."
                    value={userSearch}
                    onChange={e => setUserSearch(e.target.value)}
                  />
                  <select value={userRoleFilter} onChange={e => setUserRoleFilter(e.target.value)}>
                    <option value="ALL">All Roles</option>
                    <option value="ADMIN">Admin</option>
                    <option value="EMPLOYEE">Employee</option>
                    <option value="DEPARTMENT_MANAGER">Department Manager</option>
                    <option value="PROCUREMENT_MANAGER">Procurement Manager</option>
                  </select>
                  <select value={userStatusFilter} onChange={e => setUserStatusFilter(e.target.value)}>
                    <option value="ALL">All Statuses</option>
                    <option value="ACTIVE">Active</option>
                    <option value="INACTIVE">Inactive</option>
                    <option value="PENDING">Pending Approval</option>
                  </select>
                </div>

                <div className="table-wrapper">
                  <table className="request-table">
                    <thead>
                      <tr>
                        <th>User ID</th>
                        <th>Name</th>
                        <th>Email</th>
                        <th>Department</th>
                        <th>Role</th>
                        <th>Status</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredUsers.map(user => (
                        <tr key={user.userId}>
                          <td>#{user.userId}</td>
                          <td>{user.fullName}</td>
                          <td>{user.email}</td>
                          <td>{user.department || '—'}</td>
                          <td>{(user.role || '').replaceAll('_', ' ')}</td>
                          <td>
                            <span className={`request-status ${user.status === 'ACTIVE' ? 'approved' : 'rejected'}`}>
                              {user.status}
                            </span>
                          </td>
                          <td>
                            <div className="table-actions">
                              <button onClick={() => startUserEdit(user)}>Edit</button>
                              <button
                                onClick={() => changeUserStatus(user)}
                                disabled={user.userId === currentUser?.userId}
                              >
                                {user.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                              </button>
                            </div>
                          </td>
                        </tr>
                      ))}
                      {filteredUsers.length === 0 && (
                        <tr>
                          <td colSpan="7" className="no-records">No matching users found.</td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </>
          )}
          
          {/* EMPLOYEE REQUEST TRACKING */}
          {activePage === 'Track Requests' &&
            ['EMPLOYEE', 'DEPARTMENT_MANAGER'].includes(currentUser?.role) && (
              <>
                <div className="welcome-section">
                  <div>
                    <h1>{currentUser?.role === 'EMPLOYEE' ? 'Track My Requests' : 'Track Department Requests'}</h1>
                    <p>Follow request approvals, supplier assignment and purchase order fulfilment progress.</p>
                  </div>

                  <button
                    className="refresh-button"
                    onClick={loadRequests}
                  >
                    Refresh
                  </button>
                </div>

                {trackingError && (
                  <div className="login-error">{trackingError}</div>
                )}

                <div className="content-card">
                  <div className="card-heading">
                    <div>
                      <h3>{currentUser?.role === 'EMPLOYEE' ? 'My Submitted Requests' : 'Department Requests'}</h3>
                      <p>Select a request to view its complete procurement progress.</p>
                    </div>
                  </div>

                  {requests.length === 0 ? (
                    <div className="empty-state">
                      <div className="empty-icon">◷</div>
                      <h3>No requests to track</h3>
                      <p>{currentUser?.role === 'EMPLOYEE' ? 'Your submitted requests will appear here.' : 'Requests from your department will appear here.'}</p>
                    </div>
                  ) : (
                    <div className="table-wrapper">
                      <table className="request-table">
                        <thead>
                          <tr>
                            <th>Request Number</th>
                            <th>Item</th>
                            <th>Quantity</th>
                            <th>Department</th>
                            <th>Status</th>
                            <th>Approval Stage</th>
                            <th>Action</th>
                          </tr>
                        </thead>

                        <tbody>
                          {requests.map(request => (
                            <tr key={request.requestId}>
                              <td>PR-{String(request.requestNumber).padStart(4, '0')}</td>
                              <td>{request.itemName}</td>
                              <td>{request.quantity}</td>
                              <td>{request.department}</td>
                              <td>
                                <span
                                  className={`request-status ${
                                    (request.status || '').toLowerCase()
                                  }`}
                                >
                                  {request.status}
                                </span>
                              </td>
                              <td>
                                {(request.approvalStage || '')
                                  .replaceAll('_', ' ')}
                              </td>
                              <td>
                                <button
                                  type="button"
                                  className="tracking-view-button"
                                  onClick={() =>
                                    loadTrackingDetails(request)
                                  }
                                >
                                  View Progress
                                </button>
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>

                {trackingRequest && (
                  <>
                    <div className="content-card">
                      <div className="card-heading">
                        <div>
                          <h3>
                            Request Progress — PR-{String(trackingRequest.requestNumber).padStart(4, '0')}
                          </h3>
                          <p>
                            {trackingRequest.itemName} ·{' '}
                            {trackingRequest.department}
                          </p>
                        </div>

                        <button
                          className="view-button"
                          onClick={() => {
                            setTrackingRequest(null)
                            setTrackingHistory([])
                            setTrackingError('')
                          }}
                        >
                          Close
                        </button>
                      </div>

                      <div className="details-grid">
                        <p>
                          <strong>Requester:</strong>{' '}
                          {trackingRequest.requesterName}
                        </p>
                        <p>
                          <strong>Item:</strong>{' '}
                          {trackingRequest.itemName}
                        </p>
                        <p>
                          <strong>Quantity:</strong>{' '}
                          {trackingRequest.quantity}
                        </p>
                        <p>
                          <strong>Unit Price:</strong> ₹
                          {trackingRequest.estimatedPrice}
                        </p>
                        <p><strong>Required Delivery Date:</strong> {trackingRequest.requiredDeliveryDate || 'Not specified'}</p>
                        {trackingRequest.sourcingStatus === 'REVIEW_REQUIRED' && <p><strong>Sourcing:</strong> Procurement Manager review required</p>}
                        <p>
                          <strong>Total Estimated Price:</strong> ₹
                          {(
                            Number(trackingRequest.quantity) *
                            Number(trackingRequest.estimatedPrice)
                          ).toFixed(2)}
                        </p>
                        <p>
                          <strong>Current Status:</strong>{' '}
                          {trackingRequest.status}
                        </p>
                        <p>
                          <strong>Approval Progress:</strong>{' '}
                          {trackingRequest.approvalStage === 'COMPLETED' ? 'Both approvals completed' : trackingRequest.approvalStage === 'DEPARTMENT_MANAGER' ? 'Awaiting Department Manager' : trackingRequest.approvalStage === 'PROCUREMENT_MANAGER' ? 'Awaiting Procurement Manager' : 'In progress'}
                        </p>
                      </div>

                      {trackingRequest.status === 'PENDING' && (
                        <div className="tracking-next">
                          <strong>Next Approver:</strong>{' '}
                          {trackingRequest.approvalStage === 'DEPARTMENT_MANAGER'
                            ? 'Department Manager'
                            : trackingRequest.approvalStage === 'PROCUREMENT_MANAGER'
                              ? 'Procurement Manager'
                              : 'Awaiting workflow update'}
                        </div>
                      )}

                      {trackingRequest.status === 'APPROVED' && (
                        <div className="tracking-next tracking-complete">
                          <strong>Approval completed.</strong> Both approval stages have been completed.
                        </div>
                      )}

                      {trackingRequest.status === 'REJECTED' && (
                        <div className="tracking-next tracking-rejected">
                          <strong>Request rejected.</strong> No further approval is pending.
                        </div>
                      )}
                    </div>

                    <div className="content-card">
                      <div className="card-heading">
                        <div>
                          <h3>Approval Timeline</h3>
                          <p>
                            Follow the progress of your request through the approval process.
                          </p>
                        </div>
                      </div>

                      {trackingLoading ? (
                        <div className="empty-state">
                          Loading approval history...
                        </div>
                      ) : (
                        <>
                          {(() => {
                            const departmentDecision =
                              trackingHistory.find(
                                approval =>
                                  approval.approverRole === 'DEPARTMENT_MANAGER'
                              )

                            const procurementDecision =
                              trackingHistory.find(
                                approval =>
                                  approval.approverRole === 'PROCUREMENT_MANAGER'
                              )

                            const departmentRejected =
                              departmentDecision?.decision === 'REJECTED'

                            const procurementRejected =
                              procurementDecision?.decision === 'REJECTED'

                            const departmentComplete =
                              departmentDecision?.decision === 'APPROVED'

                            const procurementComplete =
                              procurementDecision?.decision === 'APPROVED'

                            const rejected =
                              trackingRequest.status === 'REJECTED'

                            const steps = [
                              {
                                title: 'Request Submitted',
                                description: 'Your purchase request was submitted.',
                                state: 'completed',
                                date: trackingRequest.createdAt
                              },
                              {
                                title: 'Department Manager Approval',
                                description: departmentDecision
                                  ? `Decision by ${departmentDecision.approverName}`
                                  : trackingRequest.approvalStage === 'DEPARTMENT_MANAGER' &&
                                    trackingRequest.status === 'PENDING'
                                    ? 'Waiting for Department Manager approval.'
                                    : 'Not completed yet.',
                                state: departmentRejected
                                  ? 'rejected'
                                  : departmentComplete
                                    ? 'completed'
                                    : trackingRequest.approvalStage === 'DEPARTMENT_MANAGER' &&
                                      trackingRequest.status === 'PENDING'
                                      ? 'current'
                                      : 'upcoming',
                                approval: departmentDecision
                              },
                              {
                                title: 'Procurement Manager Approval',
                                description: procurementDecision
                                  ? `Decision by ${procurementDecision.approverName}`
                                  : departmentRejected
                                    ? 'Not reached because the request was rejected.'
                                    : trackingRequest.approvalStage === 'PROCUREMENT_MANAGER' &&
                                      trackingRequest.status === 'PENDING'
                                      ? 'Waiting for Procurement Manager approval.'
                                      : 'Not completed yet.',
                                state: procurementRejected
                                  ? 'rejected'
                                  : procurementComplete
                                    ? 'completed'
                                    : !departmentRejected &&
                                      trackingRequest.approvalStage === 'PROCUREMENT_MANAGER' &&
                                      trackingRequest.status === 'PENDING'
                                      ? 'current'
                                      : 'upcoming',
                                approval: procurementDecision
                              },
                              {
                                title: 'Supplier Assignment',
                                description: trackingAssignment
                                  ? `Selected supplier: ${trackingAssignment.supplierName}${trackingAssignment.assignedAt ? ` · ${new Date(trackingAssignment.assignedAt).toLocaleString()}` : ''}.`
                                  : trackingRequest.sourcingStatus === 'REVIEW_REQUIRED'
                                    ? 'Procurement Manager review required because no eligible supplier meets the sourcing requirements.'
                                    : trackingRequest.status === 'APPROVED'
                                      ? 'Supplier selection is in progress.'
                                      : 'Available after both approvals.',
                                state: trackingAssignment ? 'completed' : 'upcoming'
                              },
                              ...poStatusOrder.map((status, statusIndex) => {
                                const poIndex = trackingPO ? poStatusOrder.indexOf(trackingPO.status) : -1
                                const historyEvent = trackingPOHistory.find(event => event.status === status)
                                const statusTitles = {
                                  GENERATED: 'Purchase Order Generated',
                                  PLACED: 'Order Placed with Supplier',
                                  ACKNOWLEDGED: 'Supplier Acknowledgement',
                                  SHIPPED: 'Goods Shipped',
                                  DELIVERY_REPORTED: 'Supplier Delivery Reported',
                                  DELIVERED: 'Delivery Confirmation',
                                  COMPLETED: 'Purchase Order Completed'
                                }
                                const state = !trackingPO || statusIndex > poIndex ? 'upcoming' : 'completed'
                                return {
                                  title: statusTitles[status],
                                  description: !trackingPO
                                    ? (trackingRequest.status === 'APPROVED' && trackingAssignment ? 'Supplier assigned. Waiting for PO generation.' : 'Will appear after supplier assignment and PO generation.')
                                    : `${trackingPO.poNumber}${historyEvent?.changedAt ? ` · ${new Date(historyEvent.changedAt).toLocaleString()}` : ''}${historyEvent?.comments ? ` · ${historyEvent.comments}` : ''}`,
                                  state,
                                  date: historyEvent?.changedAt
                                }
                              })
                            ]

                            return (
                              <div className="tracking-timeline">
                                {steps.map((step, index) => (
                                  <div
                                    className={`tracking-step ${step.state}`}
                                    key={step.title}
                                  >
                                    <div className="tracking-marker">
                                      {step.state === 'completed'
                                        ? '✓'
                                        : step.state === 'rejected'
                                          ? '×'
                                          : index + 1}
                                    </div>

                                    <div className="tracking-step-content">
                                      <h4>{step.title}</h4>
                                      <p>{step.description}</p>

                                      {step.approval && (
                                        <div className="tracking-approval-info">
                                          <p>
                                            <strong>Decision:</strong>{' '}
                                            {step.approval.decision}
                                          </p>
                                          <p>
                                            <strong>Approver:</strong>{' '}
                                            {step.approval.approverName}
                                          </p>
                                          <p>
                                            <strong>Comments:</strong>{' '}
                                            {step.approval.comments || 'No comments provided.'}
                                          </p>
                                          <p>
                                            <strong>Action Date:</strong>{' '}
                                            {step.approval.actionAt
                                              ? new Date(step.approval.actionAt).toLocaleString()
                                              : 'Not available'}
                                          </p>
                                        </div>
                                      )}

                                      {step.date && (
                                        <small>
                                          Submitted:{' '}
                                          {new Date(step.date).toLocaleString()}
                                        </small>
                                      )}

                                      <span className="tracking-step-status">
                                        {step.state === 'completed'
                                          ? 'Completed'
                                          : step.state === 'current'
                                            ? 'Waiting for approval'
                                            : step.state === 'rejected'
                                              ? 'Rejected'
                                              : 'Not started'}
                                      </span>
                                    </div>
                                  </div>
                                ))}
                              </div>
                            )
                          })()}
                        </>
                      )}
                    </div>
                    {trackingPO && (
                      <div className="content-card tracking-po-card">
                        <div className="card-heading">
                          <div>
                            <h3>Purchase Order Available</h3>
                            <p>{trackingPO.poNumber} · {trackingPO.supplierName}</p>
                            <small>Expected delivery: {trackingPO.expectedDeliveryDate || 'Not available'}</small>
                          </div>
                          <span className={`request-status ${trackingPO.status === 'COMPLETED' ? 'approved' : 'in-progress'}`}>{trackingPO.status.replaceAll('_', ' ')}</span>
                        </div>
                        <p className="tracking-po-summary">Your request has a purchase order. Open its details to view supplier information, order value, delivery date and the complete status history.</p>
                        <div className="table-actions">
                          <button className="primary-button" onClick={() => loadPOHistory(trackingPO)}>View Purchase Order Details</button>
                          {trackingPO.status === 'COMPLETED' &&
                            currentUser?.role === 'EMPLOYEE' &&
                            !myReviewedPOs.includes(trackingPO.purchaseOrderId) && (
                              <button onClick={() => { setReviewingPO(trackingPO); setReviewError(''); setReviewRating(5); setReviewComments('') }}>Review Product</button>
                            )}
                        </div>
                      </div>
                    )}
                  </>
                )}
              </>
            )}

          {/* APPROVAL MANAGEMENT */}
          {activePage === 'Approvals' && (
            <>
              <div className="welcome-section">
                <div>
                  <h1>{currentUser?.role === 'ADMIN' ? 'Request Tracking' : 'Approval Management'}</h1>
                  <p>
                    {currentUser?.role === 'ADMIN'
                      ? 'Monitor every purchase request and its approval progress. This page is read-only.'
                      : 'Review complete purchase request details before making an approval decision.'}
                  </p>
                </div>

                <button
                  className="refresh-button"
                  onClick={loadRequests}
                >
                  Refresh
                </button>
              </div>

              {approvalMessage && (
                <div className="success-message">{approvalMessage}</div>
              )}

              {approvalError && (
                <div className="login-error">{approvalError}</div>
              )}

              <div className="stats-grid">
                <div className="stat-card">
                  <div className="stat-top">
                    <span>{currentUser?.role === 'ADMIN' ? 'Requests Monitored' : 'Pending My Decision'}</span>
                    <span className="stat-icon purple">▤</span>
                  </div>
                  <h2>{approvalPageRequests.length}</h2>
                  <p>{currentUser?.role === 'ADMIN' ? 'All requests across the system' : 'Requests awaiting action at your approval stage'}</p>
                </div>
              </div>

              <div className="content-card">
                <div className="card-heading">
                  <div>
                    <h3>{currentUser?.role === 'ADMIN' ? 'All Purchase Requests — Read Only' : 'Pending Purchase Request Approvals'}</h3>
                    <p>
                      {approvalPageRequests.length} {approvalPageRequests.length === 1 ? 'request' : 'requests'} {currentUser?.role === 'ADMIN' ? 'monitored' : 'awaiting your decision'}
                    </p>
                  </div>
                </div>

                <div className="table-wrapper">
                  <table className="request-table">
                    <thead>
                      <tr>
                        <th>Request Number</th>
                        <th>Requester</th>
                        <th>Department</th>
                        <th>Item</th>
                        <th>Quantity</th>
                        <th>Status</th>
                        <th>Approval Stage</th>
                        <th>Actions</th>
                      </tr>
                    </thead>

                    <tbody>
                      {approvalPageRequests.map(request => {
                        const canDecide =
                          request.status === 'PENDING' &&
                          (
                            (currentUser?.role === 'DEPARTMENT_MANAGER' &&
                              request.approvalStage === 'DEPARTMENT_MANAGER' &&
                              request.department?.toLowerCase() === currentUser?.department?.toLowerCase()) ||
                            (currentUser?.role === 'PROCUREMENT_MANAGER' &&
                              request.approvalStage === 'PROCUREMENT_MANAGER')
                          )

                        return (
                          <tr key={request.requestId}>
                            <td>PR-{String(request.requestNumber).padStart(4, '0')}</td>
                            <td>{request.requesterName}</td>
                            <td>{request.department}</td>
                            <td>{request.itemName}</td>
                            <td>{request.quantity}</td>

                            <td>
                              <span
                                className={`request-status ${
                                  (request.status || '').toLowerCase()
                                }`}
                              >
                                {request.status}
                              </span>
                            </td>

                            <td>
                              {(request.approvalStage || '')
                                .replaceAll('_', ' ')}
                            </td>

                            <td>
                              <div className="table-actions">
                                <button
                                  onClick={() => setApprovalDetailsRequest(request)}
                                >
                                  View Details
                                </button>
                                <button
                                  onClick={() => loadApprovalHistory(request)}
                                >
                                  History
                                </button>
                              </div>
                            </td>
                          </tr>
                        )
                      })}

                      {approvalPageRequests.length === 0 && (
                        <tr>
                          <td colSpan="8" className="no-records">
                            No requests are currently available for review.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>

              {approvalDetailsRequest && (
                <div className="content-card approval-details-card">
                  <div className="card-heading">
                    <div>
                      <h3>Request Details — PR-{String(approvalDetailsRequest.requestNumber).padStart(4, '0')}</h3>
                      <p>Review all information before making a decision.</p>
                    </div>
                    <button className="view-button" onClick={() => setApprovalDetailsRequest(null)}>Close</button>
                  </div>
                  <div className="details-grid approval-details-grid">
                    <p><strong>Requester:</strong> {approvalDetailsRequest.requesterName}</p>
                    <p><strong>Department:</strong> {approvalDetailsRequest.department}</p>
                    <p><strong>Item:</strong> {approvalDetailsRequest.itemName}</p>
                    <p><strong>Category:</strong> {approvalDetailsRequest.category || '—'}</p>
                    <p><strong>Quantity:</strong> {approvalDetailsRequest.quantity}</p>
                    <p><strong>Unit Price:</strong> ₹{Number(approvalDetailsRequest.estimatedPrice || 0).toLocaleString('en-IN')}</p>
                    <p><strong>Total Estimated Price:</strong> ₹{(Number(approvalDetailsRequest.quantity || 0) * Number(approvalDetailsRequest.estimatedPrice || 0)).toLocaleString('en-IN')}</p>
                    <p><strong>Status:</strong> {approvalDetailsRequest.status}</p>
                    <p><strong>Approval Stage:</strong> {(approvalDetailsRequest.approvalStage || '—').replaceAll('_', ' ')}</p>
                    <p className="detail-justification"><strong>Justification:</strong><br />{approvalDetailsRequest.justification || 'No justification provided.'}</p>
                  </div>
                  {currentUser?.role !== 'ADMIN' && approvalDetailsRequest.status === 'PENDING' && (
                    (currentUser?.role === 'DEPARTMENT_MANAGER' && approvalDetailsRequest.approvalStage === 'DEPARTMENT_MANAGER' && approvalDetailsRequest.department?.toLowerCase() === currentUser?.department?.toLowerCase()) ||
                    (currentUser?.role === 'PROCUREMENT_MANAGER' && approvalDetailsRequest.approvalStage === 'PROCUREMENT_MANAGER')
                  ) && (
                    <div className="approval-detail-actions">
                      <button className="approval-approve-button" onClick={() => { setDecisionComments(''); setApprovalError(''); setDecisionModal({ request: approvalDetailsRequest, decision: 'APPROVED' }) }}>Approve Request</button>
                      <button className="approval-reject-button" onClick={() => { setDecisionComments(''); setApprovalError(''); setDecisionModal({ request: approvalDetailsRequest, decision: 'REJECTED' }) }}>Reject Request</button>
                    </div>
                  )}
                </div>
              )}

              {decisionModal && (
                <div className="approval-modal-backdrop">
                  <div className="approval-modal">
                    <div className="card-heading">
                      <div>
                        <h3>{decisionModal.decision === 'APPROVED' ? 'Confirm Approval' : 'Reject Request'}</h3>
                        <p>PR-{String(decisionModal.request.requestNumber).padStart(4, '0')} · {decisionModal.request.itemName}</p>
                      </div>
                      <button className="view-button" onClick={() => setDecisionModal(null)}>Close</button>
                    </div>
                    <p>{decisionModal.decision === 'APPROVED' ? 'Are you sure you want to approve this request?' : 'Please provide a reason for rejecting this request.'}</p>
                    <div className="form-field">
                      <label>{decisionModal.decision === 'REJECTED' ? 'Rejection Reason *' : 'Comments (optional)'}</label>
                      <textarea rows="4" value={decisionComments} onChange={e => setDecisionComments(e.target.value)} placeholder={decisionModal.decision === 'REJECTED' ? 'Enter the reason for rejection...' : 'Add an optional comment...'} />
                    </div>
                    {approvalError && <div className="login-error">{approvalError}</div>}
                    <div className="approval-modal-actions">
                      <button className="refresh-button" onClick={() => setDecisionModal(null)} disabled={decisionSubmitting}>Cancel</button>
                      <button className={decisionModal.decision === 'APPROVED' ? 'approval-approve-button' : 'approval-reject-button'} onClick={submitApprovalDecision} disabled={decisionSubmitting}>
                        {decisionSubmitting ? 'Submitting...' : decisionModal.decision === 'APPROVED' ? 'Confirm Approval' : 'Confirm Rejection'}
                      </button>
                    </div>
                  </div>
                </div>
              )}

              {selectedApprovalRequest && (
                <div className="content-card">
                  <div className="card-heading">
                    <div>
                      <h3>
                        Approval History — Request PR-{String(selectedApprovalRequest.requestNumber).padStart(4, '0')}
                      </h3>
                      <p>
                        {selectedApprovalRequest.itemName} ·
                        {' '}{selectedApprovalRequest.department}
                      </p>
                    </div>

                    <button
                      className="view-button"
                      onClick={() => {
                        setSelectedApprovalRequest(null)
                        setApprovalHistory([])
                      }}
                    >
                      Close
                    </button>
                  </div>

                  {approvalHistory.length === 0 ? (
                    <div className="empty-state">
                      <h3>No approval history yet</h3>
                      <p>No approval decision has been recorded for this request.</p>
                    </div>
                  ) : (
                    <div className="table-wrapper">
                      <table className="request-table">
                        <thead>
                          <tr>
                            <th>Approver</th>
                            <th>Role</th>
                            <th>Decision</th>
                            <th>Comments</th>
                            <th>Action Time</th>
                          </tr>
                        </thead>

                        <tbody>
                          {approvalHistory.map(approval => (
                            <tr key={approval.approvalId}>
                              <td>
                                {approval.approverName}
                                <br />
                                <small>{approval.approverEmail}</small>
                              </td>

                              <td>
                                {(approval.approverRole || '')
                                  .replaceAll('_', ' ')}
                              </td>

                              <td>
                                <span
                                  className={`request-status ${
                                    (approval.decision || '').toLowerCase()
                                  }`}
                                >
                                  {approval.decision}
                                </span>
                              </td>

                              <td>{approval.comments || '—'}</td>
                              <td>
                                {approval.actionAt
                                  ? new Date(approval.actionAt).toLocaleString()
                                  : '—'}
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>
              )}
            </>
          )}

          {/* PURCHASE ORDER MANAGEMENT */}
          {activePage === 'Purchase Orders' && (
            <>
              <div className="welcome-section">
                <div>
                  <h1>Purchase Order Management</h1>
                  <p>View generated purchase orders and follow each order through delivery and completion.</p>
                </div>
                <button className="refresh-button" onClick={loadPurchaseOrders}>Refresh</button>
              </div>

              {poMessage && <div className="success-message">{poMessage}</div>}
              {poError && <div className="login-error">{poError}</div>}

              {poDraftRequest &&poDraftAssignment &&!purchaseOrders.some(po => Number(po.requestId) === Number(poDraftRequest.requestId)) && (
                <div className="content-card po-create-card">
                  <div className="card-heading"><div><h3>Create Purchase Order</h3><p>Formalise the approved request using its already assigned supplier.</p></div><button className="view-button" onClick={() => { setPoDraftRequest(null); setPoDraftAssignment(null) }}>Close</button></div>
                  <div className="po-document-grid">
                    <div><span>Request Number</span><strong>PR-{String(poDraftRequest.requestNumber).padStart(4, '0')}</strong></div>
                    <div><span>Item</span><strong>{poDraftRequest.itemName}</strong></div>
                    <div><span>Department</span><strong>{poDraftRequest.department}</strong></div>
                    <div><span>Requested by</span><strong>{poDraftRequest.requesterName}</strong></div>
                    <div><span>Assigned supplier</span><strong>{poDraftAssignment.supplierName}</strong><small>{poDraftAssignment.supplierEmail || ''}</small></div>
                    <div><span>Quantity</span><strong>{poDraftRequest.quantity}</strong></div>
                    <div><span>Estimated total</span><strong>₹{(Number(poDraftRequest.quantity) * Number(poDraftRequest.estimatedPrice || 0)).toLocaleString('en-IN', {minimumFractionDigits:2, maximumFractionDigits:2})}</strong></div>
                    <div><span>Order date</span><strong>{new Date().toLocaleDateString()}</strong></div>
                  </div>
                  <form className="po-create-form" onSubmit={e => { e.preventDefault(); generatePurchaseOrder(poDraftRequest.requestId) }}>
                    <div className="form-field"><label>Expected Delivery Date *</label><input type="date" min={new Date().toISOString().slice(0,10)} value={poExpectedDeliveryDate} onChange={e => setPoExpectedDeliveryDate(e.target.value)} required /></div>
                    <div className="form-field"><label>Procurement Notes</label><textarea rows="3" maxLength="1000" value={poGenerateNotes} onChange={e => setPoGenerateNotes(e.target.value)} placeholder="Delivery instructions, quotation reference or terms" /></div>
                    <button className="primary-button" type="submit" disabled={poGenerateSaving}>{poGenerateSaving ? 'Generating...' : 'Generate Purchase Order'}</button>
                  </form>
                </div>
              )}

              <div className="stats-grid">
                <div className="stat-card"><div className="stat-top"><span>Total Purchase Orders</span><span className="stat-icon purple">▣</span></div><h2>{purchaseOrders.length}</h2><p>Orders visible to your account</p></div>
                <div className="stat-card"><div className="stat-top"><span>In Progress</span><span className="stat-icon green">↗</span></div><h2>{purchaseOrders.filter(po => !['COMPLETED'].includes(po.status)).length}</h2><p>Awaiting fulfilment or delivery</p></div>
                <div className="stat-card"><div className="stat-top"><span>Completed</span><span className="stat-icon green">✓</span></div><h2>{purchaseOrders.filter(po => po.status === 'COMPLETED').length}</h2><p>Successfully completed orders</p></div>
              </div>

              <div className="content-card">
                <div className="card-heading"><div><h3>Purchase Orders</h3><p>{purchaseOrders.length} order(s) found</p></div></div>
                {poLoading ? <div className="empty-state"><p>Loading purchase orders...</p></div> : purchaseOrders.length === 0 ? (
                  <div className="empty-state"><div className="empty-icon">▣</div><h3>No purchase orders yet</h3><p>Once an approved request has an assigned supplier, the Procurement Manager can generate its purchase order.</p></div>
                ) : (
                  <div className="table-wrapper">
                    <table className="request-table">
                      <thead><tr><th>PO Number</th><th>Request</th><th>Item</th><th>Supplier</th><th>Department</th><th>Total Amount</th><th>Payment</th><th>Expected Delivery</th><th>Status</th><th>Actions</th></tr></thead>
                      <tbody>
                        {purchaseOrders.map(po => {
                          const statusIndex = poStatusOrder.indexOf(po.status)
                          const nextStatus = poStatusOrder[statusIndex + 1]
                          const canUpdateNext = currentUser?.role === 'PROCUREMENT_MANAGER' && nextStatus === 'COMPLETED' || currentUser?.role === 'EMPLOYEE' && nextStatus === 'DELIVERED'
                          return (
                            <tr key={po.purchaseOrderId}>
                              <td><strong>{po.poNumber}</strong></td>
                              <td>PR-{String(po.requestNumber).padStart(4, '0')}</td>
                              <td>{po.itemName}<small className="po-subtext">Qty: {po.quantity}</small></td>
                              <td>{po.supplierName}</td>
                              <td>{po.department}</td>
                              <td>₹{Number(po.totalAmount || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</td>
                              <td><span className={`request-status ${po.paymentStatus === 'CONFIRMED' ? 'approved' : po.paymentStatus === 'INITIATED' ? 'pending' : ''}`}>{(po.paymentStatus || 'NOT_INITIATED').replaceAll('_', ' ')}</span></td>
                              <td>{po.expectedDeliveryDate || '—'}</td>
                              <td><span className={`request-status ${po.status === 'COMPLETED' ? 'approved' : po.status === 'GENERATED' ? 'pending' : 'in-progress'}`}>{po.status === 'DELIVERY_REPORTED' ? 'DELIVERY REPORTED' : po.status.replaceAll('_', ' ')}</span></td>
                              <td><div className="table-actions po-actions">
                                <button onClick={() => loadPOHistory(po)}>View History</button>
                                {po.status === 'COMPLETED' &&
                                  currentUser?.role === 'EMPLOYEE' &&
                                  !myReviewedPOs.includes(po.purchaseOrderId) && (
                                    <button onClick={() => { setReviewingPO(po); setReviewError(''); setReviewRating(5); setReviewComments('') }}>Review Product</button>
                                  )}
                                {currentUser?.role === 'PROCUREMENT_MANAGER' && po.status === 'ACKNOWLEDGED' && po.paymentStatus === 'NOT_INITIATED' && <button disabled={poStatusSavingId === po.purchaseOrderId} onClick={() => setBillPO(po)}>{'Initiate Payment'}</button>}
                                {canUpdateNext && <button disabled={poStatusSavingId === po.purchaseOrderId} onClick={() => advancePurchaseOrder(po)}>{poStatusSavingId === po.purchaseOrderId ? 'Saving...' : nextStatus === 'DELIVERED' ? 'Confirm Delivery' : nextStatus === 'COMPLETED' ? 'Complete Order' : `Update to ${nextStatus.replaceAll('_', ' ')}`}</button>}
                              </div></td>
                            </tr>
                          )
                        })}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>


            </>
          )}

              {reviewMessage && <div className="success-message">{reviewMessage}</div>}
              {reviewingPO && (
                <div className="po-modal-backdrop">
                  <div className="content-card supplier-review-modal">
                    <div className="card-heading">
                      <div><h3>Review Purchased Product</h3><p>{reviewingPO.itemName} · {reviewingPO.supplierName} · {reviewingPO.poNumber}</p></div>
                      <button type="button" className="view-button" onClick={() => setReviewingPO(null)}>Close</button>
                    </div>
                    {reviewError && <div className="login-error">{reviewError}</div>}
                    <form className="request-form" onSubmit={submitSupplierProductReview}>
                      <div className="form-field">
                        <label>Product rating *</label>
                        <select value={reviewRating} onChange={e => setReviewRating(Number(e.target.value))}>
                          <option value={5}>5 - Excellent</option>
                          <option value={4}>4 - Good</option>
                          <option value={3}>3 - Average</option>
                          <option value={2}>2 - Poor</option>
                          <option value={1}>1 - Very poor</option>
                        </select>
                      </div>
                      <div className="form-field">
                        <label>Review (optional)</label>
                        <textarea rows="4" maxLength="1500" value={reviewComments} onChange={e => setReviewComments(e.target.value)} placeholder="Share feedback about product quality and whether it met your requirements." />
                      </div>
                      <button className="primary-button" type="submit" disabled={reviewSaving}>{reviewSaving ? 'Submitting...' : 'Submit Verified Review'}</button>
                    </form>
                  </div>
                </div>
              )}

          {/* HELP AND SUPPORT */}
          {activePage === 'Help' && (
            <>
              <div className="welcome-section">
                <div>
                  <h1>{currentUser?.role === 'ADMIN' ? 'Help & Support Management' : 'Help & Support'}</h1>
                  <p>
                    {currentUser?.role === 'ADMIN'
                      ? 'Review user queries, provide solutions and update their status.'
                      : 'Submit a query and follow the response from the Admin team.'}
                  </p>
                </div>
                <button className="refresh-button" onClick={loadSupportQueries} disabled={supportLoading}>
                  {supportLoading ? 'Refreshing...' : 'Refresh'}
                </button>
              </div>

              {supportMessage && <div className="success-message">{supportMessage}</div>}
              {supportError && <div className="login-error">{supportError}</div>}

              {currentUser?.role !== 'ADMIN' && (
                <div className="content-card support-form-card">
                  <div className="card-heading">
                    <div>
                      <h3>Submit a Query</h3>
                      <p>Describe the issue or question you need help with.</p>
                    </div>
                  </div>
                  <form className="request-form" onSubmit={submitSupportQuery}>
                    <div className="form-grid">
                      <div className="form-field">
                        <label>Subject *</label>
                        <input value={supportForm.subject} maxLength="150"
                          onChange={e => setSupportForm(previous => ({ ...previous, subject: e.target.value }))}
                          placeholder="Briefly describe your issue" required />
                      </div>
                      <div className="form-field">
                        <label>Category *</label>
                        <select value={supportForm.category}
                          onChange={e => setSupportForm(previous => ({ ...previous, category: e.target.value }))}
                          required>
                          <option value="">Select a category</option>
                          <option value="Technical Issue">Technical Issue</option>
                          <option value="Purchase Request">Purchase Request</option>
                          <option value="Approval">Approval</option>
                          <option value="Supplier">Supplier</option>
                          <option value="Account">Account</option>
                          <option value="Other">Other</option>
                        </select>
                      </div>
                    </div>
                    <div className="form-field">
                      <label>Description *</label>
                      <textarea rows="4" maxLength="3000" value={supportForm.description}
                        onChange={e => setSupportForm(previous => ({ ...previous, description: e.target.value }))}
                        placeholder="Explain your query in detail..." required />
                    </div>
                    <div>
                      <button className="primary-button" type="submit" disabled={supportSubmitting}>
                        {supportSubmitting ? 'Submitting...' : 'Submit Query'}
                      </button>
                    </div>
                  </form>
                </div>
              )}

              <div className="content-card support-list-card">
                <div className="card-heading">
                  <div>
                    <h3>{currentUser?.role === 'ADMIN' ? 'All User Queries' : 'My Queries'}</h3>
                    <p>{supportQueries.length} quer{supportQueries.length === 1 ? 'y' : 'ies'}</p>
                  </div>
                </div>
                {supportLoading ? (
                  <div className="empty-state"><p>Loading queries...</p></div>
                ) : supportQueries.length === 0 ? (
                  <div className="empty-state">
                    <div className="empty-icon">?</div>
                    <h3>No queries found</h3>
                    <p>{currentUser?.role === 'ADMIN' ? 'Submitted user queries will appear here.' : 'Your submitted queries and Admin replies will appear here.'}</p>
                  </div>
                ) : (
                  <div className="support-query-list">
                    {supportQueries.map(query => {
                      const responseForm = supportResponseForms[query.queryId] || {
                        adminResponse: query.adminResponse || '',
                        status: query.status || 'OPEN'
                      }
                      return (
                        <article className="support-query-item" key={query.queryId}>
                          <div className="support-query-heading">
                            <div>
                              <h3>#{query.queryId} · {query.subject}</h3>
                              <p>{query.category} · {query.createdAt ? new Date(query.createdAt).toLocaleString() : ''}</p>
                            </div>
                            <span className={`request-status ${String(query.status || '').toLowerCase()}`}>
                              {(query.status || '').replaceAll('_', ' ')}
                            </span>
                          </div>
                          {currentUser?.role === 'ADMIN' && (
                            <p className="support-submitter">
                              <strong>Submitted by:</strong> {query.userName} ({query.userEmail})
                            </p>
                          )}
                          <div className="support-query-description">{query.description}</div>
                          {currentUser?.role === 'ADMIN' ? (
                            <div className="support-admin-area">
                              {query.adminResponse && (
                                <div className="support-reply">
                                  <strong>Previous Admin Reply</strong>
                                  <p>{query.adminResponse}</p>
                                </div>
                              )}
                              <button
                                type="button"
                                className="secondary-button support-toggle-button"
                                onClick={() => {
                                  setSupportError('')
                                  setSelectedSupportQueryId(
                                    selectedSupportQueryId === query.queryId ? null : query.queryId
                                  )
                                }}
                              >
                                {selectedSupportQueryId === query.queryId
                                  ? 'Close'
                                  : query.adminResponse ? 'Update Reply / Status' : 'Respond to Query'}
                              </button>
                              {selectedSupportQueryId === query.queryId && (
                                <div className="support-admin-response">
                                  <div className="form-field">
                                    <label>Reply to user</label>
                                    <textarea rows="3" maxLength="3000" value={responseForm.adminResponse}
                                      onChange={e => updateSupportResponseForm(query.queryId, 'adminResponse', e.target.value)}
                                      placeholder="Explain the solution or next steps to the user..." />
                                  </div>
                                  <div className="support-admin-controls">
                                    <div className="form-field">
                                      <label>Query Status</label>
                                      <select value={responseForm.status}
                                        onChange={e => updateSupportResponseForm(query.queryId, 'status', e.target.value)}>
                                        <option value="OPEN">Open</option>
                                        <option value="IN_PROGRESS">In Progress</option>
                                        <option value="RESOLVED">Resolved</option>
                                      </select>
                                    </div>
                                    <button
                                      className="primary-button"
                                      onClick={() => submitSupportResponse(query)}
                                      disabled={supportSavingId === query.queryId}
                                    >
                                      {supportSavingId === query.queryId ? 'Saving...' : 'Save Changes'}
                                    </button>
                                  </div>
                                  <p className="support-save-hint">
                                    Saving stores the reply and status. The user can view the reply in their Help page.
                                  </p>
                                </div>
                              )}
                            </div>
                          ) : (
                            <div className="support-reply">
                              <strong>Admin Reply</strong>
                              <p>{query.adminResponse || 'The Admin team has not replied yet.'}</p>
                            </div>
                          )}
                        </article>
                      )
                    })}
                  </div>
                )}
              </div>
            </>
          )}

          {/* ONLY THESE TWO MODULES ARE STILL PLACEHOLDERS */}
          {activePage !== 'Dashboard' &&
            activePage !== 'Purchase Requests' &&
            activePage !== 'Suppliers' &&
            activePage !== 'User Management' &&
            activePage !== 'Approvals' &&
            activePage !== 'Track Requests' &&
            activePage !== 'Purchase Orders' &&
            activePage !== 'Help' && 
            activePage !== 'Analytics' && (
              <div className="content-card module-placeholder">
                <div className="empty-icon">▤</div>
                <h3>{activePage}</h3>
                <p>This module will be connected to the existing backend next.</p>

                <button
                  className="primary-button"
                  onClick={() => setActivePage('Dashboard')}
                >
                  Back to Dashboard
                </button>
              </div>
            )}

          {selectedPO && (
            <div className="po-modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) { setSelectedPO(null); setPoHistory([]); setPoStatusComments('') } }}>
              <section className="po-generated-modal po-detail-modal" role="dialog" aria-modal="true" aria-labelledby="po-detail-title">
                <div className="po-modal-header">
                  <div>
                    <span className="po-modal-eyebrow">PURCHASE ORDER DETAILS</span>
                    <h2 id="po-detail-title">{selectedPO.poNumber}</h2>
                    <p>Purchase request PR-{String(selectedPO.requestNumber).padStart(4, '0')}</p>
                  </div>
                  <button type="button" className="po-modal-close" aria-label="Close" onClick={() => { setSelectedPO(null); setPoHistory([]); setPoStatusComments('') }}>×</button>
                </div>
                <div className="po-modal-status-row"><span>Current status</span><strong>{selectedPO.status}</strong></div>
                <div className="po-modal-details">
                  <div><span>Item</span><strong>{selectedPO.itemName || '—'}</strong></div>
                  <div><span>Quantity</span><strong>{selectedPO.quantity ?? '—'}</strong></div>
                  <div><span>Requester</span><strong>{selectedPO.requesterName || '—'}</strong></div>
                  <div><span>Department</span><strong>{selectedPO.department || '—'}</strong></div>
                  <div><span>Supplier</span><strong>{selectedPO.supplierName || '—'}</strong></div>
                  <div><span>Supplier email</span><strong>{selectedPO.supplierEmail || '—'}</strong></div>
                  <div><span>Total amount</span><strong>₹{Number(selectedPO.totalAmount || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</strong></div>
                  <div><span>Expected delivery</span><strong>{selectedPO.expectedDeliveryDate || '—'}</strong></div>
                  <div><span>Order created</span><strong>{selectedPO.createdAt ? new Date(selectedPO.createdAt).toLocaleString() : '—'}</strong></div>
                  <div className="po-modal-notes"><span>Procurement notes</span><strong>{selectedPO.notes || 'No additional notes'}</strong></div>
                </div>
                {poStatusOrder.indexOf(selectedPO.status) < poStatusOrder.length - 1 && ((currentUser?.role === 'PROCUREMENT_MANAGER' && poStatusOrder[poStatusOrder.indexOf(selectedPO.status) + 1] === 'COMPLETED') || (currentUser?.role === 'EMPLOYEE' && poStatusOrder[poStatusOrder.indexOf(selectedPO.status) + 1] === 'DELIVERED')) && (
                  <div className="po-status-update">
                    <div className="form-field"><label>Update comments (optional)</label><input maxLength="1000" placeholder="Add a note for this status update" value={poStatusComments} onChange={e => setPoStatusComments(e.target.value)} /></div>
                    <button className="primary-button" disabled={poStatusSavingId === selectedPO.purchaseOrderId} onClick={() => advancePurchaseOrder(selectedPO)}>{poStatusSavingId === selectedPO.purchaseOrderId ? 'Saving...' : poStatusOrder[poStatusOrder.indexOf(selectedPO.status) + 1] === 'DELIVERED' ? 'Confirm Delivery' : `Update to ${poStatusOrder[poStatusOrder.indexOf(selectedPO.status) + 1]}`}</button>
                  </div>
                )}
                <div className="po-history-section">
                  <h3>Purchase Order History</h3>
                  {poHistoryLoading ? <p>Loading lifecycle history...</p> : poHistory.length === 0 ? <p className="assignment-hint">No lifecycle history is available yet.</p> : poHistory.map(event => (
                    <div className="po-history-row" key={event.historyId}><span className="po-history-dot"/><div><strong>{event.status}</strong><p>{event.comments || 'No comments recorded'}</p><small>{event.changedByName || event.changedByEmail} ({event.changedByRole || 'USER'}) · {event.changedAt ? new Date(event.changedAt).toLocaleString() : '—'}</small></div></div>
                  ))}
                </div>
                <div className="po-modal-actions"><button type="button" className="refresh-button" onClick={() => { setSelectedPO(null); setPoHistory([]); setPoStatusComments('') }}>Close</button></div>
              </section>
            </div>
          )}

          {billPO && (
            <div className="po-modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setBillPO(null) }}>
              <section className="po-generated-modal po-detail-modal" role="dialog" aria-modal="true" aria-labelledby="bill-title">
                <div className="po-modal-header"><div><span className="po-modal-eyebrow">SUPPLIER BILL</span><h2 id="bill-title">Bill for {billPO.poNumber}</h2><p>Review the supplier's final order amount before initiating payment.</p></div><button type="button" className="po-modal-close" aria-label="Close" onClick={() => setBillPO(null)}>×</button></div>
                <div className="po-modal-details">
                  <div><span>Supplier</span><strong>{billPO.supplierName || '—'}</strong></div>
                  <div><span>Purchase Order</span><strong>{billPO.poNumber}</strong></div>
                  <div><span>Product</span><strong>{billPO.itemName || '—'}</strong></div>
                  <div><span>Quantity</span><strong>{billPO.quantity ?? '—'}</strong></div>
                  <div><span>Unit price</span><strong>₹{Number(billPO.quantity ? Number(billPO.totalAmount || 0) / Number(billPO.quantity) : 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</strong></div>
                  <div><span>Expected delivery</span><strong>{billPO.expectedDeliveryDate || '—'}</strong></div>
                  <div><span>Final amount payable</span><strong>₹{Number(billPO.totalAmount || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</strong></div>
                </div>
                <div className="po-modal-actions"><button type="button" className="refresh-button" onClick={() => setBillPO(null)}>Cancel</button><button type="button" className="primary-button" disabled={poStatusSavingId === billPO.purchaseOrderId} onClick={async () => { const initiated = await initiateSupplierPayment(billPO); if (initiated) setBillPO(null) }}>{poStatusSavingId === billPO.purchaseOrderId ? 'Initiating...' : 'Confirm & Initiate Payment'}</button></div>
              </section>
            </div>
          )}

          {poGeneratedModal && (
            <div className="po-modal-backdrop" role="presentation">
              <section className="po-generated-modal" role="dialog" aria-modal="true" aria-labelledby="po-generated-title">
                <div className="po-modal-header">
                  <div>
                    <span className="po-modal-eyebrow">PURCHASE ORDER CREATED</span>
                    <h2 id="po-generated-title">{poGeneratedModal.poNumber || 'Purchase Order'}</h2>
                    <p>Your purchase order has been generated successfully.</p>
                  </div>
                  <button type="button" className="po-modal-close" aria-label="Close" onClick={() => setPoGeneratedModal(null)}>×</button>
                </div>
                <div className="po-modal-status-row">
                  <span>Current status</span>
                  <strong>{poGeneratedModal.status || 'GENERATED'}</strong>
                </div>
                <div className="po-modal-details">
                  <div><span>Request Number</span><strong>PR-{String(poGeneratedModal.requestNumber || '').padStart(4, '0')}</strong></div>
                  <div><span>Item</span><strong>{poGeneratedModal.itemName || '—'}</strong></div>
                  <div><span>Quantity</span><strong>{poGeneratedModal.quantity ?? '—'}</strong></div>
                  <div><span>Department</span><strong>{poGeneratedModal.department || '—'}</strong></div>
                  <div><span>Requester</span><strong>{poGeneratedModal.requesterName || '—'}</strong></div>
                  <div><span>Supplier</span><strong>{poGeneratedModal.supplierName || '—'}</strong></div>
                  <div><span>Supplier email</span><strong>{poGeneratedModal.supplierEmail || '—'}</strong></div>
                  <div><span>Total amount</span><strong>₹{Number(poGeneratedModal.totalAmount || 0).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</strong></div>
                  <div><span>Expected delivery</span><strong>{poGeneratedModal.expectedDeliveryDate || '—'}</strong></div>
                  <div><span>Created</span><strong>{poGeneratedModal.createdAt ? new Date(poGeneratedModal.createdAt).toLocaleString() : new Date().toLocaleString()}</strong></div>
                  <div className="po-modal-notes"><span>Notes</span><strong>{poGeneratedModal.notes || 'No additional notes'}</strong></div>
                </div>
                <div className="po-modal-actions">
                  <button type="button" className="refresh-button" onClick={() => setPoGeneratedModal(null)}>Close</button>
                  <button type="button" className="primary-button" onClick={async () => {
                    const createdPO = poGeneratedModal
                    setPoGeneratedModal(null)
                    setActivePage('Purchase Orders')
                    await loadPOHistory(createdPO)
                    await loadPurchaseOrders()
                  }}>Open Purchase Order Management</button>
                </div>
              </section>
            </div>
          )}
            </>
          )}
        </section>
      </main>
    </div>
  )
}

export default App
